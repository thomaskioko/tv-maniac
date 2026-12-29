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

test('should label the December 27 time given cancelled Gradle runs on December 28', () => {
  const source = run(4136, { date: '2026-12-27', headBranch: 'ci/gradle-ios-jobs-nightly',
    event: 'workflow_dispatch', runId: 52041946708 });
  const cancelled = run(4590, { conclusion: 'cancelled' });
  const nightly = { generated, jobs: [
    job('Nightly / ios-ui-test', source, cancelled, { ...cancelled, attempt: 2, durationSeconds: 4583 }),
    job('Nightly / bazel-ios-ui-test', run(4416)),
  ] };
  const model = jobPageModel('nightly', nightly, 28, 'ios-ui-test');
  const [day] = model.chart;
  assert.equal(day.date, '2026-12-28');
  assert.equal(day.gradle.median, 4136);
  assert.equal(day.gradle.carriedFrom, '2026-12-27');
  assert.equal(day.gradle.reason, 'Cancelled');
  assert.equal(day.gradle.count, 0);
  assert.equal(day.bazel.median, null);
  assert.match(model.note, /Dec 27 Gradle time from a feature branch/);
  assert.deepEqual(model.series.map(s => [s.median, s.count]), [[null, 0], [null, 0]]);
  assert.equal(pairSummaryModel({ nightly }, 28).at(-1).pairs, 0);
});

test('should keep the measured December 28 pair given a successful Gradle retry', () => {
  const nightly = { generated, jobs: [
    job('Nightly / ios-ui-test',
      run(4136, { date: '2026-12-27', headBranch: 'feature', event: 'workflow_dispatch', runId: 52041946708 }),
      run(4590, { conclusion: 'cancelled' }), run(1800, { attempt: 2, additionalBuildSeconds: 0 })),
    job('Nightly / bazel-ios-ui-test', run(4416)),
  ] };
  const model = jobPageModel('nightly', nightly, 28, 'ios-ui-test');
  assert.deepEqual(model.chart[0].gradle, { median: 1800, count: 1, reason: null });
  assert.doesNotMatch(model.note, /Dec 27/);
});
