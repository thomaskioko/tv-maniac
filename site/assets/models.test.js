import test from 'node:test';
import assert from 'node:assert/strict';
import { keepOpen, menuLinks, navGroups, PAGES, visibleTiles, ciModel, sizeModel, overviewModel, pageLink, sortJobs, buildTimesModel, scheduledRunsModel, benchmarksModel, metricModel, METRICS, jobPairsModel, JOB_PAIRS, bazelJobs, nightlyJobs, pairSummaryModel, bazelBuildDataModel } from './models.js';

const attempt = (date, runId, durationSeconds, conclusion = 'success') => ({
  date,
  runId,
  attempt: 1,
  conclusion,
  startedAt: `${date}T10:00:00Z`,
  completedAt: `${date}T10:10:00Z`,
  queuedSeconds: 10,
  durationSeconds,
});

const ci = {
  generated: '2026-12-08T10:00:00Z',
  jobs: [
    { name: 'removed-job', attempts: [attempt('2026-11-30', 1, 100)] },
    { name: 'lint', attempts: [attempt('2026-10-01', 1, 100), attempt('2026-12-08', 2, 200)] },
    { name: 'spotless', attempts: [attempt('2026-12-08', 2, 60, 'failure')] },
  ],
};

const points = (values, name) =>
  values.map((value, i) => ({ date: `2026-12-0${i + 1}`, commit: `c${i}`, value }));

const size = {
  generated: '2026-12-08T10:00:00Z',
  series: {
    'size/ios-framework.json': {
      'section/__text': points([100e6, 110e6]),
      'section/__data': points([10e6, 10e6]),
      'bridge/symbols': points([1000, 1100]),
    },
    'size/ios-modules.json': {
      'module/presenter/discover': points([4e6, 5e6]),
      'module/unattributed': points([6e6, 6e6]),
    },
  },
};

const menuLabels = (page) => navGroups(page).flatMap((g) => g.items.flatMap((i) => [i.label, ...i.children.map((c) => c.label)]));
const dropDowns = (page) => navGroups(page).flatMap((g) => g.items.filter((i) => i.children.length).map((i) => [i.label, i.open]));

test('should list the menu in order given the menu', () => {
  assert.deepEqual(menuLabels('overview'), ['Overview', 'Vitals', 'Summary', 'Android metrics', 'App size', 'Android size', 'iOS size', 'CI', 'Build times', 'Benchmarks', 'Bazel jobs', 'Nightly jobs', 'Release jobs']);
});

test('should put Android size and iOS size in the App size drop-down given the menu', () => {
  const groups = navGroups('overview');
  assert.deepEqual(groups.map((g) => g.section), [null, 'App performance', 'Build and CI']);
  assert.deepEqual(groups[1].items.map((i) => [i.label, i.children.map((c) => c.label)]), [['Vitals', ['Summary', 'Android metrics']], ['App size', ['Android size', 'iOS size']]]);
  assert.deepEqual(groups[2].items.map((i) => [i.label, i.children.length]), [['CI', 0], ['Build times', 0], ['Benchmarks', 0], ['Bazel jobs', 0], ['Nightly jobs', 0], ['Release jobs', 0]]);
});

test('should distinguish Vitals from Benchmarks given the app and build summaries', () => {
  assert.equal(PAGES.benchmarks.title, 'Vitals');
  assert.equal(PAGES.benchmarks.file, 'benchmarks.html');
  assert.equal(PAGES.buildBenchmarks.title, 'Benchmarks');
});

test('should open only the Vitals drop-down given the Android metrics page or the Summary page', () => {
  assert.deepEqual(dropDowns('metric'), [['Vitals', true], ['App size', false]]);
  assert.deepEqual(dropDowns('benchmarks'), [['Vitals', true], ['App size', false]]);
  assert.deepEqual(navGroups('benchmarks').map((g) => g.active), [false, true, false]);
  assert.deepEqual(navGroups('metric').map((g) => g.active), [false, true, false]);
});

test('should open only the App size drop-down given the iOS size page', () => {
  assert.deepEqual(dropDowns('iosSize'), [['Vitals', false], ['App size', true]]);
  assert.deepEqual(navGroups('iosSize').map((g) => g.active), [false, true, false]);
});

test('should mark Build and CI active and open no drop-down given the CI page', () => {
  assert.deepEqual(dropDowns('ci'), [['Vitals', false], ['App size', false]]);
  assert.deepEqual(navGroups('ci').map((g) => g.active), [false, false, true]);
});

test('should mark Build and CI active given the build Benchmarks page', () => {
  const groups = navGroups('buildBenchmarks');
  assert.deepEqual(groups.map((group) => group.active), [false, false, true]);
  assert.deepEqual(dropDowns('buildBenchmarks'), [['Vitals', false], ['App size', false]]);
  assert.equal(groups[2].items.find((item) => item.page === 'buildBenchmarks').href, 'build-benchmarks.html');
});

test('should mark only the group with Overview active given the overview page', () => {
  assert.deepEqual(navGroups('overview').map((g) => g.active), [true, false, false]);
});

test('should open App performance and Build and CI given any page', () => {
  for (const page of Object.keys(PAGES)) {
    const sections = navGroups(page).filter((g) => g.section);
    assert.deepEqual(sections.map((g) => [g.section, g.open]), [['App performance', true], ['Build and CI', true]], page);
  }
});

test('should list only the jobs of the latest run given a ci file with a removed job', () => {
  const model = ciModel(ci, 84, null);
  assert.deepEqual(model.rows.map((row) => row.name).sort(), ['lint', 'spotless']);
});

test('should list the jobs of every workflow that ran in range given all jobs', () => {
  const model = ciModel(ci, 28, null, { allJobs: true });
  assert.deepEqual(model.rows.map((row) => row.name).sort(), ['lint', 'removed-job', 'spotless']);
  assert.equal(model.tiles[3].label, 'Runs');
  assert.deepEqual(ciModel(ci, 7, null, { allJobs: true }).rows.map((row) => row.name).sort(), ['lint', 'spotless']);
});

const bazelUiJob = 'bazel-ios-ui-test';

function jobModel(attempts, name = bazelUiJob, days = 7) {
  return ciModel({ generated: '2026-12-29T12:00:00Z', jobs: [{ name, attempts }] }, days, name, { allJobs: true });
}

test('should show 26 Dec times only on the Bazel UI test chart given cancelled runs on 27 Dec', () => {
  const attempts = [
    attempt('2026-12-26', 1, 100),
    attempt('2026-12-26', 2, 200),
    attempt('2026-12-27', 3, 5535, 'cancelled'),
    attempt('2026-12-28', 4, 300),
  ];
  const { chart, rows, tiles, title, selected } = jobModel(attempts);
  assert.equal(selected, bazelUiJob);
  assert.equal(title, 'Bazel iOS UI Tests');
  assert.equal(tiles[0].label, 'Bazel iOS UI Tests, median');
  const day = chart[1];
  assert.deepEqual([day.date, day.median, day.p90, day.carriedFrom], ['2026-12-27', 150, 200, '2026-12-26']);
  assert.deepEqual([day.runs, day.passed, day.failed], [1, 0, 1]);
  assert.equal(rows[0].daily[1].median, null);
  assert.equal(rows[0].median, 200);
  assert.equal(rows[0].successRate, 75);
  assert.equal(chart[2].rolling.median, 225);
  assert.equal(tiles[0].points.length, 2);
  assert.equal(jobModel(attempts, 'ios-ui-test').chart[1].median, null);
  assert.equal(jobModel(attempts, bazelUiJob, 3).chart[0].median, 150);
});

test('should keep real 27 Dec times and never copy a different day given missing 26 Dec results', () => {
  const attempts = [attempt('2026-12-25', 1, 100), attempt('2026-12-27', 2, 5, 'cancelled')];
  assert.equal(jobModel(attempts).chart.find((d) => d.date === '2026-12-27').median, null);
  const passed = jobModel([attempt('2026-12-26', 1, 100), attempt('2026-12-27', 2, 300)]).chart.find((d) => d.date === '2026-12-27');
  assert.equal(passed.median, 300);
  assert.equal(passed.carriedFrom, undefined);
});

test('should mark only days with no successful runs from 28 Dec given mixed, missing and failed days', () => {
  const { chart } = jobModel([
    attempt('2026-12-24', 1, 300),
    attempt('2026-12-25', 2, 10, 'failure'),
    attempt('2026-12-27', 3, 20, 'cancelled'),
    attempt('2026-12-27', 4, 400),
    attempt('2026-12-28', 5, 30, 'timed_out'),
    attempt('2026-12-29', 6, 10, 'cancelled'),
  ], 'build-ios');
  assert.deepEqual(chart.filter((d) => d.noSuccess).map((d) => d.date), ['2026-12-28', '2026-12-29']);
  assert.equal(chart[2].carriedFrom, '2026-12-24');
  assert.equal(chart[3].median, 400);
  assert.equal(chart[4].median, null);
  assert.equal(chart[5].p90, null);
  assert.ok(!jobModel([attempt('2026-12-28', 1, 5, 'failure'), attempt('2026-12-28', 2, 60)]).chart[0].noSuccess);
});

test('should use readable job titles and keep the original selection and links', () => {
  for (const [name, title] of [
    ['ios-ui-test', 'iOS UI Test'],
    ['build-ios', 'Build iOS'],
    ['ci-script-tests', 'CI Script Tests'],
    ['bazel-build-ios', 'Bazel Build iOS'],
    ['Beta Release / deploy-testflight', 'Beta Release / Deploy TestFlight'],
    ['Weekly Dev Build iOS / Build iOS App', 'Weekly Dev Build iOS / Build iOS App'],
  ]) {
    const model = jobModel([attempt('2026-12-29', 1, 30)], name);
    assert.equal(model.title, title);
    assert.equal(model.tiles[0].label, `${title}, median`);
    assert.equal(model.tiles[1].label, `${title}, P90`);
    assert.equal(model.selected, name);
    assert.equal(model.rows[0].name, name);
  }
});

test('should carry earlier times into the range and through the last day without runs', () => {
  const { chart, rows, tiles } = jobModel([
    attempt('2026-12-26', 1, 60),
    attempt('2026-12-26', 2, 120),
    attempt('2026-12-28', 3, 180),
    attempt('2026-12-29', 4, null, 'skipped'),
  ], 'ios-ui-test', 3);
  assert.deepEqual(chart.map((d) => [d.date, d.runs, d.median, d.p90, d.carriedFrom]), [
    ['2026-12-27', 0, 90, 120, '2026-12-26'],
    ['2026-12-28', 1, 180, 180, undefined],
    ['2026-12-29', 0, 180, 180, '2026-12-28'],
  ]);
  assert.ok(chart.every((d) => !d.noSuccess));
  assert.equal(chart[2].rolling.median, 135);
  assert.equal(rows[0].runs, 1);
  assert.equal(tiles[0].points.length, 1);
});

test('should keep a failed day separate from a later day with no runs', () => {
  const { chart } = jobModel([
    attempt('2026-12-27', 1, 90),
    attempt('2026-12-28', 2, 120, 'failure'),
    attempt('2026-12-28', 3, 180, 'timed_out'),
  ], 'ios-ui-test');
  assert.deepEqual(chart.map((d) => [d.runs, d.median, d.noSuccess, d.carriedFrom]), [
    [1, 90, undefined, undefined],
    [2, null, true, undefined],
    [0, 90, undefined, '2026-12-27'],
  ]);
  assert.equal(chart[1].unsuccessfulMedian, 150);
  assert.equal(chart[2].unsuccessfulMedian, undefined);
});

test('should show elapsed time separately when the last Nightly iOS UI test was cancelled', () => {
  const { chart, rows } = jobModel([
    attempt('2026-12-28', 1, 4136),
    attempt('2026-12-29', 2, 4590, 'cancelled'),
  ], 'ios-ui-test');
  const day = chart.at(-1);
  assert.equal(day.unsuccessfulMedian, 4590);
  assert.equal(day.noSuccess, true);
  assert.equal(day.carriedFrom, undefined);
  assert.equal(day.median, null);
  assert.equal(day.p90, null);
  assert.equal(day.rolling.median, 4136);
  assert.equal(rows[0].median, 4136);
});

test('should keep a linked job when the entire range has no runs', () => {
  const { selected, chart, rows } = jobModel([attempt('2026-12-26', 1, 95)], 'ios-ui-test', 2);
  assert.equal(selected, 'ios-ui-test');
  assert.deepEqual(chart.map((d) => [d.date, d.median, d.runs, d.carriedFrom]), [
    ['2026-12-28', 95, 0, '2026-12-26'],
    ['2026-12-29', 95, 0, '2026-12-26'],
  ]);
  assert.deepEqual(rows, []);
});

test('should keep linked historical jobs out of filtered job tables', () => {
  for (const [days, allJobs] of [[7, true], [84, false]]) {
    const model = ciModel(ci, days, 'removed-job', { allJobs });
    assert.equal(model.selected, 'removed-job');
    assert.equal(model.empty, false);
    assert.equal(model.chart.at(-1).carriedFrom, '2026-11-30');
    assert.deepEqual(model.rows.map((row) => row.name), ['lint', 'spotless']);
  }
});

test('should chart the job with the longest median given no selection', () => {
  assert.equal(ciModel(ci, 84, null).selected, 'lint');
  assert.equal(ciModel(ci, 84, 'spotless').title, 'Spotless');
  assert.equal(ciModel(ci, 84, 'spotless').selected, 'spotless');
});

test('should measure each job over the range given a 4 week range', () => {
  const lint = ciModel(ci, 28, null).rows.find((row) => row.name === 'lint');
  assert.equal(lint.runs, 1);
  assert.equal(lint.median, 200);
  assert.equal(ciModel(ci, 84, null).rows.find((row) => row.name === 'lint').runs, 2);
});

test('should give an empty model given a ci file with no jobs', () => {
  const model = ciModel({ generated: '2026-12-08T10:00:00Z', jobs: [] }, 84, null);
  assert.deepEqual(model.rows, []);
  assert.equal(model.selected, null);
  assert.equal(model.empty, true);
});

test('should sum the sections into the framework size given a size file', () => {
  const model = sizeModel(size, 84);
  assert.equal(model.chart.at(-1).total, 120e6);
  assert.equal(model.chart.at(-1).text, 110e6);
});

test('should rank modules by size with their share given a size file', () => {
  const rows = sizeModel(size, 84).modules;
  assert.deepEqual(rows.map((row) => row.name), ['unattributed', 'presenter/discover']);
  assert.equal(rows[1].share, 5 / 11);
});

test('should name the largest attributed module given a size file', () => {
  const tile = sizeModel(size, 84).tiles.at(-1);
  assert.equal(tile.value, 'presenter/discover');
});

test('should list a worse number on the overview given a size that grew by 5 percent or more', () => {
  const model = overviewModel({ overview: { generated: size.generated }, size, ci }, 84);
  assert.ok(model.attention.some((row) => row.label === 'Framework binary' && row.group === 'iOS size'));
});

const emptyFiles = { overview: { generated: size.generated }, size: { generated: size.generated, series: {} }, ci: { generated: size.generated, jobs: [] } };

test('should give dash tiles and no chart given a size file with no points', () => {
  const model = sizeModel(emptyFiles.size, 84);
  assert.deepEqual(model.chart, []);
  assert.deepEqual(model.tiles.map((t) => t.value), ['–', '–', '–', '–']);
});

test('should give no groups and no attention given no size points and no jobs', () => {
  const model = overviewModel(emptyFiles, 84);
  assert.deepEqual(model.groups, []);
  assert.deepEqual(model.attention, []);
});

test('should give the success rate and run count of every attempt in the range given a ci file with a removed job', () => {
  const tiles = ciModel(ci, 28, null).tiles;
  const rate = tiles.find((t) => t.label === 'Success rate, all jobs');
  const runs = tiles.find((t) => t.label === 'Runs on main');
  assert.equal(rate.value, '66.7%');
  assert.equal(rate.changeText, '3 job runs');
  assert.equal(runs.value, '2');
});

test('should label the overview tiles in order given a size file and a ci file', () => {
  const groups = overviewModel({ overview: { generated: size.generated }, size, ci }, 84).groups;
  assert.deepEqual(groups.map((g) => g.name), ['iOS size', 'CI']);
  assert.deepEqual(groups[0].tiles.map((t) => t.label), ['Framework binary', '__text section', 'Objective-C bridge symbols']);
  assert.deepEqual(groups[1].tiles.map((t) => t.label), ['lint']);
});

test('should link each overview CI tile to its job given a ci file', () => {
  const tiles = overviewModel({ overview: { generated: size.generated }, size, ci }, 84).groups[1].tiles;
  assert.deepEqual(tiles.map((t) => t.href), ['ci.html?job=lint']);
});

test('should hide the overview CI tile of a job given a job whose only run failed', () => {
  const tiles = overviewModel({ overview: { generated: size.generated }, size, ci }, 84, false).groups[1].tiles;
  assert.equal(tiles.some((t) => t.label === 'spotless'), false);
});

test('should show the latest daily median and its change given daily medians of 10, 10 and 50 seconds', () => {
  const rising = {
    generated: '2026-12-03T10:00:00Z',
    jobs: [{ name: 'lint', attempts: [attempt('2026-12-01', 1, 10), attempt('2026-12-02', 2, 10), attempt('2026-12-03', 3, 50)] }],
  };
  const tile = overviewModel({ overview: { generated: rising.generated }, size: emptyFiles.size, ci: rising }, 84).groups[0].tiles[0];
  assert.equal(tile.value, '50 s');
  assert.equal(tile.changeText, '+400.0%');
});

test('should hide a tile with no data given no preview flag and show it given the preview flag', () => {
  const partial = { generated: size.generated, series: { 'size/ios-framework.json': { 'section/__text': points([100e6, 110e6]) } } };
  const tiles = sizeModel(partial, 84).tiles;
  assert.deepEqual(visibleTiles(tiles, false).map((t) => t.label), ['Framework binary', '__text section']);
  assert.equal(visibleTiles(tiles, true).length, 4);
  const overview = (preview) => overviewModel({ overview: { generated: size.generated }, size: partial, ci: emptyFiles.ci }, 84, preview).groups.find((g) => g.name === 'iOS size').tiles;
  assert.deepEqual(overview(false).map((t) => t.label), ['Framework binary', '__text section']);
  assert.equal(overview(true).length, 3);
});

const android = {
  generated: size.generated,
  series: {
    'size/android.json': { download: points([5.8e6, 6e6]), apk: points([6.8e6, 7e6]), aab: points([9e6, 9.9e6]) },
    'performance/r8.json': { 'classes.dex': points([4.7e6, 4e6]), 'classes/optimization': points([95.4, 98.5]) },
  },
};

test('should give the Android sizes and the R8 score given an Android size file and an R8 file', () => {
  const tiles = sizeModel(android, 84).android.tiles;
  assert.deepEqual(tiles.map((t) => [t.label, t.value, t.tone]), [
    ['Download size', '6.00 MB', 'worse'],
    ['APK size', '7.00 MB', 'worse'],
    ['AAB size', '9.90 MB', 'worse'],
    ['First DEX file', '4.00 MB', 'better'],
    ['R8 class optimization', '98.5%', 'better'],
  ]);
});

test('should chart the download size with the APK size of the same run given an Android size file', () => {
  assert.deepEqual(sizeModel(android, 84).android.chart.at(-1), { date: '2026-12-02', commit: 'c1', download: 6e6, apk: 7e6 });
});

test('should link the Android download tile on the overview given an Android size file', () => {
  const tiles = overviewModel({ overview: { generated: size.generated }, size: android, ci: emptyFiles.ci }, 84).groups[0].tiles;
  assert.deepEqual(tiles.map((t) => [t.label, t.href]), [['Download size', 'android-size.html']]);
});

test('should link every page once from the menu given the menu', () => {
  assert.deepEqual([...menuLinks()].sort(), Object.values(PAGES).map((page) => page.file).sort());
});

test('should count a queued run in the run count but not in the success rate given runs 100 and 101 in the range', () => {
  const queued = { ...attempt('2026-12-08', 101, 0), conclusion: null };
  const mixed = {
    generated: '2026-12-08T10:00:00Z',
    jobs: [{ name: 'lint', attempts: [attempt('2026-12-08', 100, 200), queued] }],
  };
  const tiles = ciModel(mixed, 28, null).tiles;
  assert.equal(tiles.find((t) => t.label === 'Runs on main').value, '2');
  assert.equal(tiles.find((t) => t.label === 'Success rate, all jobs').changeText, '1 job runs');
  assert.equal(tiles.find((t) => t.label === 'Success rate, all jobs').value, '100.0%');
});

test('should hide every CI tile given no attempt in the range', () => {
  const tiles = ciModel(ci, 28, null).tiles;
  const outside = ciModel({ generated: ci.generated, jobs: [{ name: 'lint', attempts: [attempt('2026-10-01', 1, 100)] }] }, 28, null).tiles;
  assert.equal(tiles.length, 4);
  assert.deepEqual(visibleTiles(outside, false), []);
  assert.equal(visibleTiles(outside, true).length, 4);
});

test('should keep the job and the range in a link given a CI link with a job', () => {
  assert.equal(pageLink('ci.html?job=lint', { preview: false, range: '12w' }), 'ci.html?range=12w&job=lint');
});

test('should keep the hash in a link given a size link with an anchor', () => {
  assert.equal(pageLink('size.html#android', { preview: false, range: '4w' }), 'size.html?range=4w#android');
});

test('should carry the preview flag in a link given the preview flag', () => {
  assert.equal(pageLink('index.html', { preview: true, range: '1y' }), 'index.html?preview=1&range=1y');
});

const jobRows = [
  { name: 'lint', median: 200, successRate: 100 },
  { name: 'build', median: null, successRate: 50 },
  { name: 'spotless', median: 60, successRate: null },
];

test('should order jobs from the longest median given a descending median sort', () => {
  assert.deepEqual(sortJobs(jobRows, 'median', true).map((r) => r.name), ['lint', 'spotless', 'build']);
});

test('should order jobs from the shortest median and keep a job with no median last given an ascending sort', () => {
  assert.deepEqual(sortJobs(jobRows, 'median', false).map((r) => r.name), ['spotless', 'lint', 'build']);
});

test('should order jobs by name given a name sort', () => {
  assert.deepEqual(sortJobs(jobRows, 'name', false).map((r) => r.name), ['build', 'lint', 'spotless']);
  assert.deepEqual(sortJobs(jobRows, 'name', true).map((r) => r.name), ['spotless', 'lint', 'build']);
});

test('should keep a job with no success rate last given a success rate sort', () => {
  assert.deepEqual(sortJobs(jobRows, 'successRate', true).map((r) => r.name), ['lint', 'build', 'spotless']);
  assert.deepEqual(sortJobs(jobRows, 'successRate', false).map((r) => r.name), ['build', 'lint', 'spotless']);
});

const scheduledRuns = {
  generated: '2026-12-10T06:00:00Z',
  workflows: [
    { name: 'Nightly Integration Tests', cron: '30 1 * * *', conclusion: 'success', date: '2026-12-10T01:30:00Z', url: 'https://example.com/1' },
    { name: 'iOS Binary Size', cron: '30 4 * * *', conclusion: 'success', date: '2026-12-06T04:30:00Z', url: 'https://example.com/2' },
    { name: 'Weekly Baseline Profile Generation', cron: '30 0 * * 0', conclusion: 'failure', date: '2026-12-06T00:30:00Z', url: 'https://example.com/3' },
    { name: 'Weekly Dev Build Android', cron: '0 1 * * 1', conclusion: 'success', date: '2026-12-07T01:00:00Z', url: 'https://example.com/4' },
    { name: 'Build Times', cron: '0 2 * * *', conclusion: null, date: '2026-12-10T02:00:00Z', url: 'https://example.com/5' },
    { name: 'New Schedule', cron: '0 3 * * *', conclusion: null, date: null, url: null },
  ],
};

test('should list failed then overdue then running then passed runs given scheduled workflows', () => {
  const rows = scheduledRunsModel(scheduledRuns);
  assert.deepEqual(rows.map((r) => [r.name, r.label, r.tone]), [
    ['Weekly Baseline Profile Generation', 'Failed', 'worse'],
    ['iOS Binary Size', 'Overdue', 'worse'],
    ['New Schedule', 'Overdue', 'worse'],
    ['Build Times', 'Running', ''],
    ['Nightly Integration Tests', 'Passed', 'better'],
    ['Weekly Dev Build Android', 'Passed', 'better'],
  ]);
});

test('should keep a weekly run current for two weeks given a run 8 days old', () => {
  const rows = scheduledRunsModel({ generated: '2026-12-15T06:00:00Z', workflows: [scheduledRuns.workflows[3]] });
  assert.equal(rows[0].status, 'passed');
});

test('should show no scheduled runs given no scheduled runs file', () => {
  assert.deepEqual(scheduledRunsModel(undefined, '2026-12-10T06:00:00Z'), []);
});

const run = (date, value) => ({ date, commit: `c${date}`, value });
const buildTimes = {
  generated: '2026-12-08T10:00:00Z',
  series: {
    'build-times/gradle-profiler.json': {
      'clean_build/median': [run('2026-11-29T02:00:00Z', 300), run('2026-12-06T02:00:00Z', 330)],
      'clean_build/p90': [run('2026-11-29T02:00:00Z', 320), run('2026-12-06T02:00:00Z', 360)],
      'configuration_cache_reused/median': [run('2026-12-06T02:00:00Z', 0.6)],
      'configuration_cache_reused/p90': [run('2026-12-06T02:00:00Z', 0.7)],
    },
  },
};

test('should list the configuration scenarios with data given the configuration group', () => {
  const model = buildTimesModel(buildTimes, 28, null, null);
  assert.equal(model.group, 'configuration');
  assert.deepEqual(model.rows.map((r) => [r.id, r.median, r.p90]), [['configuration_cache_reused', 0.6, 0.7]]);
  assert.equal(model.selected.id, 'configuration_cache_reused');
  assert.equal(model.empty, false);
});

test('should list a tab for each group with the chosen one selected', () => {
  assert.deepEqual(buildTimesModel(buildTimes, 28, 'android', null).groups, [
    { id: 'configuration', label: 'Configuration time', selected: false },
    { id: 'android', label: 'Android app', selected: true },
    { id: 'ios', label: 'iOS framework', selected: false },
  ]);
});

test('should show the Gradle and Bazel builds side by side given the iOS group with runs of both', () => {
  const at = '2026-12-07T02:00:00Z';
  const series = {
    'ios_configuration_time/median': [run(at, 24)],
    'ios_configuration_time_reference/median': [run(at, 20)],
    'ios_clean_build/median': [run(at, 240)],
    'ios_clean_build/p90': [run(at, 250)],
    'ios_clean_build_bazel/median': [run(at, 180)],
    'ios_clean_build_bazel/p90': [run(at, 190)],
    'ios_data_api_abi/median': [run(at, 120)],
    'ios_data_api_abi_bazel/median': [run(at, 90)],
    'ios_data_api_non_abi/median': [run(at, 60)],
    'ios_data_api_non_abi_bazel/median': [run(at, 30)],
  };
  const model = buildTimesModel({ ...buildTimes, series: { 'build-times/gradle-profiler.json': series } }, 28, 'ios', null);
  assert.deepEqual(model.rows.map((r) => [r.id, r.median, r.p90]), [
    ['ios_configuration_time', 24, null],
    ['ios_clean_build', 240, 250],
    ['ios_clean_build_bazel', 180, 190],
    ['ios_data_api_abi', 120, null],
    ['ios_data_api_abi_bazel', 90, null],
    ['ios_data_api_non_abi', 60, null],
    ['ios_data_api_non_abi_bazel', 30, null],
  ]);
  assert.equal(Math.round(model.rows[0].referenceChart[0].difference), 20);
  assert.deepEqual(model.tiles.map((t) => t.label), [
    'Clean build',
    'Clean build, Bazel',
    'Data API, ABI change',
    'Data API, ABI change, Bazel',
    'Data API, non-ABI change',
    'Data API, non-ABI change, Bazel',
  ]);
});

test('should open the first group given a group that does not exist', () => {
  assert.equal(buildTimesModel(buildTimes, 28, 'sync', null).group, 'configuration');
});

test('should chart the median and P90 of the clean build given the android group', () => {
  const model = buildTimesModel(buildTimes, 28, 'android', null);
  assert.deepEqual(model.rows.map((r) => [r.id, r.median, r.p90]), [['clean_build', 330, 360]]);
  assert.deepEqual(model.selected.chart.map((p) => [p.median, p.p90]), [[300, 320], [330, 360]]);
});

test('should give a tile for each nightly scenario of the group and mark the ones with no data empty', () => {
  const configuration = buildTimesModel(buildTimes, 28, 'configuration', null).tiles;
  assert.deepEqual(configuration.map((t) => [t.label, t.value, t.empty]), [
    ['Configuration', '–', true],
    ['Configuration, cache reused', '0.6 s', false],
  ]);
  const android = buildTimesModel(buildTimes, 28, 'android', null).tiles;
  assert.deepEqual(android.map((t) => [t.label, t.value, t.changeText]), [['Clean build', '5.5 min', '+10.0%']]);
  assert.equal(android[0].href, 'build-benchmarks.html?group=android&scenario=clean_build');
  assert.equal(pageLink(android[0].href, { preview: true, range: '4w' }), 'build-benchmarks.html?preview=1&range=4w&group=android&scenario=clean_build');
});

test('should list a scenario run by hand in its group table but give it no tile', () => {
  const series = { ...buildTimes.series['build-times/gradle-profiler.json'], 'ui_abi/median': [run('2026-12-07T09:00:00Z', 41)], 'ui_abi/p90': [run('2026-12-07T09:00:00Z', 44)] };
  const model = buildTimesModel({ ...buildTimes, series: { 'build-times/gradle-profiler.json': series } }, 28, 'android', null);
  assert.deepEqual(model.rows.map((r) => r.id), ['clean_build', 'ui_abi']);
  assert.ok(!model.tiles.some((t) => t.label === 'UI, ABI change'));
});

test('should select the Android app given a saved clean build link without a group', () => {
  const model = buildTimesModel(buildTimes, 28, null, 'clean_build');
  assert.equal(model.group, 'android');
  assert.equal(model.selected.id, 'clean_build');
});

test('should chart the chosen scenario given a scenario of the group in the link', () => {
  assert.equal(buildTimesModel(buildTimes, 28, 'configuration', 'configuration_cache_reused').selected.id, 'configuration_cache_reused');
  assert.equal(buildTimesModel(buildTimes, 28, 'android', 'configuration_cache_reused').selected.id, 'clean_build');
  assert.equal(buildTimesModel(buildTimes, 28, 'android', 'removed_scenario').selected.id, 'clean_build');
});

test('should chart the difference from the fixed commit given two runners of different speed', () => {
  const series = {
    'configuration_time/median': [run('2026-12-05T02:00:00Z', 15), run('2026-12-06T02:00:00Z', 12), run('2026-12-07T02:00:00Z', 22)],
    'configuration_time_reference/median': [run('2026-12-06T02:00:00Z', 12), run('2026-12-07T02:00:00Z', 20)],
  };
  const model = buildTimesModel({ ...buildTimes, series: { 'build-times/gradle-profiler.json': series } }, 28, 'configuration', null);
  assert.deepEqual(model.selected.referenceChart.map((p) => [p.median, p.fixed, Math.round(p.difference)]), [[12, 12, 0], [22, 20, 10]]);
  assert.deepEqual(model.rows.map((r) => r.id), ['configuration_time']);
});

test('should give no difference chart given a scenario with no fixed commit', () => {
  assert.equal(buildTimesModel(buildTimes, 28, 'android', null).selected.referenceChart, null);
});

test('should be empty given a build times file with no runs', () => {
  const model = buildTimesModel({ generated: '2026-12-08T10:00:00Z', series: { 'build-times/gradle-profiler.json': {} } }, 28, 'android', null);
  assert.equal(model.empty, true);
  assert.equal(model.selected, null);
  assert.ok(model.tiles.every((t) => t.empty));
});

const COLD = 'StartupBenchmarks.shouldMeasureColdStartupGivenPartialCompilation/timeToInitialDisplayMs';
const WARM = 'StartupBenchmarks.shouldMeasureWarmStartupGivenPartialCompilation/timeToInitialDisplayMs';
const HOT = 'StartupBenchmarks.shouldMeasureHotStartupGivenPartialCompilation/timeToInitialDisplayMs';
const SEARCH = 'SearchBenchmark.shouldMeasureSearchJourneyFramesGivenPartialCompilation';
const PROFILE = 'ProfileBenchmark.shouldMeasureProfileJourneyFramesGivenPartialCompilation';

const benchmarks = {
  generated: '2026-12-08T10:00:00Z',
  series: {
    'performance/benchmarks.json': {
      [`${COLD}/median`]: points([500, 550]),
      [`${COLD}/p90`]: points([600, 650]),
      [`${WARM}/median`]: points([220, 200]),
      [`${WARM}/p90`]: points([300, 280]),
      [`${HOT}/median`]: points([70, 70]),
      [`${HOT}/p90`]: points([90, 90]),
      [`${SEARCH}/frameDurationCpuMs/median`]: points([35, 30]),
      [`${SEARCH}/frameDurationCpuMs/p90`]: points([66, 60]),
      [`${SEARCH}/frameOverrunMs/median`]: points([28, 20]),
      [`${SEARCH}/frameOverrunMs/p90`]: points([78, 70]),
      [`${PROFILE}/frameDurationCpuMs/median`]: points([39]),
      [`${PROFILE}/frameDurationCpuMs/p90`]: points([80]),
      [`${PROFILE}/frameOverrunMs/median`]: points([36]),
      [`${PROFILE}/frameOverrunMs/p90`]: points([99]),
    },
    'performance/baseline-profile.json': { rules: points([42518, 56203]) },
  },
};

test('should chart cold, warm and hot start by run given two runs', () => {
  assert.deepEqual(
    benchmarksModel(benchmarks, 364).chart.map((r) => [r.cold, r.warm, r.hot]),
    [[500, 220, 70], [550, 200, 70]],
  );
});

test('should chart All by default given no startup mode', () => {
  const model = benchmarksModel(benchmarks, 364);
  assert.equal(model.mode, 'all');
  assert.deepEqual(model.tabs.map((t) => [t.label, t.selected]), [['All', true], ['Cold', false], ['Warm', false], ['Hot', false]]);
});

test('should chart the median and P90 of one mode and keep its rows given the cold mode', () => {
  const model = benchmarksModel(benchmarks, 364, 'cold');
  assert.deepEqual(model.chart.map((r) => [r.median, r.p90, r.rolling.median]), [[500, 600, 500], [550, 650, 525]]);
  assert.deepEqual(model.startup.map((r) => r.label), ['Cold start']);
  assert.equal(model.tiles.length, 4);
});

test('should fall back to All given an unknown startup mode', () => {
  assert.equal(benchmarksModel(benchmarks, 364, 'lukewarm').mode, 'all');
});

test('should give the startup tiles and the rule count with their change given two runs', () => {
  const tiles = benchmarksModel(benchmarks, 364).tiles;
  assert.deepEqual(tiles.map((t) => [t.label, t.value, t.changeText, t.tone]), [
    ['Cold start', '550 ms', '+10.0%', 'worse'],
    ['Warm start', '200 ms', '−9.1%', 'better'],
    ['Hot start', '70 ms', '0.0%', 'flat'],
    ['Baseline profile rules', '56,203', '+32.2%', 'better'],
  ]);
});

test('should list the journeys with data and link each to its metric details given two journeys', () => {
  const journeys = benchmarksModel(benchmarks, 364).journeys;
  assert.deepEqual(
    journeys.map((j) => [j.label, j.median, j.p90, j.overrunP90, j.href]),
    [
      ['Search', 30, 60, 70, 'metric.html?metric=frame-duration&journey=search'],
      ['Profile', 39, 80, 99, 'metric.html?metric=frame-duration&journey=profile'],
    ],
  );
});

test('should give an empty model given a benchmarks file with no results', () => {
  const model = benchmarksModel({ generated: '2026-12-08T10:00:00Z', series: { 'performance/benchmarks.json': {} } }, 28);
  assert.equal(model.empty, true);
  assert.deepEqual([model.chart, model.startup, model.journeys], [[], [], []]);
});

test('should list the runs newest first with their change given a journey and a metric', () => {
  const model = metricModel(benchmarks, 364, 'frame-duration', 'search');
  assert.deepEqual([model.metric.label, model.journey.label], ['Frame duration, CPU', 'Search']);
  assert.deepEqual(model.runs.map((r) => [r.median, r.p90, r.change && Math.round(r.change)]), [[30, 60, -14], [35, 66, null]]);
});

test('should open cold start given no metric and no journey in the link', () => {
  const model = metricModel(benchmarks, 364, null, null);
  assert.deepEqual([model.metric.id, model.journey.id, model.journeys.map((j) => j.id)], ['startup', 'cold', ['cold', 'warm', 'hot', 'cold-no-profile']]);
});

test('should give every benchmark metric a category and a description given the metric list', () => {
  assert.deepEqual(METRICS.filter((m) => !m.category || !m.description), []);
});

test('should average the framework size of the last 28 days given two days of sizes', () => {
  assert.deepEqual(sizeModel(size, 28).chart.map((r) => r.rolling.total), [110e6, 115e6]);
});

test('should average the CI medians before the range and leave out days with no runs given a 7 day range', () => {
  const twoRuns = {
    generated: '2026-12-08T10:00:00Z',
    jobs: [{ name: 'lint', attempts: [attempt('2026-11-20', 1, 100), attempt('2026-12-08', 2, 200)] }],
  };
  const lint = ciModel(twoRuns, 7, null).rows[0];
  assert.deepEqual(lint.daily.map((d) => [d.date, d.rolling.median]), [['2026-12-08', 150]]);
});

test('should average the build times before the range given a 3 day range', () => {
  const chart = buildTimesModel(buildTimes, 3, 'android', null).selected.chart;
  assert.deepEqual(chart.map((r) => [r.median, r.rolling.median]), [[330, 315]]);
});

test('should give the All chart no rolling average given two runs', () => {
  assert.ok(benchmarksModel(benchmarks, 364).chart.every((r) => r.rolling === undefined));
});

test('should keep each group open or closed as before given a redraw of the menu', () => {
  const before = [
    { label: 'App performance', open: true },
    { label: 'App size', open: true },
    { label: 'Build and CI', open: false },
  ];
  const after = [
    { label: 'App performance', open: false },
    { label: 'Vitals', open: false },
    { label: 'App size', open: false },
    { label: 'Build and CI', open: true },
  ];
  keepOpen(before, after, (group) => group.label);
  assert.deepEqual(
    after.map((group) => [group.label, group.open]),
    [['App performance', true], ['Vitals', false], ['App size', true], ['Build and CI', false]],
  );
});

const pushRun = (date, runId, durationSeconds, extra = {}) => ({
  ...attempt(date, runId, durationSeconds),
  headSha: `sha${runId}`,
  headBranch: 'main',
  event: 'push',
  ...extra,
});

const ciJobs = (gradle, bazel) => ({
  generated: '2026-12-10T10:00:00Z',
  jobs: [
    { name: 'build-ios', attempts: gradle },
    { name: 'bazel-build-ios', attempts: bazel },
  ],
});

test('should count a run only given a passed run of the other job on the same commit', () => {
  const ci = ciJobs(
    [
      pushRun('2026-12-09', 1, 600),
      pushRun('2026-12-10', 2, 900),
      pushRun('2026-12-10', 3, 2000),
      pushRun('2026-12-10', 4, 3000, { conclusion: 'failure' }),
    ],
    [pushRun('2026-12-09', 1, 100), pushRun('2026-12-10', 3, 50, { conclusion: 'failure' }), pushRun('2026-12-10', 4, 40)],
  );
  const [build] = pairSummaryModel({ ci }, 30);
  assert.deepEqual([build.pairs, build.gradle.median, build.bazel.median, build.saved], [1, 600, 100, 500]);
  const [chart] = jobPairsModel({ ci }, 30);
  assert.deepEqual(chart.chart, [{ date: '2026-12-09', gradle: 600, bazel: 100, lowSample: true }]);
});

test('should pair no runs given runs with no commit', () => {
  const noCommit = (durationSeconds) => [pushRun('2026-12-09', 1, durationSeconds, { headSha: undefined })];
  const [build] = pairSummaryModel({ ci: ciJobs(noCommit(600), noCommit(100)) }, 30);
  assert.deepEqual([build.pairs, build.gradle.median, build.bazel.median], [0, null, null]);
});

const pairCi = {
  generated: '2026-12-10T10:00:00Z',
  jobs: [
    {
      name: 'build-ios',
      attempts: [
        pushRun('2026-12-08', 1, 600),
        pushRun('2026-12-08', 2, 800),
        pushRun('2026-12-09', 3, 500, { headBranch: 'feature', event: 'pull_request' }),
        pushRun('2026-12-10', 4, 700),
      ],
    },
    {
      name: 'Bazel / bazel-build-ios',
      attempts: [
        pushRun('2026-12-08', 1, 120),
        pushRun('2026-12-08', 2, 100),
        pushRun('2026-12-09', 3, 10, { headBranch: 'feature', event: 'pull_request' }),
        pushRun('2026-12-10', 4, 100),
        pushRun('2026-12-10', 4, 50, { event: 'schedule' }),
      ],
    },
    { name: 'ios-snapshot-test', attempts: [pushRun('2026-12-09', 3, 900), pushRun('2026-12-10', 4, 1000)] },
  ],
};

test('should mark a day of a pair chart given fewer than 10 passed runs of either job', () => {
  const commits = (date, from, count) => Array.from({ length: count }, (_, i) => pushRun(date, from + i, 100));
  const oneCommitTenTimes = Array.from({ length: 10 }, () => pushRun('2026-12-10', 300, 100));
  const gradle = [...commits('2026-12-08', 100, 10), ...commits('2026-12-09', 200, 9), ...oneCommitTenTimes];
  const bazel = [...commits('2026-12-08', 100, 10), ...commits('2026-12-09', 200, 9), ...commits('2026-12-10', 300, 1)];
  const [build] = jobPairsModel({ ci: ciJobs(gradle, bazel) }, 30);
  assert.deepEqual(build.chart.map((r) => [r.date, r.lowSample]), [
    ['2026-12-08', false],
    ['2026-12-09', true],
    ['2026-12-10', true],
  ]);
});

test('should chart a commit on the day of its Gradle run given the two jobs passed on different days', () => {
  const tenCommits = (date, durationSeconds) => Array.from({ length: 10 }, (_, i) => pushRun(date, i, durationSeconds));
  const [build] = jobPairsModel({ ci: ciJobs(tenCommits('2026-12-09', 600), tenCommits('2026-12-10', 100)) }, 30);
  assert.deepEqual(build.chart, [
    { date: '2026-12-09', gradle: 600, bazel: 100, lowSample: false },
  ]);
  assert.deepEqual([build.gradleMedian, build.bazelMedian], [600, 100]);
});

test('should give one chart for each job pair given CI and Bazel runs', () => {
  const pairs = jobPairsModel({ ci: pairCi }, 30);
  assert.deepEqual(pairs.map((p) => [p.title, p.gradle, p.bazel, p.runs]), [
    ['Build iOS', 'build-ios', 'bazel-build-ios', 'push, scheduled and manual runs'],
    ['iOS snapshot tests', 'ios-snapshot-test', 'bazel-ios-snapshot-test', 'push, scheduled and manual runs'],
    ['iOS release framework', 'ios-framework-size', 'bazel-ios-framework-size', 'scheduled and manual runs'],
    ['iOS UI tests', 'ios-ui-test', 'bazel-ios-ui-test', 'scheduled and manual runs'],
  ]);
});

test('should take the daily median of the runs on main given pull request and scheduled runs', () => {
  const [build] = jobPairsModel({ ci: pairCi }, 30);
  assert.deepEqual(build.chart, [
    { date: '2026-12-08', gradle: 700, bazel: 110, lowSample: true },
    { date: '2026-12-10', gradle: 700, bazel: 100, lowSample: true },
  ]);
  assert.equal(build.gradleMedian, 700);
  assert.equal(build.bazelMedian, 100);
});

test('should keep full job times and compare adjusted times given a different bundle wait per snapshot run', () => {
  const runs = [
    pushRun('2026-12-10', 1, 1074, { bundleWaitSeconds: 561 }),
    pushRun('2026-12-10', 2, 600, { bundleWaitSeconds: 0 }),
    pushRun('2026-12-10', 3, 877, { bundleWaitSeconds: 478 }),
  ];
  const ci = {
    generated: '2026-12-10T18:00:00Z',
    jobs: [
      { name: 'bazel-ios-snapshot-test', attempts: runs },
      { name: 'ios-snapshot-test', attempts: runs.map((r) => pushRun(r.date, r.runId, 613)) },
    ],
  };
  const [, chart] = jobPairsModel({ ci }, 7);
  const [, summary] = pairSummaryModel({ ci }, 7);
  assert.deepEqual(chart.chart, [{ date: '2026-12-10', gradle: 613, bazel: 513, lowSample: true }]);
  assert.deepEqual([summary.bazel.median, summary.bazel.p90, summary.saved], [513, 600, 100]);
  assert.equal(ciModel(bazelJobs(ci), 7, null).rows[0].median, 877);
});

test('should exclude only the unmeasured snapshot pair given a missing wait', () => {
  const ci = {
    generated: pairCi.generated,
    jobs: [
      ...pairCi.jobs,
      { name: 'bazel-ios-snapshot-test', attempts: [
        pushRun('2026-12-09', 3, 900, { bundleWaitSeconds: null }),
        pushRun('2026-12-10', 4, 420, { bundleWaitSeconds: 0 }),
      ] },
    ],
  };
  const [, summary] = pairSummaryModel({ ci }, 7);
  assert.deepEqual([summary.pairs, summary.gradle.median, summary.bazel.median], [1, 1000, 420]);
  assert.equal(jobPairsModel({ ci }, 7)[1].chart.length, 1);
});

test('should leave both lines of a pair empty given no Bazel snapshot job yet', () => {
  const [, snapshots] = jobPairsModel({ ci: pairCi }, 30);
  assert.equal(snapshots.gradleMedian, null);
  assert.equal(snapshots.bazelMedian, null);
  assert.deepEqual(snapshots.chart, []);
});

test('should give empty charts given no CI or Bazel data', () => {
  const pairs = jobPairsModel({}, 30);
  assert.deepEqual(pairs.map((p) => p.chart), [[], [], [], []]);
});

test('should take no runs from the old bazel.yml given a bazel.json file', () => {
  const jobs = [{ name: 'Bazel / bazel-ios-snapshot-test', attempts: [pushRun('2026-12-10', 4, 90)] }];
  const bazel = { generated: '2026-12-11T10:00:00Z', jobs };
  const [, snapshots] = jobPairsModel({ ci: pairCi, bazel }, 30);
  assert.deepEqual(snapshots.chart, []);
  assert.equal(pairSummaryModel({ ci: pairCi, bazel }, 30)[1].pairs, 0);
});

test('should list only the Bazel jobs of every workflow given CI, Bazel and nightly jobs', () => {
  const ci = { generated: '2026-12-11T10:00:00Z', jobs: [{ name: 'build-ios', attempts: [pushRun('2026-12-11', 20, 600)] }, { name: 'bazel-rules-test', attempts: [pushRun('2026-12-11', 20, 300)] }] };
  const bazel = {
    generated: '2026-12-10T10:00:00Z',
    jobs: [
      { name: 'Bazel / bazel-build-ios', attempts: [pushRun('2026-12-10', 11, 100)] },
      { name: 'Bazel / Post Report', attempts: [pushRun('2026-12-10', 11, 5)] },
    ],
  };
  const nightly = {
    generated: '2026-12-12T10:00:00Z',
    jobs: [
      { name: 'Nightly / bazel-build-ios-release', attempts: [pushRun('2026-12-10', 30, 400, { event: 'schedule' })] },
      { name: 'Nightly / ios-ui-test', attempts: [pushRun('2026-12-10', 30, 1500, { event: 'schedule' })] },
    ],
  };
  const merged = bazelJobs(ci, bazel, nightly);
  assert.equal(merged.generated, '2026-12-12T10:00:00Z');
  assert.deepEqual(merged.jobs.map((j) => [j.name, j.attempts.map((a) => a.runId)]), [
    ['bazel-rules-test', [20]],
    ['bazel-build-ios', [11]],
    ['bazel-build-ios-release', [30]],
  ]);
});

test('should keep the history of a renamed job under its new name given the old Bazel and nightly job names', () => {
  const ci = { generated: '2026-12-11T10:00:00Z', jobs: [{ name: 'bazel-build-ios', attempts: [pushRun('2026-12-11', 20, 300)] }] };
  const bazel = {
    generated: '2026-12-10T10:00:00Z',
    jobs: [
      { name: 'Bazel / bazel-frameworks', attempts: [pushRun('2026-12-09', 10, 280)] },
      { name: 'Bazel / bazel-rules', attempts: [pushRun('2026-12-09', 10, 90)] },
      { name: 'Bazel / bazel-modules', attempts: [pushRun('2026-12-09', 10, 40)] },
      { name: 'Bazel / bazel-build-files', attempts: [pushRun('2026-12-09', 10, 30)] },
    ],
  };
  assert.deepEqual(bazelJobs(ci, bazel).jobs.map((j) => [j.name, j.attempts.map((a) => a.runId).sort()]).sort(), [
    ['bazel-build-files-check', [10]],
    ['bazel-build-ios', [20]],
    ['bazel-frameworks', [10]],
    ['bazel-rules-test', [10]],
    ['bazel-tools-test', [10]],
  ]);
  const gradle = { name: 'build-ios', attempts: [pushRun('2026-12-09', 10, 900), pushRun('2026-12-11', 20, 800)] };
  const bothJobs = { ...ci, jobs: [...ci.jobs, ...bazel.jobs, gradle] };
  const [pair] = jobPairsModel({ ci: bothJobs }, 30);
  assert.deepEqual(pair.chart, [{ date: '2026-12-11', gradle: 800, bazel: 300, lowSample: true }]);
  const nightly = {
    generated: '2026-12-12T10:00:00Z',
    jobs: [
      { name: 'Nightly Integration Tests / Pixel 6 API 34 Integration Tests', attempts: [pushRun('2026-12-09', 40, 2000, { event: 'schedule' })] },
      { name: 'Nightly / android-device-test', attempts: [pushRun('2026-12-12', 41, 2100, { event: 'schedule' })] },
    ],
  };
  assert.deepEqual(nightlyJobs(nightly).jobs.map((j) => [j.name, j.attempts.map((a) => a.runId)]), [['android-device-test', [40, 41]]]);
});

test('should chart the nightly release framework pair without the old Bazel release job given the old binary size job', () => {
  const nightly = {
    generated: '2026-12-21T10:00:00Z',
    jobs: [
      { name: 'iOS Binary Size / Measure iOS Framework Size', attempts: [pushRun('2026-12-18', 1, 1000, { event: 'schedule' })] },
      { name: 'Nightly / bazel-build-ios-release', attempts: [pushRun('2026-12-19', 2, 1100, { event: 'workflow_dispatch' })] },
      {
        name: 'Nightly / ios-framework-size',
        attempts: [
          pushRun('2026-12-19', 2, 950, { event: 'workflow_dispatch' }),
          pushRun('2026-12-20', 3, 900, { event: 'schedule' }),
          pushRun('2026-12-20', 4, 50, { headBranch: 'feature', event: 'workflow_dispatch' }),
          pushRun('2026-12-21', 5, 60),
        ],
      },
      {
        name: 'Nightly / bazel-ios-framework-size',
        attempts: [pushRun('2026-12-18', 1, 850, { event: 'schedule' }), pushRun('2026-12-20', 3, 800, { event: 'schedule' })],
      },
    ],
  };
  const pair = jobPairsModel({ nightly }, 30).find((p) => p.id === 'ios-framework-size');
  assert.deepEqual(pair.chart, [
    { date: '2026-12-18', gradle: 1000, bazel: 850, lowSample: true },
    { date: '2026-12-20', gradle: 900, bazel: 800, lowSample: true },
  ]);
});

test('should chart the UI test pair from scheduled and manual runs on main given nightly runs on main and a branch', () => {
  const nightly = {
    generated: '2026-12-22T10:00:00Z',
    jobs: [
      {
        name: 'Nightly / ios-ui-test',
        attempts: [
          pushRun('2026-12-20', 1, 1500, { event: 'schedule', additionalBuildSeconds: 0 }),
          pushRun('2026-12-21', 2, 1400, { event: 'workflow_dispatch', additionalBuildSeconds: 0 }),
          pushRun('2026-12-20', 1, 100, { headBranch: 'feature', event: 'workflow_dispatch' }),
        ],
      },
      {
        name: 'Nightly / bazel-ios-ui-test',
        attempts: [
          pushRun('2026-12-20', 1, 1300, { event: 'schedule' }),
          pushRun('2026-12-21', 2, 1200, { event: 'workflow_dispatch' }),
          pushRun('2026-12-21', 2, 90, { headBranch: 'feature', event: 'schedule' }),
        ],
      },
    ],
  };
  const pair = jobPairsModel({ nightly }, 30).find((p) => p.id === 'ios-ui-test');
  assert.deepEqual(pair.chart, [
    { date: '2026-12-20', gradle: 1500, bazel: 1300, lowSample: true },
    { date: '2026-12-21', gradle: 1400, bazel: 1200, lowSample: true },
  ]);
});

test('should pair each nightly Gradle run with the Bazel push run of its commit given two nights of one commit', () => {
  for (const [gradle, bazel] of [['build-ios', 'bazel-build-ios'], ['ios-snapshot-test', 'bazel-ios-snapshot-test']]) {
    const night = (date, runId, seconds) => pushRun(date, runId, seconds, { event: 'schedule', headSha: 'sha2' });
    const ci = {
      generated: '2026-12-30T10:00:00Z',
      jobs: [
        { name: `CI / ${gradle}`, attempts: [pushRun('2026-12-26', 1, 900)] },
        {
          name: `CI / ${bazel}`,
          attempts: [
            pushRun('2026-12-26', 1, 300, { bundleWaitSeconds: 0 }),
            pushRun('2026-12-28', 2, 320, { bundleWaitSeconds: 0 }),
            pushRun('2026-12-28', 3, 999, { bundleWaitSeconds: 0 }),
          ],
        },
      ],
    };
    const nightly = { generated: '2026-12-30T09:00:00Z', jobs: [{ name: `Nightly / ${gradle}`, attempts: [night('2026-12-29', 4, 800), night('2026-12-30', 5, 700)] }] };
    assert.deepEqual(jobPairsModel({ ci, nightly }, 30).find((p) => p.id === gradle).chart, [
      { date: '2026-12-26', gradle: 900, bazel: 300, lowSample: true },
      { date: '2026-12-29', gradle: 800, bazel: 320, lowSample: true },
      { date: '2026-12-30', gradle: 700, bazel: 320, lowSample: true },
    ]);
  }
});

test('should keep the Bazel time of each night of the UI test pair given two nights of one commit', () => {
  const night = (date, runId, seconds) => pushRun(date, runId, seconds, { event: 'schedule', headSha: 'sha1' });
  const nightly = {
    generated: '2026-12-30T10:00:00Z',
    jobs: [
      { name: 'Nightly / ios-ui-test', attempts: [night('2026-12-29', 1, 900), night('2026-12-30', 2, 800)].map(a => ({ ...a, additionalBuildSeconds: 0 })) },
      { name: 'Nightly / bazel-ios-ui-test', attempts: [night('2026-12-29', 1, 200), night('2026-12-30', 2, 400)] },
    ],
  };
  assert.deepEqual(jobPairsModel({ nightly }, 30).find((p) => p.id === 'ios-ui-test').chart.map((r) => r.bazel), [200, 400]);
});

test('should load job times and scenario times separately given the Build and CI pages', () => {
  assert.deepEqual(PAGES.buildTimes.files, ['ci.json', 'nightly.json']);
  assert.deepEqual(PAGES.buildBenchmarks.files, ['build-times.json']);
});

test('should load the file of every job pair on the Build times page given the job pairs', () => {
  assert.deepEqual(
    JOB_PAIRS.flatMap((pair) => pair.files.map((file) => `${file}.json`)).filter((file) => !PAGES.buildTimes.files.includes(file)),
    [],
  );
});

test('should count one pair with every passed run in the medians given reruns of a commit', () => {
  const rerun = (durationSeconds, number, extra = {}) => pushRun('2026-12-09', 1, durationSeconds, { attempt: number, ...extra });
  const gradle = [rerun(600, 1), rerun(700, 2), rerun(1100, 3), rerun(5000, 4, { conclusion: 'failure' })];
  const [build] = pairSummaryModel({ ci: ciJobs(gradle, [rerun(100, 1), rerun(200, 2), rerun(600, 3)]) }, 30);
  assert.deepEqual([build.pairs, build.gradle.median, build.bazel.median, build.saved], [1, 700, 200, 500]);
});

test('should cut the runs by the range and keep the case of a pair given a counterpart and build data before it', () => {
  const ci = ciJobs(
    [pushRun('2026-12-09', 1, 600), pushRun('2026-12-01', 2, 5000), pushRun('2026-12-09', 3, 900)],
    [pushRun('2026-12-01', 1, 4000), pushRun('2026-12-09', 2, 100), pushRun('2026-12-09', 3, 300)],
  );
  const data = ranActions({ app: [[3, 524, '2026-12-01']] });
  const [build] = pairSummaryModel({ ci, 'bazel-build-data': data }, 7);
  assert.deepEqual([build.pairs, build.gradle.median, build.bazel.median, build.leftOut], [1, 900, 300, 0]);
  assert.deepEqual(build.cases.map((c) => c.pairs), [0, 1]);
});

test('should give the median and P90 of each side of a pair given push runs on main', () => {
  const [build, snapshots] = pairSummaryModel({ ci: pairCi }, 30);
  assert.equal(build.title, 'Build iOS');
  assert.deepEqual([build.gradle.median, build.gradle.p90, build.bazel.median, build.bazel.p90], [700, 800, 100, 120]);
  assert.equal(build.saved, 600);
  assert.equal(build.pairs, 3);
  assert.equal(snapshots.bazel.median, null);
  assert.equal(snapshots.saved, null);
});

const ranActions = (steps) => ({
  generated: '2026-12-10T10:00:00Z',
  series: {
    'build-data/bazel-build-ios.json': Object.fromEntries(
      Object.entries(steps).map(([step, runs]) => [
        `${step}/ran-actions`,
        runs.map(([runId, value, date = '2026-12-09']) => ({ date, commit: `sha${runId}`, value })),
      ]),
    ),
  },
});

const sameCommits = (runs) =>
  ciJobs(
    runs.map(([runId, gradle]) => pushRun('2026-12-09', runId, gradle)),
    runs.map(([runId, , bazel]) => pushRun('2026-12-09', runId, bazel)),
  );

const caseRows = (pair) => pair.cases.map((c) => [c.title, c.pairs, c.gradle.median, c.bazel.median, c.saved]);

test('should split the build pair into two cases given the actions that ran for each commit', () => {
  const ci = sameCommits([[1, 1100, 400], [2, 1300, 1500], [3, 900, 800], [4, 1200, 420], [5, 1400, 1600]]);
  const data = ranActions({ app: [[1, 2], [2, 300], [4, 49], [5, 50]], frameworks: [[1, 1], [2, 224], [4, 1], [5, 1]] });
  const [build, snapshots] = pairSummaryModel({ ci, 'bazel-build-data': data }, 30);
  assert.deepEqual(caseRows(build), [
    ['nothing built again', 2, 1150, 410, 740],
    ['Kotlin changed', 2, 1350, 1550, -200],
  ]);
  assert.deepEqual([build.pairs, build.leftOut], [5, 1]);
  assert.equal(snapshots.cases, undefined);
});

test('should keep a commit in the Kotlin changed case given a later run of it that built nothing', () => {
  const data = ranActions({ app: [[1, 524, '2026-12-09'], [1, 3, '2026-12-10']] });
  const [build] = pairSummaryModel({ ci: sameCommits([[1, 1100, 400]]), 'bazel-build-data': data }, 30);
  assert.deepEqual(build.cases.map((c) => c.pairs), [0, 1]);
});

test('should leave every build pair out of both cases given no build data', () => {
  const [build] = pairSummaryModel({ ci: pairCi }, 30);
  assert.deepEqual(caseRows(build), [
    ['nothing built again', 0, null, null, null],
    ['Kotlin changed', 0, null, null, null],
  ]);
  assert.equal(build.leftOut, 3);
});

const buildData = {
  generated: '2026-12-10T10:00:00Z',
  series: {
    'build-data/bazel-build-ios.json': {
      'app/critical-path': points([30, 10, 20]),
      'app/actions': points([900, 950, 959]),
      'app/disk-cache-hits': points([0, 940, 959]),
      'disk-cache/restored': points([0, 1, 1]),
    },
  },
};

test('should give the restore share and the critical path of each step given the build data of main', () => {
  const model = bazelBuildDataModel(buildData, { generated: '2026-12-10T10:00:00Z', series: {} }, 30);
  assert.deepEqual([model.restores, model.restoresFound], [3, 2]);
  assert.equal(Math.round(model.restoreShare), 67);
  const notRecorded = { wallTime: null, analysisTime: null, ranActions: null };
  const app = { step: 'app', criticalPath: 20, latestCriticalPath: 20, actions: 959, diskCacheHits: 959, ...notRecorded };
  assert.deepEqual(model.steps, [app]);
  assert.deepEqual(model.framework, { gradle: null, bazel: null });
});

test('should give the latest wall time, analysis time and ran actions of a step given build data that has them', () => {
  const data = {
    generated: '2026-12-10T10:00:00Z',
    series: {
      'build-data/bazel-build-ios.json': {
        'build/critical-path': points([300, 200]),
        'build/wall-time': points([500, 400]),
        'build/analysis-time': points([90, 40]),
        'build/ran-actions': points([524, 3]),
      },
    },
  };
  const [step] = bazelBuildDataModel(data, null, 30).steps;
  assert.deepEqual([step.step, step.wallTime, step.analysisTime, step.ranActions, step.latestCriticalPath], ['build', 400, 40, 3, 200]);
});

test('should leave a value of a step empty given a latest entry that lacks it', () => {
  const earlier = (value) => points([value]);
  const data = {
    generated: '2026-12-10T10:00:00Z',
    series: {
      'build-data/bazel-build-ios.json': {
        'build/critical-path': points([300, 200]),
        'build/wall-time': earlier(500),
        'build/analysis-time': earlier(90),
        'build/actions': earlier(900),
        'build/ran-actions': earlier(524),
        'build/disk-cache-hits': earlier(10),
      },
    },
  };
  const noValues = { wallTime: null, analysisTime: null, actions: null, ranActions: null, diskCacheHits: null };
  assert.deepEqual(bazelBuildDataModel(data, null, 30).steps, [{ step: 'build', criticalPath: 250, latestCriticalPath: 200, ...noValues }]);
});

test('should leave out a step given a latest run that no longer has it', () => {
  const data = {
    generated: '2026-12-10T10:00:00Z',
    series: {
      'build-data/bazel-build-ios.json': {
        'klibs/critical-path': points([5, 6]).slice(0, 1),
        'build/critical-path': points([300, 200]),
      },
    },
  };
  assert.deepEqual(bazelBuildDataModel(data, null, 30).steps.map((row) => row.step), ['build']);
});

test('should give the latest size of both frameworks given a Gradle and a Bazel series', () => {
  const sizes = {
    generated: '2026-12-10T10:00:00Z',
    series: {
      'size/ios-framework.json': { 'section/__text': points([100, 110]), 'section/__data': points([10, 10]) },
      'size/ios-framework-bazel.json': { 'section/__text': points([105]), 'section/__data': points([9]) },
    },
  };
  assert.deepEqual(bazelBuildDataModel(buildData, sizes, 30).framework, { gradle: 120, bazel: 114 });
});

test('should give no restore share given no build data', () => {
  const model = bazelBuildDataModel({ generated: '2026-12-10T10:00:00Z', series: {} }, null, 30);
  assert.equal(model.restoreShare, null);
  assert.deepEqual(model.steps, []);
});
