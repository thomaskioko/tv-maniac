import test from 'node:test';
import assert from 'node:assert/strict';
import {
  RANGES,
  cutRange,
  median,
  percentile,
  changePercent,
  tone,
  worseBy,
  latestRunJobs,
  jobStats,
  dailyStats,
  sumMetrics,
} from './series.js';

const daily = (values, start = '2026-12-01') =>
  values.map((value, i) => ({ date: new Date(Date.parse(start) + i * 86400000).toISOString().slice(0, 10), value }));

test('should offer 4 weeks, 12 weeks, 6 months and 1 year given the range picker', () => {
  assert.deepEqual(
    RANGES.map((r) => [r.label, r.days]),
    [['1 week', 7], ['4 weeks', 28], ['12 weeks', 84], ['6 months', 182], ['1 year', 364]],
  );
});

test('should keep only points inside the range given a series longer than the range', () => {
  const points = daily(Array.from({ length: 100 }, (_, i) => i), '2026-09-01');
  const cut = cutRange(points, 28);
  assert.equal(cut.length, 29);
  assert.equal(cut.at(-1), points.at(-1));
  assert.equal(cut[0].date, '2026-11-11');
});

test('should end the range at the given date given an until date', () => {
  const points = daily([1, 2, 3, 4, 5, 6, 7, 8, 9, 10], '2026-12-01');
  const cut = cutRange(points, 3, '2026-12-08');
  assert.deepEqual(cut.map((p) => p.value), [5, 6, 7, 8]);
});

test('should read date and time values given points with a time', () => {
  const points = [
    { date: '2026-12-01T04:30:00Z', value: 1 },
    { date: '2026-12-08T04:30:00Z', value: 2 },
  ];
  assert.equal(cutRange(points, 3).length, 1);
  assert.equal(cutRange(points, 7).length, 2);
});

test('should return no points given an empty series', () => {
  assert.deepEqual(cutRange([], 28), []);
});

test('should take the middle value given an odd count and the mean of the middle two given an even count', () => {
  assert.equal(median([5, 1, 3]), 3);
  assert.equal(median([4, 1, 3, 2]), 2.5);
  assert.equal(median([]), null);
});

test('should take the nearest rank given a percentile', () => {
  const values = Array.from({ length: 10 }, (_, i) => i + 1);
  assert.equal(percentile(values, 90), 9);
  assert.equal(percentile([7], 90), 7);
  assert.equal(percentile([], 90), null);
});

test('should measure the change against the start of the range given a rising series', () => {
  assert.equal(changePercent(daily([100, 120, 110])), 10);
});

test('should be zero given one point or a start of zero', () => {
  assert.equal(changePercent(daily([5])), 0);
  assert.equal(changePercent(daily([0, 5])), 0);
  assert.equal(changePercent([]), 0);
});

test('should mark a rise as worse given a series where lower is better', () => {
  assert.equal(tone(12, true), 'worse');
  assert.equal(tone(-12, true), 'better');
});

test('should mark a rise as better given a series where higher is better', () => {
  assert.equal(tone(12, false), 'better');
  assert.equal(tone(-12, false), 'worse');
});

test('should mark a change under 0.05 percent as flat given either direction', () => {
  assert.equal(tone(0.04, true), 'flat');
  assert.equal(tone(-0.04, false), 'flat');
});

test('should flag a number worse by 5 percent or more given the direction of the series', () => {
  assert.equal(worseBy(5, true, 5), true);
  assert.equal(worseBy(4.9, true, 5), false);
  assert.equal(worseBy(-5, false, 5), true);
  assert.equal(worseBy(-5, true, 5), false);
});

test('should sum metrics that share a date and commit given several section series', () => {
  const metrics = {
    'section/__text': [
      { date: '2026-12-01', commit: 'a', value: 10 },
      { date: '2026-12-02', commit: 'b', value: 12 },
    ],
    'section/__data': [
      { date: '2026-12-01', commit: 'a', value: 1 },
      { date: '2026-12-02', commit: 'b', value: 2 },
    ],
    'bridge/symbols': [{ date: '2026-12-01', commit: 'a', value: 500 }],
  };
  assert.deepEqual(sumMetrics(metrics, 'section/'), [
    { date: '2026-12-01', commit: 'a', value: 11 },
    { date: '2026-12-02', commit: 'b', value: 14 },
  ]);
  assert.deepEqual(sumMetrics({}, 'section/'), []);
});

const attempt = (date, runId, conclusion, durationSeconds, queuedSeconds = 10, n = 1) => ({
  date,
  runId,
  attempt: n,
  conclusion,
  startedAt: `${date}T10:00:00Z`,
  completedAt: `${date}T10:10:00Z`,
  queuedSeconds,
  durationSeconds,
});

test('should list only the jobs of the latest run given jobs that no longer exist', () => {
  const ci = {
    jobs: [
      { name: 'old-job', attempts: [attempt('2026-11-01', 1, 'success', 60)] },
      { name: 'lint', attempts: [attempt('2026-11-01', 1, 'success', 60), attempt('2026-12-08', 9, 'success', 70)] },
      { name: 'spotless', attempts: [attempt('2026-12-08', 9, 'success', 30)] },
      { name: 'skipped-today', attempts: [attempt('2026-12-07', 8, 'success', 30)] },
    ],
  };
  assert.deepEqual(latestRunJobs(ci).map((j) => j.name), ['lint', 'spotless']);
});

test('should take the run with the highest id as the latest given a re-run of an older run that started later', () => {
  const rerun = { ...attempt('2026-12-08', 100, 'success', 90, 10, 2), startedAt: '2026-12-08T11:00:00Z' };
  const ci = {
    jobs: [
      { name: 'removed-job', attempts: [attempt('2026-12-08', 100, 'success', 60), rerun] },
      { name: 'lint', attempts: [attempt('2026-12-08', 101, 'success', 70)] },
    ],
  };
  assert.deepEqual(latestRunJobs(ci).map((j) => j.name), ['lint']);
});

test('should list no jobs given a ci file with no jobs', () => {
  assert.deepEqual(latestRunJobs({ jobs: [] }), []);
});

test('should give median, P90, wait, success rate and reruns given the attempts of a job', () => {
  const attempts = [
    ...[10, 20, 30, 40, 50, 60, 70, 80, 90, 100].map((d, i) => attempt('2026-12-0' + (1 + (i % 8)), 100 + i, 'success', d, 20)),
    attempt('2026-12-08', 200, 'failure', 5, 20),
    attempt('2026-12-08', 200, 'success', 6, 20, 2),
    attempt('2026-12-08', 201, 'skipped', null, null),
  ];
  const stats = jobStats(attempts);
  assert.equal(stats.median, 45);
  assert.equal(stats.p90, 90);
  assert.equal(stats.wait, 20);
  assert.equal(stats.runs, 12);
  assert.equal(stats.reruns, 1);
  assert.equal(stats.successRate, (11 / 12) * 100);
});

test('should give null values given a job with no finished attempt', () => {
  const stats = jobStats([attempt('2026-12-08', 1, null, null, null)]);
  assert.equal(stats.median, null);
  assert.equal(stats.successRate, null);
});

test('should give one point for each day with median and P90 given several attempts on a day', () => {
  const attempts = [
    attempt('2026-12-07', 1, 'success', 60),
    attempt('2026-12-08', 2, 'success', 30),
    attempt('2026-12-08', 3, 'failure', 90),
    attempt('2026-12-08', 4, 'success', 60),
  ];
  assert.deepEqual(dailyStats(attempts), [
    { date: '2026-12-07', median: 60, p90: 60, runs: 1, failed: 0 },
    { date: '2026-12-08', median: 60, p90: 90, runs: 3, failed: 1 },
  ]);
});

test('should find the latest run given 200000 attempts', () => {
  const attempts = Array.from({ length: 200000 }, (_, i) => attempt('2026-12-08', i + 1, 'success', 10));
  assert.deepEqual(latestRunJobs({ jobs: [{ name: 'lint', attempts }] }).map((j) => j.name), ['lint']);
});
