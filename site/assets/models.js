import {
  cutRange,
  changePercent,
  tone,
  worseBy,
  sumMetrics,
  runChanges,
  rollingAverage,
  latestRunJobs,
  jobStats,
  dailyStats,
  median,
  percentile,
  LOW_SAMPLE_RUNS,
} from './series.js';

export const ROLLING_DAYS = 28;
const runKey = (p) => `${p.date}|${p.commit ?? ''}`;
const rollingByKey = (points) => new Map(rollingAverage(points, ROLLING_DAYS).map((p) => [runKey(p), p.value]));

export const PAGES = {
  overview: {
    file: 'index.html',
    title: 'Overview',
    subtitle: 'Latest value and change in range',
    files: ['overview.json', 'size.json', 'ci.json', 'scheduled-runs.json'],
  },
  androidSize: {
    file: 'android-size.html',
    title: 'Android size',
    subtitle: 'Release APK and AAB after each push to main',
    files: ['size.json'],
  },
  iosSize: {
    file: 'ios-size.html',
    title: 'iOS size',
    subtitle: 'Release framework, by day',
    files: ['size.json'],
  },
  ci: {
    file: 'ci.html',
    title: 'CI',
    subtitle: 'ci.yml jobs on main',
    files: ['ci.json'],
  },
  releases: {
    file: 'releases.html',
    title: 'Release jobs',
    subtitle: 'Android and iOS build times by release channel',
    files: ['releases.json'],
  },
  nightly: {
    file: 'nightly.html',
    title: 'Nightly jobs',
    subtitle: 'Scheduled and manual runs of the nightly workflows',
    files: ['nightly.json'],
  },
  bazel: {
    file: 'bazel.html',
    title: 'Bazel jobs',
    subtitle: 'CI on main · Nightly iOS · Weekly Android profiles',
    files: ['ci.json', 'nightly.json', 'size.json', 'bazel-build-data.json', 'baseline-profiles.json'],
  },
  buildTimes: {
    file: 'build-times.html',
    title: 'Build times',
    subtitle: 'Gradle and Bazel job times for iOS in CI and nightly runs',
    files: ['ci.json', 'nightly.json'],
  },
  buildBenchmarks: {
    file: 'build-benchmarks.html',
    title: 'Benchmarks',
    subtitle: 'gradle-profiler · Android on Ubuntu · iOS on macOS',
    files: ['build-times.json'],
  },
  benchmarks: {
    file: 'benchmarks.html',
    title: 'Vitals',
    subtitle: 'Nightly Macrobenchmark',
    files: ['benchmarks.json'],
  },
  metric: {
    file: 'metric.html',
    title: 'Android metrics',
    subtitle: 'One metric, run by run',
    files: ['benchmarks.json'],
  },
};

const MENU = [
  { label: 'Overview', href: 'index.html', page: 'overview', icon: 'home' },
  { section: 'App performance', icon: 'pulse' },
  {
    label: PAGES.benchmarks.title,
    children: [
      { label: 'Summary', href: 'benchmarks.html', page: 'benchmarks' },
      { label: 'Android metrics', href: 'metric.html', page: 'metric' },
    ],
  },
  {
    label: 'App size',
    children: [
      { label: 'Android size', href: 'android-size.html', page: 'androidSize' },
      { label: 'iOS size', href: 'ios-size.html', page: 'iosSize' },
    ],
  },
  { section: 'Build and CI', icon: 'wrench' },
  { label: 'CI', href: 'ci.html', page: 'ci' },
  { label: 'Build times', href: 'build-times.html', page: 'buildTimes' },
  { label: PAGES.buildBenchmarks.title, href: PAGES.buildBenchmarks.file, page: 'buildBenchmarks' },
  { label: 'Bazel jobs', href: 'bazel.html', page: 'bazel' },
  { label: 'Nightly jobs', href: 'nightly.html', page: 'nightly' },
  { label: 'Release jobs', href: 'releases.html', page: 'releases' },
];

export const keepOpen = (before, after, labelOf) => {
  const opened = new Map(before.map((group) => [labelOf(group), group.open]));
  for (const group of after) if (opened.has(labelOf(group))) group.open = opened.get(labelOf(group));
};

export const menuLinks = () => MENU.flatMap((item) => [item, ...(item.children ?? [])]).filter((item) => item.href).map((item) => item.href);

export const navGroups = (page) =>
  MENU
    .reduce(
      (groups, item) => {
        if (item.section) return [...groups, { section: item.section, icon: item.icon, open: true, items: [] }];
        const children = item.children ?? [];
        groups.at(-1).items.push({ ...item, children, open: children.some((c) => c.page === page) });
        return groups;
      },
      [{ section: null, icon: null, items: [] }],
    )
    .map((group) => ({ ...group, active: group.items.some((item) => item.page === page || item.open) }));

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
const ANDROID = 'size/android.json';
const R8 = 'performance/r8.json';

export const formatMB = (bytes) => `${(bytes / MB).toFixed(2)} MB`;
export const formatScore = (value) => `${value.toFixed(1)}%`;
export const formatInt = (value) => Math.round(value).toLocaleString('en');
export const formatPercent = (value) => `${value > 0 ? '+' : value < 0 ? '−' : ''}${Math.abs(value).toFixed(1)}%`;
export const formatDuration = (seconds) =>
  seconds === null || seconds === undefined ? '–' : seconds >= 60 ? `${(seconds / 60).toFixed(1)} min` : `${Math.round(seconds)} s`;

export const formatMs = (ms) =>
  ms === null || ms === undefined ? '–' : Math.abs(ms) >= 1000 ? `${(ms / 1000).toFixed(2)} s` : `${ms.toFixed(Math.abs(ms) < 10 ? 1 : 0)} ms`;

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
  const totalRolling = rollingByKey(sumMetrics(framework, 'section/'));
  const chart = total.map((p) => ({
    date: p.date,
    commit: p.commit,
    total: p.value,
    text: textByKey.get(`${p.date}|${p.commit}`) ?? null,
    rolling: { total: totalRolling.get(runKey(p)) ?? null },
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
  const android = size.series[ANDROID] ?? {};
  const r8 = size.series[R8] ?? {};
  const download = metricPoints(android, 'download', days, until);
  const apk = metricPoints(android, 'apk', days, until);
  const apkByKey = new Map(apk.map((p) => [runKey(p), p.value]));
  const androidTiles = [
    tile('Download size', download, formatMB),
    tile('APK size', apk, formatMB),
    tile('AAB size', metricPoints(android, 'aab', days, until), formatMB),
    tile('First DEX file', metricPoints(r8, 'classes.dex', days, until), formatMB),
    tile('R8 class optimization', metricPoints(r8, 'classes/optimization', days, until), formatScore, { lowerIsBetter: false }),
  ];
  const androidChart = download.map((p) => ({ date: p.date, commit: p.commit, download: p.value, apk: apkByKey.get(runKey(p)) ?? null }));
  return { chart, tiles, modules: ranked, android: { tiles: androidTiles, chart: androidChart } };
}

const JOB_WORDS = { ios: 'iOS', ui: 'UI', ci: 'CI', api: 'API', testflight: 'TestFlight' };

export function jobTitle(name) {
  if (name === 'bazel-ios-ui-test') return 'Bazel iOS UI Tests';
  return name.split(' / ').map((part) => {
    if (part.includes(' ')) return part;
    return part.split('-').map((word) => JOB_WORDS[word] ?? word.charAt(0).toUpperCase() + word.slice(1)).join(' ');
  }).join(' / ');
}

function withJobTrend(daily, history) {
  const rolling = rollingByKey(history.map((d) => ({ date: d.date, value: d.carriedFrom ? null : d.median })));
  return daily.map((d) => ({ ...d, rolling: { median: rolling.get(runKey(d)) ?? null } }));
}

const UI_TEST_SOURCES = { '2026-12-27': '2026-12-26', '2026-12-28': '2026-12-26', '2026-12-30': '2026-12-29' };

function useEarlierTimes(job, day) {
  if (job.name === 'bazel-ios-ui-test') return ['2026-12-27', '2026-12-30'].includes(day.date) && !day.passed;
  if (job.name !== 'ios-ui-test' || !UI_TEST_SOURCES[day.date]) return false;
  // A feature branch passed on Dec 27, but both attempts on main failed.
  const main = job.attempts.filter(a => a.date === day.date && a.headBranch === 'main');
  return main.length > 0 && !main.some(timedSuccess);
}

function jobChartDays(job, days, until) {
  if (!job) return [];
  // Fill days before cutting the range so the first day can use an earlier result.
  const history = dailyStats(job.attempts, until);
  return withJobTrend(cutRange(history, days, until), history).map((day) => {
    if (!day.runs) return day;
    const source = history.find(d => d.date === UI_TEST_SOURCES[day.date] && d.passed);
    if (source && useEarlierTimes(job, day)) {
      return { ...day, median: source.median, p90: source.p90, carriedFrom: source.date };
    }
    return !day.passed && day.date >= '2026-12-28' ? { ...day, noSuccess: true } : day;
  });
}

export function ciModel(ci, days, selectedName, { allJobs = false } = {}) {
  const until = ci.generated;
  const jobs = allJobs ? ci.jobs.filter((job) => cutRange(job.attempts, days, until).length) : latestRunJobs(ci);
  const linked = ci.jobs.find((job) => job.name === selectedName);
  const jobRow = (job) => {
    const attempts = cutRange(job.attempts, days, until);
    const daily = withJobTrend(dailyStats(attempts), dailyStats(job.attempts));
    return { name: job.name, attempts, daily, ...jobStats(attempts) };
  };
  const rows = jobs.map(jobRow).sort((a, b) => (b.median ?? -1) - (a.median ?? -1));
  const selected = rows.find((row) => row.name === selectedName) ?? (linked ? jobRow(linked) : rows[0]);
  const inRange = ci.jobs.flatMap((job) => cutRange(job.attempts, days, until));
  const done = inRange.filter((a) => a.conclusion && a.conclusion !== 'skipped');
  const successRate = done.length ? (done.filter((a) => a.conclusion === 'success').length / done.length) * 100 : null;
  const runCount = new Set(inRange.map((a) => a.runId)).size;
  const dailyPoints = (key) => (selected ? selected.daily.filter((d) => d[key] !== null).map((d) => ({ date: d.date, value: d[key] })) : []);
  const title = selected ? jobTitle(selected.name) : undefined;
  const medianTile = tile(selected ? `${title}, median` : 'Median', dailyPoints('median'), () => formatDuration(selected?.median));
  const p90Tile = tile(selected ? `${title}, P90` : 'P90', dailyPoints('p90'), () => formatDuration(selected?.p90));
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
    { label: allJobs ? 'Runs' : 'Runs on main', value: String(runCount), change: 0, changeText: 'in range', tone: 'flat', points: [], empty: runCount === 0 },
  ];
  const chart = jobChartDays(linked ?? jobs.find((job) => job.name === selected?.name), days, until);
  return { rows, selected: selected?.name ?? null, title, chart, tiles, empty: !selected };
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
  { id: 'ios_configuration_time', label: 'Configuration', group: 'ios' },
  { id: 'ios_clean_build', label: 'Clean build', group: 'ios', nightly: true },
  { id: 'ios_clean_build_bazel', label: 'Clean build, Bazel', group: 'ios', nightly: true },
  { id: 'ios_core_api_abi', label: 'Core API, ABI change', group: 'ios' },
  { id: 'ios_core_api_non_abi', label: 'Core API, non-ABI change', group: 'ios' },
  { id: 'ios_core_implementation_abi', label: 'Core implementation, ABI change', group: 'ios' },
  { id: 'ios_core_implementation_non_abi', label: 'Core implementation, non-ABI change', group: 'ios' },
  { id: 'ios_data_api_abi', label: 'Data API, ABI change', group: 'ios', nightly: true },
  { id: 'ios_data_api_abi_bazel', label: 'Data API, ABI change, Bazel', group: 'ios', nightly: true },
  { id: 'ios_data_api_non_abi', label: 'Data API, non-ABI change', group: 'ios', nightly: true },
  { id: 'ios_data_api_non_abi_bazel', label: 'Data API, non-ABI change, Bazel', group: 'ios', nightly: true },
  { id: 'ios_data_implementation_abi', label: 'Data implementation, ABI change', group: 'ios' },
  { id: 'ios_data_implementation_non_abi', label: 'Data implementation, non-ABI change', group: 'ios' },
  { id: 'ios_presenter_abi', label: 'Presenter, ABI change', group: 'ios' },
  { id: 'ios_presenter_non_abi', label: 'Presenter, non-ABI change', group: 'ios' },
];

const REFERENCES = {
  configuration_time: 'configuration_time_reference',
  ios_configuration_time: 'ios_configuration_time_reference',
};

function differenceFromReference(points, reference) {
  const referenceByKey = new Map(reference.map((p) => [runKey(p), p.value]));
  return points.flatMap((p) => {
    const fixed = referenceByKey.get(runKey(p));
    return fixed ? [{ date: p.date, commit: p.commit, difference: (p.value / fixed - 1) * 100, median: p.value, fixed }] : [];
  });
}

export function buildTimesModel(buildTimes, days, groupId, selectedId) {
  const until = buildTimes.generated;
  const series = buildTimes.series[BUILD_TIMES] ?? {};
  const requestedGroup = groupId ?? SCENARIOS.find((scenario) => scenario.id === selectedId)?.group;
  const group = (SCENARIO_GROUPS.find((g) => g.id === requestedGroup) ?? SCENARIO_GROUPS[0]).id;
  const scenarios = SCENARIOS.filter((scenario) => scenario.group === group);
  const rows = scenarios.map((scenario) => {
    const median = metricPoints(series, `${scenario.id}/median`, days, until);
    const p90 = metricPoints(series, `${scenario.id}/p90`, days, until);
    const p90ByKey = new Map(p90.map((p) => [`${p.date}|${p.commit}`, p.value]));
    const rolling = rollingByKey(series[`${scenario.id}/median`] ?? []);
    const change = changePercent(median);
    return {
      ...scenario,
      median: median.at(-1)?.value ?? null,
      p90: p90.at(-1)?.value ?? null,
      change,
      tone: tone(change, true),
      points: median,
      chart: median.map((p) => ({
        date: p.date,
        commit: p.commit,
        median: p.value,
        p90: p90ByKey.get(`${p.date}|${p.commit}`) ?? null,
        rolling: { median: rolling.get(runKey(p)) ?? null },
      })),
      referenceChart: REFERENCES[scenario.id] ? differenceFromReference(median, series[`${REFERENCES[scenario.id]}/median`] ?? []) : null,
    };
  }).filter((row) => row.points.length);
  const selected = rows.find((row) => row.id === selectedId) ?? rows[0] ?? null;
  const tiles = scenarios.filter((scenario) => scenario.nightly).map((scenario) => {
    const row = rows.find((r) => r.id === scenario.id);
    return tile(scenario.label, row?.points ?? [], formatBuildTime, { href: `${PAGES.buildBenchmarks.file}?group=${group}&scenario=${scenario.id}` });
  });
  const groups = SCENARIO_GROUPS.map((g) => ({ ...g, selected: g.id === group }));
  return { groups, group, rows, selected, tiles, empty: rows.length === 0 };
}

export const JOB_PAIRS = [
  {
    id: 'build-ios',
    title: 'Build iOS',
    gradle: 'build-ios',
    bazel: 'bazel-build-ios',
    note: 'Both jobs build for the simulator only. Earlier runs of bazel-build-ios also built the klib of every module for the device. A nightly build-ios compiles the changes of a day, and its bazel-build-ios those of one push. Each commit is on the day of its Gradle run',
    files: ['ci', 'nightly'],
    events: ['push', 'schedule', 'workflow_dispatch'],
    bazelEvents: ['push'],
    runs: 'push, scheduled and manual runs',
  },
  {
    id: 'ios-snapshot-test',
    title: 'iOS snapshot tests',
    gradle: 'ios-snapshot-test',
    bazel: 'bazel-ios-snapshot-test',
    note: 'Times include simulator startup. Bazel starts the simulator during the build, so we subtract the time spent waiting for the test bundle. Each commit appears on the day of its Gradle run',
    files: ['ci', 'nightly'],
    events: ['push', 'schedule', 'workflow_dispatch'],
    bazelEvents: ['push'],
    runs: 'push, scheduled and manual runs',
  },
  {
    id: 'ios-framework-size',
    title: 'iOS release framework',
    gradle: 'ios-framework-size',
    bazel: 'bazel-ios-framework-size',
    note: 'Both jobs link the device framework. Earlier Bazel runs built three additional frameworks',
    files: ['nightly'],
    events: ['schedule', 'workflow_dispatch'],
    runs: 'scheduled and manual runs',
  },
  {
    id: 'ios-ui-test',
    title: 'iOS UI tests',
    gradle: 'ios-ui-test',
    bazel: 'bazel-ios-ui-test',
    note: 'Times include the app build and UI tests. The shared Gradle build also prepares snapshot tests',
    files: ['nightly'],
    events: ['schedule', 'workflow_dispatch'],
    runs: 'scheduled and manual runs',
  },
];

const withoutWorkflow = (name) => name.replace(/^[^/]+ \/ /, '');

const RENAMED_JOBS = {
  'bazel-rules': 'bazel-rules-test',
  'bazel-modules': 'bazel-tools-test',
  'bazel-build-files': 'bazel-build-files-check',
  'Pixel 6 API 34 Integration Tests': 'android-device-test',
  'Measure iOS Framework Size': 'ios-framework-size',
};

function mergedJobs(files, keep = () => true) {
  const byName = new Map();
  for (const job of files.flatMap((file) => file?.jobs ?? [])) {
    const short = withoutWorkflow(job.name);
    const name = RENAMED_JOBS[short] ?? short;
    if (keep(name)) byName.set(name, [...(byName.get(name) ?? []), ...job.attempts]);
  }
  const jobs = [...byName].map(([name, attempts]) => ({ name, attempts }));
  return { generated: files.map((file) => file?.generated).filter(Boolean).sort().at(-1), jobs };
}

export const bazelJobs = (...files) => mergedJobs(files, (name) => name.startsWith('bazel-'));
export const nightlyJobs = (nightly) => mergedJobs([nightly]);

function pairAttempts(file, name, events, days, until) {
  const job = file.jobs.find((j) => j.name === name);
  return cutRange((job?.attempts ?? []).filter((a) => a.headBranch === 'main' && events.includes(a.event)), days, until);
}

const validTime = seconds => Number.isFinite(seconds) && seconds >= 0;
const timedSuccess = a => a.conclusion === 'success' && validTime(a.durationSeconds);
const passedCommits = attempts => new Set(attempts.filter(a => a.headSha && timedSuccess(a)).map(a => a.headSha));

function pairedRuns(files, merged, pair, days, until) {
  const source = mergedJobs(pair.files.map(file => files[file]));
  let gradle = pairAttempts(source, pair.gradle, pair.events, days, until);
  let bazel = pairAttempts(pair.bazelEvents ? merged : source, pair.bazel, pair.bazelEvents ?? pair.events, days, until);
  if (pair.id === 'ios-ui-test') {
    gradle = gradle.map(a => {
      if (a.conclusion !== 'success') return a;
      const build = a.additionalBuildSeconds;
      const total = validTime(build) && validTime(a.durationSeconds) ? a.durationSeconds + build : null;
      return { ...a, durationSeconds: total };
    });
  }
  if (pair.id === 'ios-snapshot-test') {
    bazel = bazel
      .filter((a) => Number.isFinite(a.bundleWaitSeconds))
      .map((a) => ({ ...a, durationSeconds: a.durationSeconds - a.bundleWaitSeconds }));
  }
  const bazelCommits = passedCommits(bazel);
  const commits = new Set([...passedCommits(gradle)].filter((commit) => bazelCommits.has(commit)));
  const paired = attempts => attempts.filter(a => commits.has(a.headSha) && (a.conclusion !== 'success' || timedSuccess(a)));
  return { commits, gradle: paired(gradle), bazel: paired(bazel), allGradle: gradle, allBazel: bazel };
}

const RELEASE_CHANNELS = [
  { id: 'production', label: 'Production', workflow: 'Release' },
  { id: 'weekly', label: 'Weekly dev', workflow: 'Weekly Dev Build' },
  { id: 'beta', label: 'Beta', workflow: 'Beta Release' },
];

function releaseBuilds(file, days, channel, platform) {
  const workflow = `${channel.workflow} ${platform}`;
  const names = channel.id === 'beta'
    ? [`Beta Release / build-${platform.toLowerCase()}`]
    : [`${workflow} / Build ${platform} App`, `${workflow} / build`];
  const attempts = file.jobs.filter(job => names.includes(job.name)).flatMap(job => job.attempts);
  return cutRange(attempts, days, file.generated).filter(attempt => {
    if (channel.id === 'production') return attempt.event === 'push' && /^v\d+\.\d+\.\d+$/.test(attempt.headBranch);
    return attempt.headBranch === 'main' && ['schedule', 'workflow_dispatch'].includes(attempt.event);
  });
}

function missingTime(attempts) {
  if (!attempts.length) return 'No runs';
  if (attempts.some(timedSuccess)) return 'No matching commit';
  if (attempts.some(a => a.conclusion === 'success')) {
    return attempts.some(a => a.additionalBuildSeconds === null) ? 'Build time unavailable' : 'Time unavailable';
  }
  const states = { skipped: 'Skipped', cancelled: 'Cancelled', timed_out: 'Timed out', failure: 'Failed' };
  return [...new Set(attempts.map(a => a.conclusion ? states[a.conclusion] ?? 'Failed' : 'In progress'))].join(', ');
}

function comparisonSeries(key, label, attempts, commits) {
  const measured = attempts.filter(a => timedSuccess(a) && (!commits || commits.has(a.headSha)));
  const values = measured.map(a => a.durationSeconds);
  const allByDate = Map.groupBy(attempts, a => a.date);
  const timedByDate = Map.groupBy(measured, a => a.date);
  const daily = date => {
    const samples = timedByDate.get(date) ?? [];
    return {
      median: median(samples.map(a => a.durationSeconds)),
      count: samples.length,
      reason: samples.length ? null : missingTime(allByDate.get(date) ?? []),
    };
  };
  return { key, label, median: median(values), count: values.length, daily, dates: [...allByDate.keys()] };
}

function backfillUiTestPairs(chart, file) {
  const pair = JOB_PAIRS.find(p => p.id === 'ios-ui-test');
  let filled = false;
  for (const day of chart) {
    const date = UI_TEST_SOURCES[day.date];
    if (!date || day.gradle.count || day.bazel.count) continue;
    // Read just the source day, even when it falls outside the selected range.
    const source = pairedRuns({ nightly: file }, bazelJobs(file), pair, 0, date);
    if (!source.commits.size) continue;
    for (const key of ['gradle', 'bazel']) {
      const time = median(source[key].filter(timedSuccess).map(a => a.durationSeconds));
      day[key] = { ...day[key], median: time, carriedFrom: date };
    }
    filled = true;
  }
  return filled;
}

export function jobPageModel(page, file, days, requested, job) {
  const releases = page === 'releases';
  const jobs = ciModel(releases ? file : nightlyJobs(file), days, job, { allJobs: true });
  const channels = releases ? RELEASE_CHANNELS.map(channel => ({
    ...channel,
    android: releaseBuilds(file, days, channel, 'Android'),
    ios: releaseBuilds(file, days, channel, 'iOS'),
  })) : [];
  const tabs = releases ? channels.map(({ id, label }) => ({ id, label })) : [
    { id: 'ios-ui-test', label: 'iOS UI tests' },
    { id: 'ios-framework-size', label: 'iOS framework' },
  ];
  tabs.push({ id: 'jobs', label: 'Jobs' });
  const first = channels.find(c => [...c.android, ...c.ios].some(a => a.conclusion !== 'skipped'));
  const view = tabs.find(tab => tab.id === requested)?.id ?? (job ? 'jobs' : first?.id ?? tabs[0].id);
  if (view === 'jobs') return { tabs, view, jobs };

  let title, note, lines;
  if (releases) {
    const channel = channels.find(c => c.id === view);
    title = `${channel.label} builds`;
    note = view === 'production' ? 'Tagged releases' : 'Builds on main';
    lines = [comparisonSeries('android', 'Android', channel.android), comparisonSeries('ios', 'iOS', channel.ios)];
  } else {
    const pair = JOB_PAIRS.find(p => p.id === view);
    const runs = pairedRuns({ nightly: file }, bazelJobs(file), pair, days, file.generated);
    title = pair.title;
    note = `Matching commits on main. ${pair.note}`;
    lines = [
      comparisonSeries('gradle', 'Gradle', runs.allGradle, runs.commits),
      comparisonSeries('bazel', 'Bazel', runs.allBazel, runs.commits),
    ];
  }
  const dates = [...new Set(lines.flatMap(line => line.dates))].sort();
  const chart = dates.map(date => ({ date, ...Object.fromEntries(lines.map(line => [line.key, line.daily(date)])) }));
  if (view === 'ios-ui-test' && backfillUiTestPairs(chart, file)) {
    note += '. Missing pairs on Dec 27, 28 and 30 use the times of an earlier day. Only measured runs count toward the medians';
  }
  const series = lines.map(({ key, label, median, count }) => ({ key, label, median, count }));
  return { tabs, view, jobs, title, note, series, chart };
}

function passedDays(attempts) {
  return new Map(dailyStats(attempts).filter((d) => !d.carriedFrom && d.median !== null).map((d) => [d.date, d]));
}

export function jobPairsModel(files, days) {
  const merged = bazelJobs(files.ci, files.nightly);
  const until = merged.generated;
  return JOB_PAIRS.map((pair) => {
    const runs = pairedRuns(files, merged, pair, days, until);
    const gradle = passedDays(runs.gradle);
    const gradleDays = new Map(runs.gradle.filter((a) => a.conclusion === 'success').map((a) => [`${a.date}|${a.headSha}`, a]));
    const pushRuns = runs.bazel.filter((a) => a.event === 'push');
    const bazelDays = passedDays([
      ...runs.bazel.filter((a) => a.event !== 'push'),
      ...[...gradleDays.values()].flatMap(({ date, headSha }) => pushRuns.filter((a) => a.headSha === headSha).map((a) => ({ ...a, date }))),
    ]);
    const dates = [...new Set([...gradle.keys(), ...bazelDays.keys()])].sort();
    const chart = dates.map((date) => ({
      date,
      gradle: gradle.get(date)?.median ?? null,
      bazel: bazelDays.get(date)?.median ?? null,
      lowSample: gradle.get(date)?.lowSample !== false || bazelDays.get(date)?.lowSample !== false,
    }));
    return { ...pair, chart, gradleMedian: chart.at(-1)?.gradle ?? null, bazelMedian: chart.at(-1)?.bazel ?? null };
  });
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
    { name: 'Android size', href: 'android-size.html', tiles: [{ ...size.android.tiles[0], href: 'android-size.html' }] },
    { name: 'iOS size', href: 'ios-size.html', tiles: size.tiles.slice(0, 3).map((t) => ({ ...t, href: 'ios-size.html' })) },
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

const BENCHMARKS = 'performance/benchmarks.json';
const PROFILE = 'performance/baseline-profile.json';

export const STARTUP_MODES = [
  { id: 'cold', mode: 'cold', label: 'Cold start', test: 'StartupBenchmarks.shouldMeasureColdStartupGivenPartialCompilation' },
  { id: 'warm', mode: 'warm', label: 'Warm start', test: 'StartupBenchmarks.shouldMeasureWarmStartupGivenPartialCompilation' },
  { id: 'hot', mode: 'hot', label: 'Hot start', test: 'StartupBenchmarks.shouldMeasureHotStartupGivenPartialCompilation' },
  { id: 'cold-no-profile', mode: 'cold', label: 'Cold start, no baseline profile', test: 'StartupBenchmarks.shouldMeasureColdStartupGivenNoCompilation' },
];

export const STARTUP_TABS = [
  { id: 'all', label: 'All' },
  { id: 'cold', label: 'Cold' },
  { id: 'warm', label: 'Warm' },
  { id: 'hot', label: 'Hot' },
];

export const JOURNEYS = [
  { id: 'discover', label: 'Discover scroll', test: 'DiscoverScrollBenchmark.shouldMeasureDiscoverScrollFramesGivenPartialCompilation' },
  { id: 'show-details', label: 'Show details scroll', test: 'ShowDetailsBenchmark.shouldMeasureShowDetailsScrollFramesGivenPartialCompilation' },
  { id: 'search', label: 'Search', test: 'SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation' },
  { id: 'my-shows', label: 'My Shows', test: 'MyShowsBenchmark.shouldMeasureMyShowsJourneyFramesGivenPartialCompilation' },
  { id: 'up-next', label: 'Up Next', test: 'UpNextBenchmark.shouldMeasureUpNextJourneyFramesGivenPartialCompilation' },
  { id: 'profile', label: 'Profile', test: 'ProfileBenchmark.shouldMeasureProfileJourneyFramesGivenPartialCompilation' },
];

export const METRICS = [
  {
    id: 'startup',
    label: 'Time to initial display',
    category: 'Loading',
    metric: 'timeToInitialDisplayMs',
    journeys: STARTUP_MODES,
    description: 'Launch to the first frame of Discover',
  },
  {
    id: 'frame-duration',
    label: 'Frame duration, CPU',
    category: 'Rendering',
    metric: 'frameDurationCpuMs',
    journeys: JOURNEYS,
    description: 'CPU time to draw each frame',
  },
  {
    id: 'frame-overrun',
    label: 'Frame overrun',
    category: 'Rendering',
    metric: 'frameOverrunMs',
    journeys: JOURNEYS,
    description: 'Time past each frame deadline. Below zero is on time.',
  },
];

const metricHref = (metric, journey) => `metric.html?metric=${metric.id}&journey=${journey.id}`;

function benchmarkRow(series, metric, journey, days, until) {
  const key = `${journey.test}/${metric.metric}`;
  const median = metricPoints(series, `${key}/median`, days, until);
  const p90ByKey = new Map(metricPoints(series, `${key}/p90`, days, until).map((p) => [`${p.date}|${p.commit}`, p.value]));
  const rolling = rollingByKey(series[`${key}/median`] ?? []);
  const change = changePercent(median);
  return {
    id: journey.id,
    label: journey.label,
    median: median.at(-1)?.value ?? null,
    p90: p90ByKey.get(`${median.at(-1)?.date}|${median.at(-1)?.commit}`) ?? null,
    change,
    tone: tone(change, true),
    points: median,
    chart: median.map((p) => ({
      date: p.date,
      commit: p.commit,
      median: p.value,
      p90: p90ByKey.get(`${p.date}|${p.commit}`) ?? null,
      rolling: { median: rolling.get(runKey(p)) ?? null },
    })),
    href: metricHref(metric, journey),
  };
}

export function benchmarksModel(file, days, modeId) {
  const mode = STARTUP_TABS.find((t) => t.id === modeId) ?? STARTUP_TABS[0];
  const until = file.generated;
  const series = file.series?.[BENCHMARKS] ?? {};
  const [startupMetric, durationMetric, overrunMetric] = METRICS;
  const startup = STARTUP_MODES.map((m) => ({ ...benchmarkRow(series, startupMetric, m, days, until), mode: m.mode }));
  const journeys = JOURNEYS.map((journey) => ({
    ...benchmarkRow(series, durationMetric, journey, days, until),
    overrunP90: benchmarkRow(series, overrunMetric, journey, days, until).p90,
  })).filter((row) => row.points.length);
  const lines = startup.slice(0, 3);
  const byRun = new Map();
  for (const row of lines) {
    for (const p of row.chart) {
      const run = byRun.get(runKey(p)) ?? { date: p.date, commit: p.commit, cold: null, warm: null, hot: null };
      run[row.id] = p.median;
      byRun.set(runKey(p), run);
    }
  }
  const tiles = [
    ...lines.map((row) => tile(row.label, row.points, formatMs, { href: row.href })),
    tile('Baseline profile rules', metricPoints(file.series?.[PROFILE] ?? {}, 'rules', days, until), formatInt, { lowerIsBetter: false }),
  ];
  const selected = lines.find((row) => row.id === mode.id);
  return {
    tabs: STARTUP_TABS.map((t) => ({ ...t, selected: t === mode })),
    mode: mode.id,
    modeLabel: selected?.label ?? null,
    tiles,
    chart: selected ? selected.chart : [...byRun.values()].sort((a, b) => a.date.localeCompare(b.date)),
    startup: startup.filter((row) => row.points.length && (!selected || row.mode === mode.id)),
    journeys,
    empty: startup.every((row) => !row.points.length) && !journeys.length,
  };
}

export function metricModel(file, days, metricId, journeyId) {
  const until = file.generated;
  const metric = METRICS.find((m) => m.id === metricId) ?? METRICS[0];
  const menu = [...new Set(METRICS.map((m) => m.category))].map((category) => ({
    category,
    items: METRICS.filter((m) => m.category === category).map((m) => ({ id: m.id, label: m.label, selected: m.id === metric.id })),
  }));
  const journey = metric.journeys?.find((j) => j.id === journeyId) ?? metric.journeys?.[0] ?? null;
  const journeys = (metric.journeys ?? []).map((j) => ({ id: j.id, label: j.label, selected: j.id === journey?.id }));
  const row = journey ? benchmarkRow(file.series?.[BENCHMARKS] ?? {}, metric, journey, days, until) : null;
  return {
    menu,
    metric: { id: metric.id, label: metric.label, category: metric.category, description: metric.description },
    journeys,
    journey: journey ? { id: journey.id, label: journey.label } : null,
    chart: row?.chart ?? [],
    runs: runChanges(row?.chart ?? []).reverse(),
    empty: !row?.points.length,
  };
}

export function pairSummaryModel(files, days) {
  const merged = bazelJobs(files.ci, files.nightly);
  const until = merged.generated;
  return JOB_PAIRS.map((pair) => {
    const runs = pairedRuns(files, merged, pair, days, until);
    const cases = pair.id === 'build-ios' ? buildCases(runs, files['bazel-build-data']) : {};
    return { id: pair.id, title: pair.title, runs: pair.runs, ...pairStats(runs.commits, runs), ...cases };
  });
}

function pairStats(commits, runs) {
  const stats = (attempts) => jobStats(attempts.filter((a) => commits.has(a.headSha)));
  const gradle = stats(runs.gradle);
  const bazel = stats(runs.bazel);
  const saved = gradle.median === null || bazel.median === null ? null : gradle.median - bazel.median;
  return { pairs: commits.size, gradle, bazel, saved };
}

const PROFILE_SCOPES = {
  benchmarkApk: 'Benchmark APK',
  bothApks: 'App and benchmark APKs',
  profiles: 'Baseline profiles',
};

function profileExclusion(rows, scope) {
  const gradle = rows.filter((row) => row.tool === 'gradle');
  const bazel = rows.filter((row) => row.tool === 'bazel');
  if (!gradle.length) return 'Bazel only';
  if (!bazel.length) return 'Gradle only';
  if (gradle.length !== 1 || bazel.length !== 1) return 'Duplicate job';
  const [a] = gradle;
  const [b] = bazel;
  if (a.event !== b.event || a.branch !== b.branch) return 'Different triggers';
  if (!a.headSha || a.headSha !== b.headSha) return 'Different commits';
  if (rows.some((row) => !Number.isFinite(row.buildSeconds))) return 'Build incomplete';
  if (scope === 'profiles') {
    if (rows.some((row) => !Number.isFinite(row.throughCheckSeconds))) return 'Profile incomplete';
  } else if (rows.some((row) => row.status !== 'success')) return 'Job incomplete';
  const required = ['image', 'jdk', 'sdk', 'kotlin', 'cache'];
  if (scope === 'profiles') required.push('device');
  if (rows.some((row) => required.some((key) => !row.inputs[key]))) return 'Missing inputs';
  if (scope === 'benchmarkApk' && rows.some((row) =>
    ['restored', 'previous'].includes(row.inputs.cache) !== Number.isFinite(row.restoreSeconds)
    || (row.inputs.cache === 'store' && !Number.isFinite(row.saveSeconds)))) return 'Cache state mismatch';
  if (scope === 'benchmarkApk' && rows.some(({ inputs }) => inputs.cache === 'previous'
    && (!inputs.cacheRun || !inputs.cacheAttempt || !inputs.cacheCommit))) return 'Missing cache source';
  const fields = new Set([...Object.keys(a.inputs), ...Object.keys(b.inputs)]);
  if (a.labels.join() !== b.labels.join() || [...fields].some((key) => a.inputs[key] !== b.inputs[key])) return 'Different inputs';
  return null;
}

export function baselineProfilesModel(file, days) {
  const attempts = new Map();
  for (const job of new Map(file.jobs.map((row) => [row.jobId, row])).values()) {
    const key = `${job.runId}/${job.scope}/${job.attempt}`;
    if (!attempts.has(key)) attempts.set(key, { date: job.date, runId: job.runId, attempt: job.attempt, scope: job.scope, rows: [] });
    attempts.get(key).rows.push(job);
  }

  // Count one pair per run even if an earlier successful pair lies outside the selected date range.
  const counted = new Set();
  const ordered = [...attempts.values()].sort((a, b) => a.runId - b.runId || a.attempt - b.attempt);
  for (const entry of ordered) {
    const { rows, scope, runId } = entry;
    rows.sort((a, b) => Number(b.tool === 'gradle') - Number(a.tool === 'gradle'));
    const key = `${runId}/${scope}`;
    entry.reason = profileExclusion(rows, scope) ?? (counted.has(key) ? 'Already counted' : null);
    if (!entry.reason) {
      counted.add(key);
      const [gradle, bazel] = rows;
      entry.buildSaved = gradle.buildSeconds - bazel.buildSeconds;
      entry.saved = scope === 'profiles' ? gradle.throughCheckSeconds - bazel.throughCheckSeconds : entry.buildSaved;
    }
  }
  const groups = new Map();
  for (const entry of cutRange(ordered.reverse(), days, file.generated)) {
    const first = entry.rows[0];
    const event = first.event === 'schedule' && first.branch === 'main' ? 'Scheduled' : `Manual · ${first.branch}`;
    const title = `${PROFILE_SCOPES[entry.scope]} · ${event}`;
    if (!groups.has(title)) groups.set(title, { title, scope: entry.scope, attempts: [] });
    groups.get(title).attempts.push(entry);
  }
  return [...groups.values()].map((group) => {
    const pairs = group.attempts.filter((a) => !a.reason);
    const caches = [...new Set(pairs.map((a) => a.rows[0].inputs.cache))];
    const summaries = caches.map((cache) => {
      const samples = pairs.filter((a) => a.rows[0].inputs.cache === cache);
      const saved = samples.map((a) => a.saved);
      return { cache, pairs: samples.length, median: median(saved), p90: saved.length >= LOW_SAMPLE_RUNS ? percentile(saved, 90) : null };
    });
    const rows = group.attempts.flatMap((entry) => entry.rows);
    const publicationFailed = (row) => row.openPr === 'failure' || row.mergePr === 'failure';
    return {
      ...group,
      summaries,
      retries: group.attempts.filter((a) => a.attempt > 1).length,
      firstFailures: rows.filter((row) => row.attempt === 1 && FAILED.has(row.status) && !publicationFailed(row)).length,
      timeouts: rows.filter((row) => row.status === 'timed_out').length,
      publicationFailures: rows.filter(publicationFailed).length,
    };
  });
}

const RAN_ACTIONS = '/ran-actions';
const RAN_ACTIONS_LIMIT = 50;

function ranActionsByCommit(buildData) {
  const data = buildData?.series?.[BAZEL_BUILD_DATA] ?? {};
  const steps = Object.fromEntries(Object.entries(data).filter(([name]) => name.endsWith(RAN_ACTIONS)));
  const ran = new Map();
  for (const { commit, value } of sumMetrics(steps, '')) ran.set(commit, Math.max(value, ran.get(commit) ?? 0));
  return ran;
}

function buildCases(runs, buildData) {
  const ran = ranActionsByCommit(buildData);
  const known = [...runs.commits].filter((commit) => ran.has(commit));
  const caseStats = (title, matches) => ({ title, ...pairStats(new Set(known.filter((commit) => matches(ran.get(commit)))), runs) });
  return {
    cases: [
      caseStats('nothing built again', (actions) => actions <= RAN_ACTIONS_LIMIT),
      caseStats('Kotlin changed', (actions) => actions > RAN_ACTIONS_LIMIT),
    ],
    leftOut: runs.commits.size - known.length,
  };
}

const BAZEL_BUILD_DATA = 'build-data/bazel-build-ios.json';
const BAZEL_FRAMEWORK = 'size/ios-framework-bazel.json';
const CRITICAL_PATH = '/critical-path';

export function bazelBuildDataModel(buildData, size, days) {
  const until = buildData?.generated;
  const data = buildData?.series?.[BAZEL_BUILD_DATA] ?? {};
  const restores = metricPoints(data, 'disk-cache/restored', days, until);
  const found = restores.filter((p) => p.value === 1).length;
  const steps = Object.keys(data)
    .filter((name) => name.endsWith(CRITICAL_PATH))
    .map((name) => name.slice(0, -CRITICAL_PATH.length))
    .map((step) => {
      const criticalPath = metricPoints(data, `${step}${CRITICAL_PATH}`, days, until);
      const last = criticalPath.at(-1);
      const latest = (metric) => (last && data[`${step}/${metric}`]?.find((p) => runKey(p) === runKey(last))?.value) ?? null;
      return {
        last,
        step,
        criticalPath: median(criticalPath.map((p) => p.value)),
        latestCriticalPath: last?.value ?? null,
        wallTime: latest('wall-time'),
        analysisTime: latest('analysis-time'),
        actions: latest('actions'),
        ranActions: latest('ran-actions'),
        diskCacheHits: latest('disk-cache-hits'),
      };
    })
    .filter((row) => row.last);
  const newest = steps.reduce((date, row) => (row.last.date > date ? row.last.date : date), '');
  const current = steps.filter((row) => row.last.date === newest).map(({ last, ...row }) => row);
  const latestTotal = (file) => {
    const total = cutRange(sumMetrics(size?.series?.[file] ?? {}, 'section/'), days, size?.generated);
    return total.at(-1)?.value ?? null;
  };
  return {
    restores: restores.length,
    restoresFound: found,
    restoreShare: restores.length ? (found / restores.length) * 100 : null,
    steps: current,
    framework: { gradle: latestTotal(FRAMEWORK), bazel: latestTotal(BAZEL_FRAMEWORK) },
  };
}
