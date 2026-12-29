import * as Plot from 'https://cdn.jsdelivr.net/npm/@observablehq/plot@0.6.17/+esm';
import * as d3 from 'https://cdn.jsdelivr.net/npm/d3@7.9.0/+esm';
import { RANGES, LOW_SAMPLE_RUNS, dateTickCount, tipLeft } from './series.js';
import { baselineProfilesModel } from './models.js';
import { PAGES, navGroups, sizeModel, ciModel, bazelJobs, nightlyJobs, jobTitle, jobPageModel, pairSummaryModel, bazelBuildDataModel, overviewModel, buildTimesModel, jobPairsModel, benchmarksModel, metricModel, visibleTiles, pageLink, sortJobs, formatMB, formatPercent, formatDuration, formatBuildTime, formatMs, formatInt, ROLLING_DAYS, keepOpen } from './models.js';

const SVG = 'http://www.w3.org/2000/svg';
const root = document.documentElement;
const params = new URLSearchParams(location.search);
const preview = params.get('preview') === '1';
const pageKey = document.body.dataset.page;
const state = {
  range: RANGES.find((r) => r.id === params.get('range')) ?? RANGES.find((r) => r.id === '1w'),
  job: params.get('job'),
  view: location.hash.slice(1),
  group: params.get('group'),
  scenario: params.get('scenario'),
  metric: params.get('metric'),
  journey: params.get('journey'),
  mode: params.get('mode'),
  sort: { key: 'median', descending: true },
};

const storedTheme = localStorage.getItem('theme');
if (storedTheme) root.dataset.theme = storedTheme;
const isDark = () => (root.dataset.theme ? root.dataset.theme === 'dark' : matchMedia('(prefers-color-scheme: dark)').matches);

const h = (tag, props = {}, ...kids) => {
  const el = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (key === 'class') el.className = value;
    else if (key.startsWith('on')) el.addEventListener(key.slice(2), value);
    else el.setAttribute(key, value);
  }
  el.append(...kids.flat(Infinity).filter((kid) => kid !== null && kid !== undefined && kid !== false));
  return el;
};

const svgIcon = (path) => {
  const svg = document.createElementNS(SVG, 'svg');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('width', '20');
  svg.setAttribute('height', '20');
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('fill', 'none');
  svg.setAttribute('stroke', 'currentColor');
  svg.setAttribute('stroke-width', '2');
  const p = document.createElementNS(SVG, 'path');
  p.setAttribute('d', path);
  svg.append(p);
  return svg;
};

const NAV_ICONS = {
  home: 'M3 10.5 12 3l9 7.5V21h-6v-6H9v6H3z',
  pulse: 'M3 12h4l3-8 4 16 3-8h4',
  wrench: 'M14.7 6.3a1 1 0 000 1.4l1.6 1.6a1 1 0 001.4 0l3.77-3.77a6 6 0 01-7.94 7.94l-6.91 6.91a2.12 2.12 0 01-3-3l6.91-6.91a6 6 0 017.94-7.94l-3.76 3.76z',
};

const CHEVRON = 'M6 9l6 6 6-6';

const MOON = 'M21 12.8A9 9 0 1111.2 3a7 7 0 009.8 9.8z';
const SUN = 'M12 4V2M12 22v-2M4 12H2M22 12h-2M5.6 5.6L4.2 4.2M19.8 19.8l-1.4-1.4M5.6 18.4l-1.4 1.4M19.8 4.2l-1.4 1.4M12 17a5 5 0 100-10 5 5 0 000 10z';

const query = (extra = {}) => {
  const q = new URLSearchParams();
  if (preview) q.set('preview', '1');
  q.set('range', state.range.id);
  for (const [key, value] of Object.entries(extra)) if (value) q.set(key, value);
  return `?${q}`;
};

const link = (href) => pageLink(href, { preview, range: state.range.id });

const spark = (points) => {
  const svg = document.createElementNS(SVG, 'svg');
  svg.setAttribute('viewBox', '0 0 120 28');
  svg.setAttribute('width', '120');
  svg.setAttribute('height', '28');
  svg.setAttribute('aria-hidden', 'true');
  svg.setAttribute('class', 'spark');
  if (points.length > 1) {
    const values = points.map((p) => p.value);
    const lo = Math.min(...values);
    const span = Math.max(...values) - lo || 1;
    const path = document.createElementNS(SVG, 'path');
    path.setAttribute('d', values.map((v, i) => `${i ? 'L' : 'M'}${(2 + i * (116 / (values.length - 1))).toFixed(1)} ${(24 - ((v - lo) / span) * 20).toFixed(1)}`).join(' '));
    svg.append(path);
  }
  return svg;
};

const formatDate = d3.utcFormat('%-d %b %Y');
const shortDate = d3.utcFormat('%-d %b');
const NO_SUCCESS = 'No successful runs';

const CHART_HEIGHT = 300;
let chartObservers = [];

const LINE = ['a', 'b', 'c'];

function lineChart({ rows, a, b, lines, yLabel, yFormat, zero, label, allowSingle = false }) {
  const data = rows.map((row) => ({ ...row, t: new Date(row.date) }));
  const unsuccessful = data.filter((row) => row.noSuccess);
  const gaps = data.filter(row => row.gap);
  if (!data.length || (data.length === 1 && !allowSingle && !unsuccessful.length && !data[0].carriedFrom)) return h('div', { class: 'empty' }, 'Not enough data in this range.');
  const margin = { top: 20, bottom: 50, left: 76, right: 16 };
  const series = lines ?? [a, b].filter(Boolean);
  const averaged = (s, r) => (r.rolling?.[s.field] == null ? null : { ...r, [s.field]: r.rolling[s.field] });
  const trends = series.flatMap((s) =>
    s.field && data.some((r) => averaged(s, r))
      ? [{ value: (r) => (averaged(s, r) ? s.value(averaged(s, r)) : null), format: (r) => (averaged(s, r) ? s.format(averaged(s, r)) : '–') }]
      : [],
  );
  const present = (s, i) => i >= 0 && i < data.length && s.value(data[i]) !== null;
  const marked = (s) => (data.length <= 60 ? data : data.filter((_, i) => present(s, i) && !present(s, i - 1) && !present(s, i + 1)));
  const tip = h('div', { class: 'tip', role: 'status', hidden: '' });
  const box = h('div', { class: 'chart-box', style: `min-height:${CHART_HEIGHT}px` }, tip);
  let drawnWidth = 0;

  const draw = (width) => {
    const plot = Plot.plot({
      width,
      height: CHART_HEIGHT,
      marginTop: margin.top,
      marginBottom: margin.bottom,
      marginLeft: margin.left,
      marginRight: margin.right,
      ariaLabel: label,
      x: { type: 'utc', label: 'Date', labelAnchor: 'center', labelArrow: 'none', ticks: dateTickCount(data[0].date, data.at(-1).date, Math.max(2, Math.floor(width / 140))), tickFormat: shortDate },
      y: { label: yLabel, labelAnchor: 'center', labelArrow: 'none', grid: true, nice: true, zero: !!zero, tickFormat: yFormat },
      marks: [
        gaps.length ? Plot.ruleX(gaps, { x: 't', className: 'comparison-gap', ariaLabel: 'No matching times' }) : null,
        unsuccessful.length ? Plot.ruleX(unsuccessful, { x: 't', className: 'no-success', ariaLabel: NO_SUCCESS }) : null,
        unsuccessful.length ? Plot.dot(unsuccessful, { x: 't', y: 'elapsed', r: 5, className: 'no-success', ariaLabel: 'Unsuccessful run time' }) : null,
        ...trends.map((t) => Plot.lineY(data, { x: 't', y: t.value, className: 'rolling' })),
        ...series.map((s, i) => Plot.lineY(data, { x: 't', y: s.value, className: `line-${s.style ?? LINE[i]}` })),
        ...series.map((s, i) => Plot.dot(marked(s), { x: 't', y: s.value, r: 3, className: `dots-${s.style ?? LINE[i]}` })),
      ],
    });
    const xs = plot.scale('x');
    const ys = plot.scale('y');
    const px = data.map((row) => xs.apply(row.t));
    const nearest = d3.bisector((x) => x).center;
    const svg = d3.select(plot);
    const guide = svg.append('line').attr('class', 'guide').attr('y1', margin.top).attr('y2', CHART_HEIGHT - margin.bottom).style('display', 'none');
    const dots = series.map((s, i) => svg.append('circle').attr('class', `dot-${s.style ?? LINE[i]}`).attr('r', 5).style('display', 'none'));
    svg.on('pointermove', (event) => {
      const [x] = d3.pointer(event, plot);
      const i = nearest(px, x);
      const row = data[i];
      guide.attr('x1', px[i]).attr('x2', px[i]).style('display', row.noSuccess ? 'none' : null);
      series.forEach((s, k) => dots[k].attr('cx', px[i]).attr('cy', ys.apply(s.value(row))).style('display', s.value(row) === null ? 'none' : null));
      const kv = (swatch, k, v, cls = '') =>
        h('div', { class: 'kv' }, h('span', {}, ...(swatch ? [h('span', { class: `swatch ${swatch}`, 'aria-hidden': 'true' })] : []), k), h('span', { class: `num ${cls}` }, v));
      const group = (items) => (items.length ? [h('div', { class: 'group' }, ...items)] : []);
      tip.replaceChildren(
        h('div', { class: 'when' }, formatDate(row.t)),
        ...group(row.noSuccess ? [] : series.map((s, k) => kv(s.style ?? LINE[k], s.label, s.format(row)))),
        ...group(trends.map((t) => kv('rolling', `${ROLLING_DAYS}-day average`, t.format(row)))),
        ...group((row.extra ?? []).map(([k, v, cls]) => kv(null, k, v, cls))),
        ...(row.note ? [h('div', { class: 'note soft' }, row.note)] : []),
      );
      tip.hidden = false;
      tip.style.left = `${tipLeft(px[i], tip.offsetWidth, width)}px`;
    });
    svg.on('pointerleave', () => {
      guide.style('display', 'none');
      dots.forEach((dot) => dot.style('display', 'none'));
      tip.hidden = true;
    });
    box.querySelector('svg')?.remove();
    box.prepend(plot);
  };

  const observer = new ResizeObserver(([entry]) => {
    const width = Math.floor(entry.contentRect.width);
    if (width > 0 && width !== drawnWidth) {
      drawnWidth = width;
      draw(width);
    }
  });
  observer.observe(box);
  chartObservers.push(observer);

  const legend = h(
    'div',
    { class: 'legend' },
    series.map((s, i) => h('span', {}, h('span', { class: `swatch ${s.style ?? LINE[i]}`, 'aria-hidden': 'true' }), s.label)),
    gaps.length ? h('span', {}, h('span', { class: 'swatch comparison-gap', 'aria-hidden': 'true' }), 'No matching times') : null,
    unsuccessful.length ? h('span', {}, h('span', { class: 'swatch no-success', 'aria-hidden': 'true' }), NO_SUCCESS) : null,
    trends.length
      ? h('span', {}, h('span', { class: 'swatch rolling', 'aria-hidden': 'true' }), `${ROLLING_DAYS}-day rolling average`)
      : null,
  );
  return h('div', {}, box, legend);
}

const tileCard = (t) =>
  h(
    'div',
    { class: 'card tile' },
    h('div', { class: 'muted' }, t.label),
    h('div', { class: `num value${t.compact ? ' compact' : ''}` }, t.value),
    h('div', { class: `change ${t.tone}` }, t.points.length > 1 ? `${t.changeText} in range` : t.changeText),
  );

const heading = (title, subtitle) =>
  h(
    'div',
    { class: 'head' },
    h('div', {}, h('h1', {}, title), h('div', { class: 'muted' }, subtitle)),
    h(
      'div',
      { class: 'range', role: 'group', 'aria-label': 'Date range' },
      RANGES.map((r) =>
        h(
          'button',
          {
            class: 'seg',
            'aria-pressed': String(r === state.range),
            onclick: () => {
              state.range = r;
              history.replaceState(null, '', query({ job: state.job, group: state.group, scenario: state.scenario, metric: state.metric, journey: state.journey, mode: state.mode }));
              render();
            },
          },
          r.label,
        ),
      ),
    ),
  );

function overviewPage(files) {
  const model = overviewModel(files, state.range.days, preview);
  return [
    heading(PAGES.overview.title, PAGES.overview.subtitle),
    model.groups.length ? null : h('div', { class: 'card empty', style: 'margin-top:24px' }, 'No metric has data yet.'),
    ...model.groups.map((group) =>
      h(
        'section',
        { class: 'group' },
        h('div', { class: 'group-head' }, h('h2', {}, group.name), h('a', { href: link(group.href) }, `Open ${group.name} ›`)),
        h(
          'div',
          { class: 'group-tiles' },
          group.tiles.map((t) =>
            h(
              'a',
              { class: 'card tile', href: link(t.href) },
              h('div', { class: 'muted' }, t.label),
              h('div', { class: 'tile-body' }, h('div', {}, h('div', { class: 'num value' }, t.value), h('div', { class: `num change ${t.tone}` }, t.changeText)), spark(t.points)),
            ),
          ),
        ),
      ),
    ),
    h(
      'section',
      { class: 'card panel flush', style: 'margin-top:28px' },
      h('div', { class: 'panel-head' }, h('h2', {}, 'Risk lanes')),
      model.attention.length
        ? model.attention.map((row) =>
            h(
              'a',
              { class: 'row cols-attention', href: link(row.href) },
              h('span', {}, h('span', { style: 'font-weight:500' }, row.label), h('span', { class: 'muted' }, ` · ${row.group}`)),
              h('span', { class: 'num r' }, row.value),
              h('span', { class: `num r ${row.tone}`, style: 'font-weight:500' }, row.changeText),
              h('span', { class: 'muted', 'aria-hidden': 'true' }, '›'),
            ),
          )
        : h('div', { class: 'empty' }, 'No risk lanes.'),
    ),
    h(
      'section',
      { class: 'card panel flush', style: 'margin-top:28px' },
      h('div', { class: 'panel-head' }, h('h2', {}, 'Scheduled runs')),
      model.scheduled.length
        ? model.scheduled.map((row) =>
            h(
              row.url ? 'a' : 'div',
              { class: 'row cols-scheduled', ...(row.url ? { href: row.url } : {}) },
              h('span', { style: 'font-weight:500' }, row.name),
              h('span', { class: 'num r muted' }, row.date ? formatDate(new Date(row.date)) : 'Never ran'),
              h('span', { class: `r ${row.tone}`, style: 'font-weight:500' }, row.label),
              h('span', { class: 'muted', 'aria-hidden': 'true' }, row.url ? '›' : ''),
            ),
          )
        : h('div', { class: 'empty' }, 'No scheduled workflows.'),
    ),
  ];
}

function androidSizePage(files) {
  const model = sizeModel(files.size, state.range.days);
  return [
    heading(PAGES.androidSize.title, PAGES.androidSize.subtitle),
    h('div', { class: 'tiles' }, visibleTiles(model.android.tiles, preview).map(tileCard)),
    h(
      'section',
      { class: 'card panel chart' },
      h('h2', {}, 'Android app size'),
      h('div', { class: 'muted' }, 'Release APK after each push to main'),
      lineChart({
        rows: model.android.chart,
        a: { label: 'Download size', value: (r) => r.download / 1e6, format: (r) => formatMB(r.download) },
        b: { label: 'APK size', value: (r) => (r.apk === null ? null : r.apk / 1e6), format: (r) => (r.apk === null ? '–' : formatMB(r.apk)) },
        yLabel: 'Size (MB)',
        yFormat: (v) => v.toFixed(1),
        label: 'Android app size over time',
      }),
    ),
  ];
}

function iosSizePage(files) {
  const model = sizeModel(files.size, state.range.days);
  const rows = model.chart;
  return [
    heading(PAGES.iosSize.title, PAGES.iosSize.subtitle),
    h('div', { class: 'tiles' }, visibleTiles(model.tiles, preview).map(tileCard)),
    h(
      'section',
      { class: 'card panel chart' },
      h('h2', {}, 'iOS framework size'),
      h('div', { class: 'muted' }, 'Binary and __text section, by day'),
      lineChart({
        rows,
        a: { label: 'Framework binary', field: 'total', value: (r) => r.total / 1e6, format: (r) => formatMB(r.total) },
        b: { label: '__text section', value: (r) => (r.text === null ? null : r.text / 1e6), format: (r) => (r.text === null ? '–' : formatMB(r.text)) },
        yLabel: 'Size (MB)',
        yFormat: (v) => v.toFixed(1),
        label: 'iOS framework size over time',
      }),
    ),
    h(
      'section',
      { class: 'card panel flush' },
      h('div', { class: 'panel-head' }, h('h2', {}, 'By module'), h('div', { class: 'muted' }, 'Objective-C bridge bytes per module')),
      h(
        'div',
        { class: 'scroll' },
        h(
          'div',
          { class: 'table' },
          h('div', { class: 'row head-row cols-size' }, h('span', {}, 'Module'), h('span', { class: 'r' }, 'Bridge bytes'), h('span', { class: 'r' }, 'Share'), h('span', { class: 'r' }, 'Change'), h('span', {}, 'Trend')),
          model.modules.map((m) =>
            h(
              'div',
              { class: 'row cols-size' },
              h('span', { class: 'num' }, m.name),
              h('span', { class: 'num r' }, formatMB(m.value)),
              h('span', { class: 'num r muted' }, `${(m.share * 100).toFixed(1)}%`),
              h('span', { class: `num r ${m.tone}`, style: 'font-weight:500' }, formatPercent(m.change)),
              spark(m.points),
            ),
          ),
        ),
      ),
      model.modules.length ? null : h('div', { class: 'empty' }, 'No module sizes in this range.'),
    ),
  ];
}

const JOB_COLUMNS = [
  { key: 'name', label: 'Job' },
  { key: 'median', label: 'Median' },
  { key: 'p90', label: 'P90' },
  { key: 'successRate', label: 'Success' },
  { key: 'reruns', label: 'Reruns' },
];

function sortHeader(column) {
  const active = state.sort.key === column.key;
  const sort = active ? (state.sort.descending ? 'descending' : 'ascending') : 'none';
  return h(
    'span',
    { class: column.key === 'name' ? '' : 'r', role: 'columnheader', 'aria-sort': sort },
    h(
      'button',
      {
        class: 'sort',
        onclick: () => {
          state.sort = active ? { key: column.key, descending: !state.sort.descending } : { key: column.key, descending: column.key !== 'name' };
          render();
        },
      },
      column.label,
      h('span', { class: active ? 'arrow' : 'arrow idle', 'aria-hidden': 'true' }, active && !state.sort.descending ? '▲' : '▼'),
    ),
  );
}

const ciPage = (files) => jobsPage(PAGES.ci, ciModel(files.ci, state.range.days, state.job), 'No CI job times yet.', 'Latest run on main');
const isJobPage = pageKey === 'releases' || pageKey === 'nightly';

function selectJobView(view, job = null, fromTable = false) {
  if (view === state.view && !job) return;
  state.view = view;
  state.job = job;
  render();
  const target = job ? '.job-picker' : '.view-pills [aria-pressed="true"], .view-picker';
  const control = [...document.querySelectorAll(target)].find(el => el.getClientRects().length);
  control?.focus({ preventScroll: true });
  if (fromTable) control?.scrollIntoView({ block: 'start' });
}

function jobControls(model, file) {
  const views = h('div', { class: 'job-views' },
    h('div', { class: 'view-pills', role: 'group', 'aria-label': 'Chart' },
      model.tabs.map(tab => h('button', {
        class: 'seg', 'aria-pressed': String(tab.id === model.view), onclick: () => selectJobView(tab.id),
      }, tab.label))),
    h('select', { class: 'view-picker', 'aria-label': 'Chart', onchange: event => selectJobView(event.target.value) },
      model.tabs.map(tab => h('option', { value: tab.id, ...(tab.id === model.view ? { selected: '' } : {}) }, tab.label))),
  );
  if (model.view !== 'jobs' || !file.jobs.length) return views;
  const names = file.jobs.map(job => job.name).sort((a, b) => a.localeCompare(b));
  const selected = model.jobs.selected;
  const picker = h('select', {
    class: 'job-picker', 'aria-label': 'Job', onchange: event => selectJobView('jobs', event.target.value),
  }, selected ? null : h('option', { value: '' }, 'Choose a job'),
  names.map(name => h('option', { value: name, ...(name === selected ? { selected: '' } : {}) }, jobTitle(name))));
  return [views, picker];
}

const samples = count => `${count} ${count === 1 ? 'run' : 'runs'}`;

function comparisonPanel(model) {
  const lines = model.series.map(({ key, label }) => ({
    label,
    style: key === 'bazel' ? 'bazel' : undefined,
    value: row => row[key].median === null ? null : row[key].median / 60,
    format: row => {
      const point = row[key];
      if (point.carriedFrom) return `${formatDuration(point.median)} from ${shortDate(new Date(point.carriedFrom))} · ${point.reason}`;
      return point.reason ?? `${formatDuration(point.median)} · ${samples(point.count)}`;
    },
  }));
  const tiles = model.series.map(({ label, median, count }, index) =>
    h('div', { class: 'card tile' },
      h('div', { class: 'muted' }, h('span', { class: `swatch ${lines[index].style ?? LINE[index]}`, 'aria-hidden': 'true' }), `${label} median`),
      h('div', { class: 'num value' }, formatDuration(median)),
      h('div', { class: 'change muted' }, `${samples(count)} in range`)));
  const rows = model.chart.map(row => ({
    ...row, gap: lines.every(line => line.value(row) === null),
  }));
  const chart = rows.some(row => !row.gap)
    ? lineChart({ rows, lines, allowSingle: true, yLabel: 'Run time (min)', yFormat: v => v.toFixed(1), zero: true, label: `${model.title} daily medians` })
    : h('div', { class: 'empty' }, rows.length
        ? rows.map(row => h('p', {}, [formatDate(new Date(row.date)), ...lines.map(line => `${line.label} · ${line.format(row)}`)].join(' | ')))
        : 'No runs in this range. Choose another date range or view.');
  return [
    h('div', { class: 'tiles comparison-tiles' }, tiles),
    h('section', { class: 'card panel chart' }, h('h2', {}, model.title),
      h('div', { class: 'muted' }, `Daily median of successful runs · ${model.note}.`), chart),
  ];
}

function comparisonPage(files) {
  const page = PAGES[pageKey];
  const file = files[pageKey];
  const model = jobPageModel(pageKey, file, state.range.days, state.view, state.job);
  const detail = model.view === 'jobs';
  state.view = model.view;
  state.job = detail ? model.jobs.selected : null;
  history.replaceState(null, '', query({ job: state.job }) + '#' + model.view);
  return [
    heading(page.title, page.subtitle),
    jobControls(model, pageKey === 'nightly' ? nightlyJobs(file) : file),
    detail ? jobDetails(model.jobs, 'No jobs in this range.') : comparisonPanel(model),
    jobsTable(model.jobs, 'Select a job to see its median and P90.', detail),
  ];
}

const bazelPage = (files) => [
  ...jobsPage(PAGES.bazel, ciModel(bazelJobs(files.ci, files.nightly), state.range.days, state.job, { allJobs: true }), 'No Bazel runs in this range.', 'Jobs in range'),
  pairSummaryTable(pairSummaryModel(files, state.range.days)),
  baselineProfileTables(baselineProfilesModel(files['baseline-profiles'], state.range.days)),
  buildDataTable(bazelBuildDataModel(files['bazel-build-data'], files.size, state.range.days)),
];

const tableSection = (title, note, columns, head, rows, { minWidth = 760, tracks = '' } = {}) =>
  h(
    'section',
    { class: 'card panel flush' },
    h('div', { class: 'panel-head' }, h('h2', {}, title), h('div', { class: 'muted' }, note)),
    h(
      'div',
      { class: 'scroll' },
      h(
        'div',
        { class: 'table', style: `min-width:${minWidth}px` },
        h('div', { class: `row head-row ${columns}`, style: tracks }, ...head.map((label, i) => h('span', { class: i ? 'r' : '' }, label))),
        rows,
      ),
    ),
  );

const pairCount = (count) => `${count} ${count === 1 ? 'pair' : 'pairs'}`;

const savedText = (saved) => (saved === null ? '–' : `${saved < 0 ? '−' : ''}${formatDuration(Math.abs(saved))}`);

const pairRow = (title, pair) =>
  h(
    'div',
    { class: 'row cols-pairs' },
    h('span', { class: 'num job-name' }, title, h('span', { class: 'muted' }, ` ${pairCount(pair.pairs)}`)),
    h('span', { class: 'num r' }, formatDuration(pair.gradle.median)),
    h('span', { class: 'num r muted' }, formatDuration(pair.gradle.p90)),
    h('span', { class: 'num r' }, formatDuration(pair.bazel.median)),
    h('span', { class: 'num r muted' }, formatDuration(pair.bazel.p90)),
    h('span', { class: `num r ${pair.saved !== null && pair.saved < 0 ? 'worse' : ''}` }, savedText(pair.saved)),
  );

const pairSummaryTable = (pairs) => {
  const leftOut = pairs
    .filter((pair) => pair.leftOut)
    .map((pair) => ` ${pair.title} breakdown omits ${pairCount(pair.leftOut)} without action counts.`);
  const note = 'Both jobs passed on the same commit on main. UI test times include the app build. Snapshot times exclude the wait for the test bundle. Saved = Gradle median − Bazel median.';
  return tableSection(
    'Gradle and Bazel pairs',
    `${note}${leftOut.join('')}`,
    'cols-pairs',
    ['Pair', 'Gradle median', 'Gradle P90', 'Bazel median', 'Bazel P90', 'Saved'],
    pairs.map((pair) => [pairRow(pair.title, pair), (pair.cases ?? []).map((c) => pairRow(`${pair.title}: ${c.title}`, c))]),
  );
};

const profileMetrics = {
  apkBytes: 'Benchmark APK size', appBytes: 'App APK size', baselineRules: 'Baseline rules', startupRules: 'Startup rules',
  missingRules: 'Missing rules', extraRules: 'Extra rules', cacheHits: 'Disk cache hits', actionCacheHits: 'Action cache hits', actions: 'Executed actions',
  analysisSeconds: 'Analysis', executionSeconds: 'Execution', criticalPathSeconds: 'Critical path', gradleTasks: 'Gradle tasks', gradleFromCache: 'Tasks from cache',
};

function profileJob(row) {
  const name = row.tool === 'gradle' ? 'Gradle' : 'Bazel';
  const result = row.openPr === 'failure' || row.mergePr === 'failure' ? 'PR failed'
    : row.profileCheck === 'failure' ? 'Check failed' : row.status.replaceAll('_', ' ');
  const input = row.inputs;
  const metrics = Object.entries(row.values).map(([key, value]) => {
    const format = key.endsWith('Bytes') ? formatMB : key.endsWith('Seconds') ? formatDuration : formatInt;
    return `${profileMetrics[key]}: ${format(value)}`;
  });
  return h(
    'details',
    { class: 'profile-job' },
    h('summary', {}, name,
      row.scope === 'benchmarkApk' && input.cache && ` · ${input.cache} cache`,
      h('span', { class: row.status === 'failure' ? 'worse' : 'muted' }, ` · ${result}`)),
    h('a', { href: row.url }, `Job ${row.jobId} ↗`),
    h('div', { class: 'muted' }, `Commit ${row.headSha.slice(0, 9)}`),
    row.failedStep && h('div', { class: 'worse' }, `Failed at “${row.failedStep}”`),
    input.image && h('div', {}, [input.image, `JDK ${input.jdk}`, `SDK ${input.sdk}`, `Kotlin ${input.kotlin}`, input.device, input.cache].filter(Boolean).join(' · ')),
    Number.isFinite(row.seedJobSeconds) && h('div', {}, `Cache preparation job: ${formatDuration(row.seedJobSeconds)}`),
    Number.isFinite(row.saveSeconds) && h('div', {}, `Cache upload: ${formatDuration(row.saveSeconds)}`),
    Number.isFinite(row.restoreSeconds) && h('div', {}, `Cache restore: ${formatDuration(row.restoreSeconds)}`),
    Number.isFinite(row.installMetadataSeconds) && h('div', {}, `Installation metadata ${formatDuration(row.installMetadataSeconds)}`),
    Number.isFinite(row.repeatSeconds) && h('div', {}, `Unchanged rebuild ${formatDuration(row.repeatSeconds)}`),
    metrics.map((metric) => h('div', {}, metric)),
  );
}

function baselineProfileTables(groups) {
  if (!groups.length) return h('section', { class: 'card panel' }, h('h2', {}, 'Android baseline profiles'), h('p', { class: 'muted' }, 'No weekly runs in this range.'));
  return groups.map((group) => {
    const profiles = group.scope === 'profiles';
    const tracks = `grid-template-columns:1.1fr 1.7fr repeat(${profiles ? 5 : 3}, 86px) 146px`;
    const stats = group.summaries.map(({ cache, pairs, median, p90 }) =>
      `${cache} cache · ${pairCount(pairs)} · median saved ${savedText(median)}${p90 === null ? '' : ` · P90 ${savedText(p90)}`}`,
    );
    return tableSection(
      `Android · ${group.title}`,
      [
        h('div', {}, stats.length ? stats.join(' / ') : 'No comparable pairs yet.'),
        h('div', {}, profiles ? 'Time saved through the profile check = Gradle − Bazel.' : 'Build time saved = Gradle − Bazel.'),
        h('div', {}, `Failed first attempts ${group.firstFailures} · Retries ${group.retries} · Timeouts ${group.timeouts} · PR failures ${group.publicationFailures}`),
      ],
      'cols-profiles',
      ['Date / try', 'Job', 'Queue', 'Build', ...(profiles ? ['Generation', 'Through check'] : []), 'Job time', 'Saved'],
      group.attempts.map((entry) => entry.rows.map((row, index) =>
        h('div', { class: 'row cols-profiles', style: tracks },
          h('span', { class: 'num' }, `${row.date} #${row.attempt}`),
          profileJob(row),
          [row.queuedSeconds, row.buildSeconds, ...(profiles ? [row.generationSeconds, row.throughCheckSeconds] : []), row.jobSeconds]
            .map((seconds) => h('span', { class: 'num r' }, formatDuration(seconds))),
          h('span', { class: `r ${entry.reason ? 'muted' : entry.saved < 0 ? 'worse' : 'better'}` },
            index ? '' : entry.reason ?? [savedText(entry.saved), profiles && h('div', { class: 'muted' }, `Build ${savedText(entry.buildSaved)}`)]),
        ),
      )),
      { minWidth: profiles ? 1010 : 820, tracks },
    );
  });
}

const STEP_TRACKS = 'grid-template-columns:1.2fr repeat(7, 100px)';
const formatCount = (value) => (value === null ? '–' : formatInt(value));

const buildDataTable = (model) => {
  const found = `Disk cache restored on ${model.restoresFound} of ${model.restores} runs on main`;
  const restores = model.restoreShare === null ? 'No build data in range' : `${found} (${model.restoreShare.toFixed(0)}%)`;
  const framework = model.framework.gradle === null || model.framework.bazel === null ? '' : ` · Release framework · Gradle ${formatMB(model.framework.gradle)} · Bazel ${formatMB(model.framework.bazel)}`;
  return tableSection(
    'Build iOS with Bazel',
    [
      h('div', {}, 'Latest build on main. Medians cover the selected dates. Minimum time follows the critical path.'),
      h('div', {}, restores, framework),
    ],
    'cols-steps',
    ['Step', 'Total time', 'Analysis', 'Minimum time', 'Minimum, median', 'Actions', 'Actions run', 'From cache'],
    model.steps.map((row) =>
      h(
        'div',
        { class: 'row cols-steps', style: STEP_TRACKS },
        h('span', { class: 'num job-name' }, row.step),
        h('span', { class: 'num r' }, formatDuration(row.wallTime)),
        h('span', { class: 'num r muted' }, formatDuration(row.analysisTime)),
        h('span', { class: 'num r' }, formatDuration(row.latestCriticalPath)),
        h('span', { class: 'num r muted' }, formatDuration(row.criticalPath)),
        h('span', { class: 'num r' }, formatCount(row.actions)),
        h('span', { class: 'num r' }, formatCount(row.ranActions)),
        h('span', { class: 'num r' }, formatCount(row.diskCacheHits)),
      ),
    ),
    { minWidth: 960, tracks: STEP_TRACKS },
  );
};

function jobDayNote(day) {
  if (day.noSuccess) return NO_SUCCESS;
  if (!day.runs && !day.carriedFrom) return 'No runs.';
  if (day.carriedFrom) return `${day.runs ? '' : 'No runs. '}Times from ${shortDate(new Date(day.carriedFrom))}.`;
  if (day.lowSample) return `Fewer than ${LOW_SAMPLE_RUNS} passes. P90 is the slowest run.`;
  return null;
}

function jobsPage(page, model, emptyText, tableNote) {
  return [heading(page.title, page.subtitle), jobDetails(model, emptyText), jobsTable(model, tableNote)];
}

function jobDetails(model, emptyText) {
  const rows = model.chart.map((d) => ({
    ...d,
    elapsed: d.unsuccessfulMedian == null ? null : d.unsuccessfulMedian / 60,
    extra: [
      ...(d.noSuccess && d.unsuccessfulMedian != null ? [[d.runs === 1 ? 'Elapsed time' : 'Median elapsed time', formatDuration(d.unsuccessfulMedian), 'worse']] : []),
      ['Runs', String(d.runs)],
      ['Successful, timed', String(d.passed)],
      ['Failed or cancelled', String(d.failed), d.failed ? 'worse' : ''],
    ],
    note: jobDayNote(d),
  }));
  return [
    h('div', { class: 'tiles' }, visibleTiles(model.tiles, preview).map(tileCard)),
    model.empty
      ? h('div', { class: 'card empty', style: 'margin-top:24px' }, emptyText)
      : h(
          'section',
          { class: 'card panel chart' },
          h('h2', {}, model.title),
          h('div', { class: 'muted' }, 'Successful runs by day'),
          lineChart({
            allowSingle: true,
            rows,
            a: { label: 'Median', field: 'median', value: (r) => (r.median === null ? null : r.median / 60), format: (r) => formatDuration(r.median) },
            b: { label: 'P90', value: (r) => (r.p90 === null ? null : r.p90 / 60), format: (r) => formatDuration(r.p90) },
            yLabel: 'Run time (min)',
            yFormat: (v) => v.toFixed(1),
            zero: true,
            label: `${model.title} daily run times`,
          }),
        ),
  ];
}

function jobsTable(model, tableNote, detail = true) {
  if (!model.rows.length) return null;
  return h(
    'section',
    { class: 'card panel flush' },
    h('div', { class: 'panel-head' }, h('h2', {}, 'Jobs'), h('div', { class: 'muted' }, tableNote)),
    h(
      'div',
      { class: 'scroll' },
      h(
        'div',
        { class: 'table', style: 'min-width:760px' },
        h('div', { class: 'row head-row cols-ci' }, ...JOB_COLUMNS.map(sortHeader), h('span', {}, 'Trend')),
        sortJobs(model.rows, state.sort.key, state.sort.descending).map((row) =>
          h(
            'button',
            {
              class: 'row cols-ci',
              'aria-pressed': String(detail && row.name === model.selected),
              onclick: () => {
                if (isJobPage) return selectJobView('jobs', row.name, true);
                state.job = row.name;
                history.replaceState(null, '', query({ job: row.name }));
                render();
              },
            },
            h('span', { class: 'num job-name' }, row.name),
            h('span', { class: 'num r' }, formatDuration(row.median)),
            h('span', { class: 'num r muted' }, formatDuration(row.p90)),
            h('span', { class: `num r ${row.successRate !== null && row.successRate < 95 ? 'worse' : ''}` }, row.successRate === null ? '–' : `${row.successRate.toFixed(1)}%`),
            h('span', { class: 'num r' }, String(row.reruns)),
            spark(row.daily.filter((d) => d.median !== null).map((d) => ({ date: d.date, value: d.median }))),
          ),
        ),
      ),
    ),
  );
}

const LOW_SAMPLE_PAIR_NOTE = `One of the two jobs has fewer than ${LOW_SAMPLE_RUNS} successful runs on this day, so its median is less sure.`;
const lowSampleRow = (row) => (row.lowSample ? { ...row, note: LOW_SAMPLE_PAIR_NOTE } : row);

const latestLine = (pair) => {
  const few = pair.chart.at(-1)?.lowSample ? ` (a day with fewer than ${LOW_SAMPLE_RUNS} runs)` : '';
  return `Latest: Gradle ${formatDuration(pair.gradleMedian)}, Bazel ${formatDuration(pair.bazelMedian)}${few}`;
};

const jobPairChart = (pair) =>
  h(
    'section',
    { class: 'card panel chart' },
    h('h2', {}, pair.title),
    h('div', { class: 'muted' }, `Daily median of ${pair.runs} on main, of the commits that both jobs passed. ${pair.note}.`),
    h('div', { class: 'muted' }, latestLine(pair)),
    lineChart({
      rows: pair.chart.map(lowSampleRow),
      allowSingle: true,
      a: { label: 'Gradle', value: (r) => (r.gradle === null ? null : r.gradle / 60), format: (r) => formatDuration(r.gradle) },
      b: { label: 'Bazel', style: 'bazel', value: (r) => (r.bazel === null ? null : r.bazel / 60), format: (r) => formatDuration(r.bazel) },
      yLabel: 'Run time (min)',
      yFormat: (v) => v.toFixed(1),
      zero: true,
      label: `${pair.title}: ${pair.gradle} and ${pair.bazel} job time over time`,
    }),
  );

function buildTimesPage(files) {
  return [
    heading(PAGES.buildTimes.title, PAGES.buildTimes.subtitle),
    jobPairsModel(files, state.range.days).map(jobPairChart),
  ];
}

const benchmarkTile = (t) => (t.href ? h('a', { class: 'tile-link', href: link(t.href) }, tileCard(t)) : tileCard(t));

function buildBenchmarksPage(files) {
  const model = buildTimesModel(files['build-times'], state.range.days, state.group, state.scenario);
  const selected = model.selected;
  return [
    heading(PAGES.buildBenchmarks.title, PAGES.buildBenchmarks.subtitle),
    h(
      'div',
      { class: 'range tabs', role: 'group', 'aria-label': 'Scenario group' },
      model.groups.map((g) =>
        h(
          'button',
          {
            class: 'seg',
            'aria-pressed': String(g.selected),
            onclick: () => {
              state.group = g.id;
              state.scenario = null;
              history.replaceState(null, '', query({ group: g.id }));
              render();
            },
          },
          g.label,
        ),
      ),
    ),
    h('div', { class: 'tiles' }, visibleTiles(model.tiles, preview).map(benchmarkTile)),
    model.empty
      ? h('div', { class: 'card empty', style: 'margin-top:24px' }, 'No build times for this group yet.')
      : [
          h(
            'section',
            { class: 'card panel chart' },
            h('h2', {}, selected.label),
            h('div', { class: 'muted' }, 'Median and P90, by run'),
            lineChart({
              rows: selected.chart,
              a: { label: 'Median', field: 'median', value: (r) => r.median, format: (r) => formatBuildTime(r.median) },
              b: { label: 'P90', value: (r) => r.p90, format: (r) => formatBuildTime(r.p90) },
              yLabel: 'Build time (s)',
              yFormat: (v) => v.toFixed(0),
              zero: true,
              label: `${selected.label} build time over time`,
            }),
          ),
          selected.referenceChart &&
            h(
              'section',
              { class: 'card panel chart' },
              h('h2', {}, `${selected.label}, difference from a fixed commit`),
              h('div', { class: 'muted' }, 'Each run also measures one fixed commit on the same runner. A slow runner slows both. One run can differ by several percent with no change, so look for a rise that stays.'),
              lineChart({
                rows: selected.referenceChart.map((r) => ({ ...r, extra: [['Median', formatBuildTime(r.median)], ['Fixed commit', formatBuildTime(r.fixed)]] })),
                a: { label: 'Difference', value: (r) => r.difference, format: (r) => formatPercent(r.difference) },
                yLabel: 'Difference (%)',
                yFormat: (v) => v.toFixed(0),
                zero: true,
                label: `${selected.label} difference from the fixed commit over time`,
              }),
            ),
          h(
            'section',
            { class: 'card panel flush' },
            h('div', { class: 'panel-head' }, h('h2', {}, 'Scenarios'), h('div', { class: 'muted' }, 'Latest run')),
            h(
              'div',
              { class: 'scroll' },
              h(
                'div',
                { class: 'table', style: 'min-width:640px' },
                h('div', { class: 'row head-row cols-builds' }, h('span', {}, 'Scenario'), h('span', { class: 'r' }, 'Median'), h('span', { class: 'r' }, 'P90'), h('span', { class: 'r' }, 'Change'), h('span', {}, 'Trend')),
                model.rows.map((row) =>
                  h(
                    'button',
                    {
                      class: 'row cols-builds',
                      'aria-pressed': String(row.id === selected.id),
                      onclick: () => {
                        state.scenario = row.id;
                        history.replaceState(null, '', query({ group: model.group, scenario: row.id }));
                        render();
                      },
                    },
                    h('span', {}, row.label),
                    h('span', { class: 'num r' }, formatBuildTime(row.median)),
                    h('span', { class: 'num r muted' }, formatBuildTime(row.p90)),
                    h('span', { class: `num r ${row.tone}`, style: 'font-weight:500' }, row.points.length > 1 ? formatPercent(row.change) : '–'),
                    spark(row.points),
                  ),
                ),
              ),
            ),
          ),
        ],
  ];
}

const medianLines = [
  { label: 'Median', field: 'median', value: (r) => r.median, format: (r) => formatMs(r.median) },
  { label: 'P90', value: (r) => r.p90, format: (r) => formatMs(r.p90) },
];

const changeCell = (row) => h('span', { class: `num r ${row.tone}`, style: 'font-weight:500' }, row.points.length > 1 ? formatPercent(row.change) : '–');

function benchmarksPage(files) {
  const model = benchmarksModel(files.benchmarks, state.range.days, state.mode);
  const chartRows = model.chart;
  return [
    heading(PAGES.benchmarks.title, PAGES.benchmarks.subtitle),
    h('div', { class: 'tiles' }, visibleTiles(model.tiles, preview).map(benchmarkTile)),
    model.empty
      ? h('div', { class: 'card empty', style: 'margin-top:24px' }, 'No benchmark results yet. The nightly run adds the first ones.')
      : [
          h(
            'div',
            { class: 'range tabs', role: 'group', 'aria-label': 'Startup mode' },
            model.tabs.map((t) =>
              h(
                'button',
                {
                  class: 'seg',
                  'aria-pressed': String(t.selected),
                  onclick: () => {
                    state.mode = t.id === 'all' ? null : t.id;
                    history.replaceState(null, '', query({ mode: state.mode }));
                    render();
                  },
                },
                t.label,
              ),
            ),
          ),
          h(
            'section',
            { class: 'card panel chart' },
            h('h2', {}, model.modeLabel ?? 'Startup'),
            h('div', { class: 'muted' }, model.modeLabel ? 'Median and P90, by run' : 'Median, by run'),
            !model.chart.length
              ? h('div', { class: 'muted', style: 'margin-top:16px' }, 'No runs in this range.')
              : model.modeLabel
                ? lineChart({
                    rows: chartRows,
                    lines: medianLines,
                    yLabel: 'Time to initial display (ms)',
                    yFormat: (v) => v.toFixed(0),
                    zero: true,
                    label: `${model.modeLabel} over time`,
                  })
                : lineChart({
                    rows: chartRows,
                    lines: [
                      { label: 'Cold start', value: (r) => r.cold, format: (r) => formatMs(r.cold) },
                      { label: 'Warm start', value: (r) => r.warm, format: (r) => formatMs(r.warm) },
                      { label: 'Hot start', value: (r) => r.hot, format: (r) => formatMs(r.hot) },
                    ],
                    yLabel: 'Time to initial display (ms)',
                    yFormat: (v) => v.toFixed(0),
                    zero: true,
                    label: 'Cold, warm and hot start over time',
                  }),
          ),
          h(
            'section',
            { class: 'card panel flush' },
            h('div', { class: 'panel-head' }, h('h2', {}, 'Startup'), h('div', { class: 'muted' }, 'Latest run')),
            h(
              'div',
              { class: 'scroll' },
              h(
                'div',
                { class: 'table' },
                h('div', { class: 'row head-row cols-builds' }, h('span', {}, 'Start'), h('span', { class: 'r' }, 'Median'), h('span', { class: 'r' }, 'P90'), h('span', { class: 'r' }, 'Change'), h('span', {}, 'Trend')),
                model.startup.map((row) =>
                  h(
                    'a',
                    { class: 'row cols-builds', href: link(row.href) },
                    h('span', {}, row.label),
                    h('span', { class: 'num r' }, formatMs(row.median)),
                    h('span', { class: 'num r muted' }, formatMs(row.p90)),
                    changeCell(row),
                    spark(row.points),
                  ),
                ),
              ),
            ),
          ),
          h(
            'section',
            { class: 'card panel flush' },
            h('div', { class: 'panel-head' }, h('h2', {}, 'Journeys'), h('div', { class: 'muted' }, 'Latest run')),
            h(
              'div',
              { class: 'scroll' },
              h(
                'div',
                { class: 'table', style: 'min-width:720px' },
                h(
                  'div',
                  { class: 'row head-row cols-journeys' },
                  h('span', {}, 'Journey'),
                  h('span', { class: 'r' }, 'Frame median'),
                  h('span', { class: 'r' }, 'Frame P90'),
                  h('span', { class: 'r' }, 'Overrun P90'),
                  h('span', { class: 'r' }, 'Change'),
                  h('span', {}, 'Trend'),
                ),
                model.journeys.map((row) =>
                  h(
                    'a',
                    { class: 'row cols-journeys', href: link(row.href) },
                    h('span', {}, row.label),
                    h('span', { class: 'num r' }, formatMs(row.median)),
                    h('span', { class: 'num r muted' }, formatMs(row.p90)),
                    h('span', { class: 'num r muted' }, formatMs(row.overrunP90)),
                    changeCell(row),
                    spark(row.points),
                  ),
                ),
              ),
            ),
          ),
        ],
  ];
}

function metricPage(files) {
  const model = metricModel(files.benchmarks, state.range.days, state.metric, state.journey);
  const select = (metric, journey) => {
    state.metric = metric;
    state.journey = journey;
    history.replaceState(null, '', query({ metric, journey }));
    render();
  };
  return [
    h('a', { class: 'back', href: link(PAGES.benchmarks.file) }, `‹ ${PAGES.benchmarks.title}`),
    heading(model.metric.label, model.metric.description),
    h(
      'div',
      { class: 'metric-layout' },
      h(
        'nav',
        { class: 'card panel metric-menu', 'aria-label': 'Metrics' },
        model.menu.map((group) => [
          h('div', { class: 'nav-heading' }, group.category),
          group.items.map((item) =>
            h('button', { class: 'row', 'aria-pressed': String(item.selected), onclick: () => select(item.id, null) }, item.label),
          ),
        ]),
      ),
      h(
        'div',
        {},
        model.journeys.length
          ? h(
              'div',
              { class: 'range tabs', role: 'group', 'aria-label': 'Journey' },
              model.journeys.map((j) => h('button', { class: 'seg', 'aria-pressed': String(j.selected), onclick: () => select(model.metric.id, j.id) }, j.label)),
            )
          : null,
        model.empty
          ? h('div', { class: 'card empty', style: 'margin-top:24px' }, model.journey ? 'No runs in this range.' : 'No data for this metric yet.')
          : [
              h(
                'section',
                { class: 'card panel chart' },
                h('h2', {}, model.journey.label),
                h('div', { class: 'muted' }, 'Median and P90, by run'),
                lineChart({
                  rows: model.chart,
                  lines: medianLines,
                  yLabel: `${model.metric.label} (ms)`,
                  yFormat: (v) => v.toFixed(0),
                  zero: true,
                  label: `${model.metric.label} of ${model.journey.label} over time`,
                }),
              ),
              h(
                'section',
                { class: 'card panel flush' },
                h('div', { class: 'panel-head' }, h('h2', {}, 'Runs'), h('div', { class: 'muted' }, 'Newest first')),
                h(
                  'div',
                  { class: 'scroll' },
                  h(
                    'div',
                    { class: 'table' },
                    h('div', { class: 'row head-row cols-runs' }, h('span', {}, 'Date'), h('span', {}, 'Commit'), h('span', { class: 'r' }, 'Median'), h('span', { class: 'r' }, 'P90'), h('span', { class: 'r' }, 'Change')),
                    model.runs.map((run) =>
                      h(
                        'div',
                        { class: 'row cols-runs' },
                        h('span', {}, formatDate(new Date(run.date))),
                        h('a', { class: 'num', href: `https://github.com/thomaskioko/tv-maniac/commit/${run.commit}` }, run.commit.slice(0, 7)),
                        h('span', { class: 'num r' }, formatMs(run.median)),
                        h('span', { class: 'num r muted' }, formatMs(run.p90)),
                        h('span', { class: `num r ${run.change === null ? 'flat' : run.change > 0.05 ? 'worse' : run.change < -0.05 ? 'better' : 'flat'}` }, run.change === null ? '–' : formatPercent(run.change)),
                      ),
                    ),
                  ),
                ),
              ),
            ],
      ),
    ),
  ];
}

const PAGE_VIEWS = { overview: overviewPage, androidSize: androidSizePage, iosSize: iosSizePage, ci: ciPage, releases: comparisonPage, nightly: comparisonPage, bazel: bazelPage, buildTimes: buildTimesPage, buildBenchmarks: buildBenchmarksPage, benchmarks: benchmarksPage, metric: metricPage };

const themeButton = h('button', { class: 'icon' });

const paintThemeButton = () => {
  themeButton.setAttribute('aria-label', isDark() ? 'Switch to light theme' : 'Switch to dark theme');
  themeButton.replaceChildren(svgIcon(isDark() ? SUN : MOON));
};

themeButton.addEventListener('click', () => {
  const next = isDark() ? 'light' : 'dark';
  root.dataset.theme = next;
  localStorage.setItem('theme', next);
  paintThemeButton();
});

matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
  if (!localStorage.getItem('theme')) paintThemeButton();
});

paintThemeButton();

function shell(content) {
  const entry = (item) =>
    h('a', { href: link(item.href), ...(item.page === pageKey ? { 'aria-current': 'page' } : {}) }, item.icon ? svgIcon(NAV_ICONS[item.icon]) : null, item.label);
  const chevron = () => {
    const icon = svgIcon(CHEVRON);
    icon.setAttribute('class', 'chevron');
    return icon;
  };
  const opened = (open) => (open ? { open: '' } : {});
  const block = (item) =>
    item.children.length
      ? h(
          'details',
          { class: `nav-drop${item.open ? ' current' : ''}`, ...opened(item.open) },
          h('summary', {}, h('span', { class: 'label' }, item.label), chevron()),
          h('div', { class: 'nav-card' }, item.children.map(entry)),
        )
      : entry(item);
  const items = navGroups(pageKey).map((group) =>
    group.section
      ? h(
          'details',
          { class: `nav-section${group.active ? ' active' : ''}`, ...opened(group.open) },
          h('summary', { class: 'nav-section-head' }, svgIcon(NAV_ICONS[group.icon]), h('span', { class: 'label' }, group.section), chevron()),
          h('div', { class: 'nav-section-body' }, group.items.map(block)),
        )
      : group.items.map(block),
  );
  return h(
    'div',
    {},
    h('div', { class: 'topbar' }, h('div', { class: 'logo', 'aria-hidden': 'true' }, 'TM'), h('div', { class: 'brand' }, 'TvManiac', h('span', { class: 'muted' }, 'Metrics')), h('div', { class: 'spacer' }), themeButton),
    h('div', { class: 'layout' }, h('nav', { class: 'nav', 'aria-label': 'Sections' }, items), h('main', {}, content)),
  );
}

let files = {};

const menuGroups = () => [...document.querySelectorAll('.nav details')];
const groupLabel = (group) => group.querySelector('summary').textContent;

function render() {
  chartObservers.forEach((observer) => observer.disconnect());
  chartObservers = [];
  const before = menuGroups();
  document.getElementById('app').replaceChildren(shell(PAGE_VIEWS[pageKey](files)));
  keepOpen(before, menuGroups(), groupLabel);
}

async function load() {
  const names = PAGES[pageKey].files;
  const loaded = await Promise.all(
    names.map(async (name) => {
      const response = await fetch(`data/${name}`);
      if (!response.ok) throw new Error(`data/${name} answered ${response.status}`);
      return [name.replace('.json', ''), await response.json()];
    }),
  );
  return Object.fromEntries(loaded);
}

async function showPage() {
  if (pageKey === 'buildTimes' && (params.has('group') || params.has('scenario'))) {
    location.replace(`${PAGES.buildBenchmarks.file}${location.search}${location.hash}`);
    return;
  }

  files = await load();
  if (isJobPage) window.addEventListener('hashchange', () => {
    state.view = location.hash.slice(1);
    state.job = new URLSearchParams(location.search).get('job');
    render();
  });
  render();
}

try {
  await showPage();
} catch (error) {
  document.getElementById('app').replaceChildren(shell(h('p', { class: 'failure' }, `The metrics did not load. ${error.message}`)));
}
