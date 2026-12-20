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
  dateTickCount,
  tipLeft,
  LOW_SAMPLE_RUNS,
  runChanges,
  rollingAverage,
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

test('should give median and P90 of successful runs, and wait, success rate and reruns of all runs, given the attempts of a job', () => {
  const attempts = [
    ...[10, 20, 30, 40, 50, 60, 70, 80, 90, 100].map((d, i) => attempt('2026-12-0' + (1 + (i % 8)), 100 + i, 'success', d, 20)),
    attempt('2026-12-08', 200, 'failure', 5, 20),
    attempt('2026-12-08', 200, 'success', 6, 20, 2),
    attempt('2026-12-08', 201, 'skipped', null, null),
  ];
  const stats = jobStats(attempts);
  assert.equal(stats.median, 50);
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
    { date: '2026-12-07', median: 60, p90: 60, runs: 1, passed: 1, failed: 0, lowSample: true },
    { date: '2026-12-08', median: 45, p90: 60, runs: 3, passed: 2, failed: 1, lowSample: true },
  ]);
});

test('should repeat the last day with runs given days with no runs', () => {
  const stats = dailyStats([attempt('2026-12-05', 1, 'success', 60), attempt('2026-12-08', 2, 'success', 30)]);
  assert.deepEqual(stats.map((d) => [d.date, d.median, d.runs, d.carriedFrom ?? null]), [
    ['2026-12-05', 60, 1, null],
    ['2026-12-06', 60, 0, '2026-12-05'],
    ['2026-12-07', 60, 0, '2026-12-05'],
    ['2026-12-08', 30, 1, null],
  ]);
});

test('should leave a gap on a day whose runs all failed and show the last recorded run on the day with no runs after it', () => {
  const stats = dailyStats([
    attempt('2026-12-05', 1, 'success', 60),
    attempt('2026-12-06', 2, 'failure', 10),
    attempt('2026-12-08', 3, 'success', 30),
  ]);
  assert.deepEqual(stats.map((d) => [d.date, d.median, d.failed, d.carriedFrom ?? null]), [
    ['2026-12-05', 60, 0, null],
    ['2026-12-06', null, 1, null],
    ['2026-12-07', 60, 0, '2026-12-05'],
    ['2026-12-08', 30, 0, null],
  ]);
});

test('should give no P90 below the median given any set of 1 to 40 run times', () => {
  for (let n = 1; n <= 40; n++) {
    const values = Array.from({ length: n }, (_, i) => ((i * 7919) % 97) + i / 10);
    assert.ok(percentile(values, 90) >= median(values), `n = ${n}`);
  }
});

test('should give the same median and P90 given a single run', () => {
  const stats = jobStats([attempt('2026-12-08', 1, 'success', 61.25)]);
  assert.equal(stats.median, 61.25);
  assert.equal(stats.p90, 61.25);
});

test('should give no median or P90 instead of zero given no runs', () => {
  assert.equal(median([]), null);
  assert.equal(percentile([], 90), null);
});

test('should keep the full precision of run times given seconds with fractions', () => {
  assert.equal(median([10.25, 20.5]), 15.375);
  assert.equal(percentile([10.25, 20.5, 30.125], 90), 30.125);
});

test('should keep one slow outlier out of the median and in the P90 only given fewer than 10 runs', () => {
  assert.equal(median([60, 61, 62, 63, 900]), 62);
  assert.equal(percentile([60, 61, 62, 63, 900], 90), 900);
  const many = [...Array.from({ length: 19 }, (_, i) => 60 + i), 900];
  assert.equal(percentile(many, 90), 77);
});

test('should leave failed, cancelled and timed out runs out of the run times and count them as failed given a mixed day', () => {
  const attempts = [
    attempt('2026-12-08', 1, 'success', 100),
    attempt('2026-12-08', 2, 'failure', 5),
    attempt('2026-12-08', 3, 'cancelled', 2),
    attempt('2026-12-08', 4, 'timed_out', 3600),
    attempt('2026-12-08', 5, 'skipped', null),
  ];
  assert.deepEqual(dailyStats(attempts), [{ date: '2026-12-08', median: 100, p90: 100, runs: 4, passed: 1, failed: 3, lowSample: true }]);
  const stats = jobStats(attempts);
  assert.equal(stats.median, 100);
  assert.equal(stats.runs, 4);
  assert.equal(stats.successRate, 25);
});

test('should flag a low sample given fewer than 10 successful runs on a day and no flag given 10 or none', () => {
  const day = (n, conclusion = 'success') => Array.from({ length: n }, (_, i) => attempt('2026-12-08', i + 1, conclusion, 60));
  assert.equal(LOW_SAMPLE_RUNS, 10);
  assert.equal(dailyStats(day(9))[0].lowSample, true);
  assert.equal(dailyStats(day(10))[0].lowSample, false);
  assert.equal(dailyStats(day(3, 'failure'))[0].lowSample, false);
});

test('should give one date tick for each day given a span shorter than the tick limit and the limit given a longer span', () => {
  assert.equal(dateTickCount('2026-12-08', '2026-12-08', 7), 1);
  assert.equal(dateTickCount('2026-12-05', '2026-12-09', 7), 4);
  assert.equal(dateTickCount('2026-12-05', '2026-12-09', 2), 2);
  assert.equal(dateTickCount('2025-12-10', '2026-12-09', 7), 7);
});

test('should place the tooltip right of the point given room on the right', () => {
  assert.equal(tipLeft(100, 300, 800), 112);
});

test('should place the tooltip left of the point given no room on the right', () => {
  assert.equal(tipLeft(700, 300, 800), 388);
});

test('should place the tooltip at the left edge given no room on either side', () => {
  assert.equal(tipLeft(200, 300, 400), 0);
});

test('should repeat 1 December on 2 December and leave 3 December empty given runs on 1 and 4 December and a failure on 3 December', () => {
  const attempts = [attempt('2026-12-01', 1, 'success', 60), attempt('2026-12-03', 2, 'failure', 5), attempt('2026-12-04', 3, 'success', 30)];
  assert.deepEqual(
    dailyStats(attempts).map((d) => [d.date, d.median, d.runs]),
    [['2026-12-01', 60, 1], ['2026-12-02', 60, 0], ['2026-12-03', null, 1], ['2026-12-04', 30, 1]],
  );
});

test('should give no points given no finished attempts', () => {
  assert.deepEqual(dailyStats([attempt('2026-12-01', 1, 'skipped', null)]), []);
});

test('should find the latest run given 200000 attempts', () => {
  const attempts = Array.from({ length: 200000 }, (_, i) => attempt('2026-12-08', i + 1, 'success', 10));
  assert.deepEqual(latestRunJobs({ jobs: [{ name: 'lint', attempts }] }).map((j) => j.name), ['lint']);
});

test('should give each run its change against the run before given three runs', () => {
  const runs = [{ median: 500 }, { median: 550 }, { median: 495 }];
  assert.deepEqual(runChanges(runs).map((r) => r.change && Math.round(r.change)), [null, 10, -10]);
});

test('should give no change given the first run', () => {
  assert.deepEqual(runChanges([{ median: 500 }]).map((r) => r.change), [null]);
});

test('should measure the change from a negative value given a frame overrun below zero', () => {
  assert.equal(runChanges([{ median: -4 }, { median: -2 }])[1].change, 50);
});

test('should average the runs of the last 28 days given runs spread over 40 days', () => {
  const runs = [
    { date: '2026-11-01', value: 10 },
    { date: '2026-11-10', value: 20 },
    { date: '2026-12-10', value: 60 },
  ];
  assert.deepEqual(rollingAverage(runs, 28).map((p) => p.value), [10, 15, 60]);
});

test('should skip a run with no value in the average given a null in the window', () => {
  const runs = [
    { date: '2026-12-01', value: 10 },
    { date: '2026-12-02', value: null },
    { date: '2026-12-03', value: 30 },
  ];
  assert.deepEqual(rollingAverage(runs, 28).map((p) => p.value), [10, 10, 20]);
});
