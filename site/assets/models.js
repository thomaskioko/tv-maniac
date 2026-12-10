import {
  cutRange,
  changePercent,
  tone,
  worseBy,
  sumMetrics,
  latestRunJobs,
  jobStats,
  dailyStats,
} from './series.js';

export const PAGES = {
  overview: {
    file: 'index.html',
    title: 'Overview',
    subtitle: 'Latest value and change in the selected range',
    files: ['overview.json', 'size.json', 'ci.json', 'scheduled-runs.json'],
  },
  size: {
    file: 'size.html',
    title: 'App size',
    subtitle: 'iOS framework, arm64 release build, measured daily',
    files: ['size.json'],
  },
  ci: {
    file: 'ci.html',
    title: 'CI',
    subtitle: 'ci.yml jobs on the main branch',
    files: ['ci.json'],
  },
  buildTimes: {
    file: 'build-times.html',
    title: 'Build times',
    subtitle: 'gradle-profiler on ubuntu-latest for Android and macos-26 for iOS, incremental builds by hand',
    files: ['build-times.json'],
  },
};

const MENU = [
  { label: 'Overview', href: 'index.html', page: 'overview' },
  { section: 'Quality' },
  { label: 'Benchmarks', href: 'benchmarks.html', preview: true },
  { label: 'Metric details', href: 'metric-details.html', preview: true, child: true },
  { label: 'Play vitals', href: 'play-vitals.html', preview: true },
  { label: 'Loading', href: 'play-vitals.html#loading', preview: true, child: true },
  { label: 'Rendering', href: 'play-vitals.html#rendering', preview: true, child: true },
  { label: 'Memory and battery', href: 'play-vitals.html#memory', preview: true, child: true },
  { label: 'Stability', href: 'stability.html', preview: true },
  { label: 'App size', href: 'size.html', page: 'size' },
  { label: 'Android', href: 'size.html#android', preview: true, child: true },
  { section: 'Engineering' },
  { label: 'CI', href: 'ci.html', page: 'ci' },
  { label: 'Build times', href: 'build-times.html', page: 'buildTimes' },
];

const hasPage = (item) => Object.values(PAGES).some((page) => page.file === item.href?.split('#')[0]);

export const visibleMenu = (preview) => MENU.filter((item) => preview || !item.preview).map((item) => ({ ...item, linked: hasPage(item) }));

export function pageLink(href, { preview, range }) {
  const [target, hash] = href.split('#');
  const [path, search] = target.split('?');
  const params = new URLSearchParams();
  if (preview) params.set('preview', '1');
  params.set('range', range);
  for (const [key, value] of new URLSearchParams(search)) if (value) params.set(key, value);
  return `${path}?${params}${hash ? `#${hash}` : ''}`;
}

export const visibleTiles = (tiles, preview) => tiles.filter((t) => preview || !t.empty);

const MB = 1e6;
const FRAMEWORK = 'size/ios-framework.json';
const MODULES = 'size/ios-modules.json';

export const formatMB = (bytes) => `${(bytes / MB).toFixed(2)} MB`;
export const formatInt = (value) => Math.round(value).toLocaleString('en');
export const formatPercent = (value) => `${value > 0 ? '+' : value < 0 ? '−' : ''}${Math.abs(value).toFixed(1)}%`;
export const formatDuration = (seconds) =>
  seconds === null || seconds === undefined ? '–' : seconds >= 60 ? `${(seconds / 60).toFixed(1)} min` : `${Math.round(seconds)} s`;

export const formatBuildTime = (seconds) =>
  seconds === null || seconds === undefined ? '–' : seconds < 10 ? `${seconds.toFixed(1)} s` : formatDuration(seconds);

const tile = (label, points, format, { lowerIsBetter = true, href } = {}) => {
  const change = changePercent(points);
  return {
    label,
    value: points.length ? format(points.at(-1).value) : '–',
    change,
    changeText: points.length > 1 ? formatPercent(change) : '–',
    tone: tone(change, lowerIsBetter),
    lowerIsBetter,
    points,
    href,
    empty: points.length === 0,
  };
};

const metricPoints = (series, name, days, until) => cutRange(series?.[name] ?? [], days, until);

export function sizeModel(size, days) {
  const until = size.generated;
  const framework = size.series[FRAMEWORK] ?? {};
  const modules = size.series[MODULES] ?? {};
  const total = cutRange(sumMetrics(framework, 'section/'), days, until);
  const text = metricPoints(framework, 'section/__text', days, until);
  const bridges = metricPoints(framework, 'bridge/symbols', days, until);
  const textByKey = new Map(text.map((p) => [`${p.date}|${p.commit}`, p.value]));
  const chart = total.map((p) => ({
    date: p.date,
    commit: p.commit,
    total: p.value,
    text: textByKey.get(`${p.date}|${p.commit}`) ?? null,
  }));

  const rows = Object.keys(modules)
    .filter((name) => name.startsWith('module/'))
    .map((name) => ({ name: name.slice('module/'.length), points: metricPoints(modules, name, days, until) }));
  const sum = rows.reduce((acc, row) => acc + (row.points.at(-1)?.value ?? 0), 0);
  const ranked = rows
    .filter((row) => row.points.length)
    .map((row) => ({
      name: row.name,
      value: row.points.at(-1).value,
      share: sum ? row.points.at(-1).value / sum : 0,
      change: changePercent(row.points),
      tone: tone(changePercent(row.points), true),
      points: row.points,
    }))
    .sort((a, b) => b.value - a.value);
  const largest = ranked.find((row) => row.name !== 'unattributed');

  const tiles = [
    tile('Framework binary', total, formatMB),
    tile('__text section', text, formatMB),
    tile('Objective-C bridge symbols', bridges, formatInt),
    largest
      ? { label: 'Largest module, bridge bytes', value: largest.name, change: largest.change, changeText: formatMB(largest.value), tone: 'flat', points: [], compact: true, empty: false }
      : { label: 'Largest module, bridge bytes', value: '–', change: 0, changeText: '–', tone: 'flat', points: [], empty: true },
  ];
  return { chart, tiles, modules: ranked };
}

export function ciModel(ci, days, selectedName) {
  const until = ci.generated;
  const rows = latestRunJobs(ci)
    .map((job) => {
      const attempts = cutRange(job.attempts, days, until);
      const daily = dailyStats(attempts);
      return { name: job.name, attempts, daily, ...jobStats(attempts) };
    })
    .sort((a, b) => (b.median ?? -1) - (a.median ?? -1));
  const selected = rows.find((row) => row.name === selectedName) ?? rows[0] ?? null;
  const inRange = ci.jobs.flatMap((job) => cutRange(job.attempts, days, until));
  const done = inRange.filter((a) => a.conclusion && a.conclusion !== 'skipped');
  const successRate = done.length ? (done.filter((a) => a.conclusion === 'success').length / done.length) * 100 : null;
  const runCount = new Set(inRange.map((a) => a.runId)).size;
  const dailyPoints = (key) => (selected ? selected.daily.filter((d) => d[key] !== null).map((d) => ({ date: d.date, value: d[key] })) : []);
  const medianTile = tile(selected ? `${selected.name}, median` : 'Median', dailyPoints('median'), () => formatDuration(selected?.median));
  const p90Tile = tile(selected ? `${selected.name}, P90` : 'P90', dailyPoints('p90'), () => formatDuration(selected?.p90));
  const tiles = [
    medianTile,
    p90Tile,
    {
      label: 'Success rate, all jobs',
      value: successRate === null ? '–' : `${successRate.toFixed(1)}%`,
      change: 0,
      changeText: `${done.length} job runs`,
      tone: successRate !== null && successRate < 95 ? 'worse' : 'flat',
      points: [],
      empty: successRate === null,
    },
    { label: 'Runs on main', value: String(runCount), change: 0, changeText: 'in range', tone: 'flat', points: [], empty: runCount === 0 },
  ];
  return { rows, selected: selected?.name ?? null, tiles, empty: rows.length === 0 };
}

const BUILD_TIMES = 'build-times/gradle-profiler.json';

export const SCENARIO_GROUPS = [
  { id: 'configuration', label: 'Configuration time' },
  { id: 'android', label: 'Android app' },
  { id: 'ios', label: 'iOS framework' },
];

export const SCENARIOS = [
  { id: 'configuration_time', label: 'Configuration', group: 'configuration', nightly: true },
  { id: 'configuration_cache_reused', label: 'Configuration, cache reused', group: 'configuration', nightly: true },
  { id: 'clean_build', label: 'Clean build', group: 'android', nightly: true },
  { id: 'core_api_abi', label: 'Core API, ABI change', group: 'android' },
  { id: 'core_api_non_abi', label: 'Core API, non-ABI change', group: 'android' },
  { id: 'core_implementation_abi', label: 'Core implementation, ABI change', group: 'android' },
  { id: 'core_implementation_non_abi', label: 'Core implementation, non-ABI change', group: 'android' },
  { id: 'data_api_abi', label: 'Data API, ABI change', group: 'android' },
  { id: 'data_api_non_abi', label: 'Data API, non-ABI change', group: 'android' },
  { id: 'data_implementation_abi', label: 'Data implementation, ABI change', group: 'android' },
  { id: 'data_implementation_non_abi', label: 'Data implementation, non-ABI change', group: 'android' },
  { id: 'presenter_abi', label: 'Presenter, ABI change', group: 'android' },
  { id: 'presenter_non_abi', label: 'Presenter, non-ABI change', group: 'android' },
  { id: 'ui_abi', label: 'UI, ABI change', group: 'android' },
  { id: 'ui_non_abi', label: 'UI, non-ABI change', group: 'android' },
  { id: 'ios_clean_build', label: 'Clean build', group: 'ios', nightly: true },
  { id: 'ios_core_api_abi', label: 'Core API, ABI change', group: 'ios' },
  { id: 'ios_core_api_non_abi', label: 'Core API, non-ABI change', group: 'ios' },
  { id: 'ios_core_implementation_abi', label: 'Core implementation, ABI change', group: 'ios' },
  { id: 'ios_core_implementation_non_abi', label: 'Core implementation, non-ABI change', group: 'ios' },
  { id: 'ios_data_api_abi', label: 'Data API, ABI change', group: 'ios' },
  { id: 'ios_data_api_non_abi', label: 'Data API, non-ABI change', group: 'ios' },
  { id: 'ios_data_implementation_abi', label: 'Data implementation, ABI change', group: 'ios' },
  { id: 'ios_data_implementation_non_abi', label: 'Data implementation, non-ABI change', group: 'ios' },
  { id: 'ios_presenter_abi', label: 'Presenter, ABI change', group: 'ios' },
  { id: 'ios_presenter_non_abi', label: 'Presenter, non-ABI change', group: 'ios' },
];

export function buildTimesModel(buildTimes, days, groupId, selectedId) {
  const until = buildTimes.generated;
  const series = buildTimes.series[BUILD_TIMES] ?? {};
  const group = (SCENARIO_GROUPS.find((g) => g.id === groupId) ?? SCENARIO_GROUPS[0]).id;
  const scenarios = SCENARIOS.filter((scenario) => scenario.group === group);
  const rows = scenarios.map((scenario) => {
    const median = metricPoints(series, `${scenario.id}/median`, days, until);
    const p90 = metricPoints(series, `${scenario.id}/p90`, days, until);
    const p90ByKey = new Map(p90.map((p) => [`${p.date}|${p.commit}`, p.value]));
    const change = changePercent(median);
    return {
      ...scenario,
      median: median.at(-1)?.value ?? null,
      p90: p90.at(-1)?.value ?? null,
      change,
      tone: tone(change, true),
      points: median,
      chart: median.map((p) => ({ date: p.date, commit: p.commit, median: p.value, p90: p90ByKey.get(`${p.date}|${p.commit}`) ?? null })),
    };
  }).filter((row) => row.points.length);
  const selected = rows.find((row) => row.id === selectedId) ?? rows[0] ?? null;
  const tiles = scenarios.filter((scenario) => scenario.nightly).map((scenario) => {
    const row = rows.find((r) => r.id === scenario.id);
    return tile(scenario.label, row?.points ?? [], formatBuildTime, { href: `build-times.html?group=${group}&scenario=${scenario.id}` });
  });
  const groups = SCENARIO_GROUPS.map((g) => ({ ...g, selected: g.id === group }));
  return { groups, group, rows, selected, tiles, empty: rows.length === 0 };
}

const isMissing = (value) => value === null || value === undefined;

export function sortJobs(rows, key, descending) {
  const direction = descending ? -1 : 1;
  return [...rows].sort((a, b) => {
    if (isMissing(a[key])) return isMissing(b[key]) ? 0 : 1;
    if (isMissing(b[key])) return -1;
    const order = typeof a[key] === 'string' ? a[key].localeCompare(b[key]) : a[key] - b[key];
    return order * direction;
  });
}

const HEADLINE_JOBS = 3;

const DAY_MS = 24 * 60 * 60 * 1000;
const FAILED = new Set(['failure', 'cancelled', 'timed_out', 'startup_failure']);
const STATUS_ORDER = { failed: 0, overdue: 1, running: 2, passed: 3 };
const STATUS_LABEL = { failed: 'Failed', overdue: 'Overdue', running: 'Running', passed: 'Passed' };
const STATUS_TONE = { failed: 'worse', overdue: 'worse', running: '', passed: 'better' };

function scheduledStatus(workflow, now) {
  if (FAILED.has(workflow.conclusion)) return 'failed';
  const intervalDays = workflow.cron.split(/\s+/)[4] === '*' ? 1 : 7;
  if (!workflow.date || now - Date.parse(workflow.date) > 2 * intervalDays * DAY_MS) return 'overdue';
  return workflow.conclusion ? 'passed' : 'running';
}

export function scheduledRunsModel(file, generated) {
  const now = Date.parse(file?.generated ?? generated);
  return (file?.workflows ?? [])
    .map((workflow) => {
      const status = scheduledStatus(workflow, now);
      return { name: workflow.name, date: workflow.date, url: workflow.url, status, label: STATUS_LABEL[status], tone: STATUS_TONE[status] };
    })
    .sort((a, b) => STATUS_ORDER[a.status] - STATUS_ORDER[b.status] || a.name.localeCompare(b.name));
}

export function overviewModel(files, days, preview = false) {
  const generated = files.overview.generated;
  const size = sizeModel({ ...files.size, generated }, days);
  const ci = ciModel({ ...files.ci, generated }, days, null);
  const ciTiles = ci.rows
    .slice(0, HEADLINE_JOBS)
    .map((row) =>
      tile(row.name, row.daily.filter((d) => d.median !== null).map((d) => ({ date: d.date, value: d.median })), formatDuration, {
        href: `ci.html?job=${encodeURIComponent(row.name)}`,
      }),
    );
  const groups = [
    { name: 'App size', href: 'size.html', tiles: size.tiles.slice(0, 3).map((t, i) => ({ ...t, label: i === 0 ? 'iOS framework' : t.label, href: 'size.html' })) },
    { name: 'CI', href: 'ci.html', tiles: ciTiles },
  ]
    .map((group) => ({ ...group, tiles: visibleTiles(group.tiles, preview) }))
    .filter((group) => group.tiles.length);
  const attention = groups.flatMap((group) =>
    group.tiles
      .filter((t) => worseBy(t.change, t.lowerIsBetter, 5))
      .map((t) => ({ label: t.label, group: group.name, href: t.href ?? group.href, value: t.value, change: t.change, changeText: t.changeText, tone: t.tone })),
  );
  return { generated, groups, attention, scheduled: scheduledRunsModel(files['scheduled-runs'], generated) };
}
