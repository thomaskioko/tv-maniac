import test from 'node:test';
import assert from 'node:assert/strict';
import { jobPageModel, jobPairsModel, pairSummaryModel } from './models.js';

const generated = '2026-12-28T21:19:04Z';
const run = (durationSeconds, extra = {}) => ({
  date: '2026-12-28', headSha: 'abc', headBranch: 'main', event: 'schedule',
  conclusion: 'success', runId: 1, attempt: 1, durationSeconds, ...extra,
});
const job = (name, ...attempts) => ({ name, attempts });
const releases = (jobs, view, selected) => jobPageModel('releases', { generated, jobs }, 28, view, selected);
const weekly = [
  job('Weekly Dev Build Android / build', run(300, { date: '2026-12-07' })),
  job('Weekly Dev Build Android / Build Android App', run(392)),
  job('Weekly Dev Build iOS / Build iOS App', run(3620, { conclusion: 'cancelled' }),
    run(888, { event: 'workflow_dispatch', headBranch: 'feature' }), run(1922, { headBranch: 'other' })),
  job('Weekly Dev Build iOS / deploy-testflight', run(6000)),
];

test('should compare weekly builds given no production builds and a cancelled iOS job on main', () => {
  const model = releases(weekly);
  assert.equal(model.view, 'weekly');
  assert.deepEqual(model.tabs.map(t => t.label), ['Production', 'Weekly dev', 'Beta', 'Jobs']);
  assert.deepEqual(model.series.map(s => [s.label, s.median, s.count]), [['Android', 346, 2], ['iOS', null, 0]]);
  assert.deepEqual(model.chart.map(row => row.date), ['2026-12-07', '2026-12-28']);
  assert.equal(model.chart[0].ios.reason, 'No runs');
  assert.equal(model.chart[1].android.median, 392);
  assert.equal(model.chart[1].ios.reason, 'Cancelled');
  assert.equal(model.jobs.rows.length, 4);
  assert.equal(releases(weekly, 'production').chart.length, 0);
  assert.equal(releases(weekly, 'unknown').view, 'weekly');
});

test('should keep channel medians separate given releases, beta builds and weekly builds', () => {
  const tag = { headBranch: 'v1.2.3', event: 'push' };
  const manual = { event: 'workflow_dispatch' };
  const jobs = [...weekly,
    job('Release Android / Build Android App', run(100, tag), run(1, { event: 'push' })),
    job('Release iOS / build', run(200, tag), run(250, tag), run(300, { ...tag, conclusion: 'failure' })),
    job('Beta Release / build-android', run(123, manual)),
    job('Beta Release / build-ios', run(0, { ...manual, conclusion: 'skipped' })),
  ];
  const model = releases(jobs);
  assert.equal(model.view, 'production');
  assert.equal(model.chart.length, 1);
  assert.deepEqual(model.series.map(s => [s.median, s.count]), [[100, 1], [225, 2]]);
  assert.equal(releases(jobs, 'beta').chart[0].ios.reason, 'Skipped');
  assert.equal(releases(jobs.slice(-2)).view, 'beta');
  assert.equal(releases([], 'jobs').jobs.empty, true);
  const linked = releases(jobs, null, weekly[2].name);
  assert.equal(linked.view, 'jobs');
  assert.equal(linked.jobs.selected, weekly[2].name);
  assert.equal(linked.jobs.rows.find(row => row.name === linked.jobs.selected).median, 1405);
});

test('should use the complete build once in all comparisons given inline and reused Gradle builds', () => {
  const nightly = { generated, jobs: [
    job('Nightly / ios-ui-test', run(500, { additionalBuildSeconds: 0 }),
      run(100, { additionalBuildSeconds: 300, runId: 2 }), run(10, { additionalBuildSeconds: null, runId: 3 })),
    job('Nightly / bazel-ios-ui-test', run(180), run(10, { headSha: 'unmatched' })),
    job('Nightly / ios-framework-size', run(600)),
    job('Nightly / bazel-ios-framework-size', run(400)),
  ] };
  const model = jobPageModel('nightly', nightly, 7);
  assert.equal(model.view, 'ios-ui-test');
  assert.deepEqual(model.series.map(s => [s.label, s.median, s.count]), [['Gradle', 450, 2], ['Bazel', 180, 1]]);
  assert.equal(model.jobs.rows.find(row => row.name === 'ios-ui-test').median, 100);
  assert.equal(jobPairsModel({ nightly }, 7).at(-1).chart[0].gradle, 450);
  assert.equal(pairSummaryModel({ nightly }, 7).at(-1).saved, 270);
  const framework = jobPageModel('nightly', nightly, 7, 'ios-framework-size');
  assert.deepEqual(framework.series.map(s => s.median), [600, 400]);
});

test('should explain gaps without copying prior times given incomplete or unpaired nights', () => {
  const nightly = { generated, jobs: [
    job('Nightly / ios-ui-test', run(100, { additionalBuildSeconds: null }),
      run(5535, { date: '2026-12-27', conclusion: 'failure' })),
    job('Nightly / bazel-ios-ui-test', run(200), run(20, { date: '2026-12-27', conclusion: 'cancelled' })),
  ] };
  const model = jobPageModel('nightly', nightly, 7);
  assert.deepEqual(model.series.map(s => s.median), [null, null]);
  assert.deepEqual(model.chart.map(d => [d.gradle.reason, d.bazel.reason]), [
    ['Failed', 'Cancelled'], ['Build time unavailable', 'No matching commit'],
  ]);
  assert.equal(pairSummaryModel({ nightly }, 7).at(-1).pairs, 0);
});

test('should include the shared build once given a manual Nightly run on main', () => {
  const manual = { date: '2026-12-29', event: 'workflow_dispatch', runId: 52419362818 };
  const nightly = { generated: '2026-12-29T02:05:00Z', jobs: [
    job('Nightly / ios-ui-test', run(1740, { ...manual, additionalBuildSeconds: 2841 })),
    job('Nightly / bazel-ios-ui-test', run(3021, manual)),
  ] };
  const model = jobPageModel('nightly', nightly, 28, 'ios-ui-test');
  assert.deepEqual(model.series.map(s => [s.median, s.count]), [[4581, 1], [3021, 1]]);
  assert.equal(model.chart[0].gradle.median, 4581);
  assert.equal(model.jobs.rows.find(row => row.name === 'ios-ui-test').median, 1740);
});

const dec26 = { date: '2026-12-26', headSha: 'paired', runId: 26 };
const dec27 = { date: '2026-12-27', headSha: 'failed', runId: 27 };
const feature = { headBranch: 'feature', event: 'workflow_dispatch' };
const timeouts = { generated, jobs: [
  job('Nightly / ios-ui-test',
    run(2240, { ...dec26, additionalBuildSeconds: 0 }), run(3924, { ...dec26, ...feature, runId: 10 }),
    run(4238, { ...dec27, conclusion: 'failure' }), run(4136, { ...dec27, ...feature, runId: 52041946708 }),
    run(4590, { conclusion: 'cancelled' }), run(4583, { attempt: 2, conclusion: 'cancelled' })),
  job('Nightly / bazel-ios-ui-test', run(1771, dec26), run(5535, { ...dec27, conclusion: 'cancelled' }), run(4416)),
] };

test('should show the December 26 pair given no matching iOS UI times on December 27 and 28', () => {
  const model = jobPageModel('nightly', timeouts, 28, 'ios-ui-test');
  const gaps = model.chart.slice(1);
  assert.deepEqual(gaps.map(day => [day.date, day.gradle.median, day.bazel.median]), [
    ['2026-12-27', 2240, 1771], ['2026-12-28', 2240, 1771],
  ]);
  assert.deepEqual(gaps.map(day => [day.gradle.reason, day.bazel.reason]), [
    ['Failed', 'Cancelled'], ['Cancelled', 'No matching commit'],
  ]);
  for (const point of gaps.flatMap(day => [day.gradle, day.bazel])) {
    assert.equal(point.carriedFrom, dec26.date);
    assert.equal(point.count, 0);
  }
  assert.deepEqual(model.series.map(s => [s.median, s.count]), [[2240, 1], [1771, 1]]);
  assert.equal(pairSummaryModel({ nightly: timeouts }, 28).at(-1).pairs, 1);
});

test('should keep December 26 outside the totals given a range starting on December 27', () => {
  const nightly = { ...timeouts, generated: '2027-01-02T12:00:00Z' };
  const model = jobPageModel('nightly', nightly, 7, 'ios-ui-test');
  assert.deepEqual(model.chart.map(day => [day.date, day.gradle.median, day.bazel.median]), [
    ['2026-12-27', 2240, 1771], ['2026-12-28', 2240, 1771],
  ]);
  assert.deepEqual(model.series.map(s => [s.median, s.count]), [[null, 0], [null, 0]]);
  const { jobs } = jobPageModel('nightly', nightly, 7, 'jobs', 'ios-ui-test');
  assert.deepEqual(jobs.chart.slice(0, 2).map(day => day.carriedFrom), [dec26.date, dec26.date]);
});

test('should show December 26 median and P90 given only a feature branch passed on December 27', () => {
  const { jobs } = jobPageModel('nightly', timeouts, 28, 'jobs', 'ios-ui-test');
  const [source, ...gaps] = jobs.chart;
  assert.deepEqual(gaps.map(day => [day.date, day.median, day.p90, day.carriedFrom]), [
    ['2026-12-27', 3082, 3924, source.date], ['2026-12-28', 3082, 3924, source.date],
  ]);
  assert.ok(gaps.every(day => !day.noSuccess));
  assert.deepEqual(gaps.map(day => [day.runs, day.passed, day.failed]), [[2, 1, 1], [2, 0, 2]]);
  const row = jobs.rows.find(row => row.name === 'ios-ui-test');
  assert.deepEqual(row.daily.map(day => day.median), [3082, 4136, null]);
  assert.equal(row.median, 3924);
});

test('should keep the measured December 28 pair given a successful Gradle retry', () => {
  const nightly = { generated, jobs: [
    job('Nightly / ios-ui-test',
      run(2240, { ...dec26, additionalBuildSeconds: 0 }),
      run(4590, { conclusion: 'cancelled' }), run(1800, { attempt: 2, additionalBuildSeconds: 0 })),
    job('Nightly / bazel-ios-ui-test', run(1771, dec26), run(4416)),
  ] };
  const model = jobPageModel('nightly', nightly, 28, 'ios-ui-test');
  assert.deepEqual(model.chart.at(-1).gradle, { median: 1800, count: 1, reason: null });
  const { jobs } = jobPageModel('nightly', nightly, 28, 'jobs', 'ios-ui-test');
  assert.equal(jobs.chart.at(-1).median, 1800);
  assert.equal(jobs.chart.at(-1).carriedFrom, undefined);
});
