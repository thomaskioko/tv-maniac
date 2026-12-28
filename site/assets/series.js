export const RANGES = [
  { id: '1w', label: '1 week', days: 7 },
  { id: '4w', label: '4 weeks', days: 28 },
  { id: '12w', label: '12 weeks', days: 84 },
  { id: '6m', label: '6 months', days: 182 },
  { id: '1y', label: '1 year', days: 364 },
];

const DAY = 86400000;
export const LOW_SAMPLE_RUNS = 10;
const time = (date) => Date.parse(date);
const numbers = (values) => values.filter((v) => typeof v === 'number');

export const dateTickCount = (firstDate, lastDate, maxTicks) =>
  Math.max(1, Math.min(maxTicks, Math.round((time(lastDate) - time(firstDate)) / DAY)));

const TIP_GAP = 12;

export const tipLeft = (x, tipWidth, chartWidth) =>
  x + TIP_GAP + tipWidth <= chartWidth ? x + TIP_GAP : Math.max(0, x - TIP_GAP - tipWidth);

export function cutRange(points, days, until) {
  if (!points.length) return [];
  const end = time(until ?? points.at(-1).date);
  return points.filter((p) => time(p.date) >= end - days * DAY && time(p.date) <= end + DAY - 1);
}

export function percentile(values, p) {
  const sorted = numbers(values).sort((a, b) => a - b);
  if (!sorted.length) return null;
  return sorted[Math.max(0, Math.ceil((p / 100) * sorted.length) - 1)];
}

export function median(values) {
  const sorted = numbers(values).sort((a, b) => a - b);
  if (!sorted.length) return null;
  const mid = sorted.length >> 1;
  return sorted.length % 2 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2;
}

export function changePercent(points) {
  if (points.length < 2) return 0;
  const first = points[0].value;
  if (Math.abs(first) < 1e-9) return 0;
  return ((points.at(-1).value - first) / Math.abs(first)) * 100;
}

export const runChanges = (runs) =>
  runs.map((run, i) => {
    const before = runs[i - 1]?.median;
    return { ...run, change: before ? ((run.median - before) / Math.abs(before)) * 100 : null };
  });

export const rollingAverage = (points, days) =>
  points.map((p, i) => {
    const from = time(p.date) - days * DAY;
    const window = numbers(points.slice(0, i + 1).filter((q) => time(q.date) > from).map((q) => q.value));
    return { ...p, value: window.length ? window.reduce((sum, v) => sum + v, 0) / window.length : null };
  });

export function tone(change, lowerIsBetter) {
  const worse = lowerIsBetter ? change : -change;
  if (worse > 0.05) return 'worse';
  if (worse < -0.05) return 'better';
  return 'flat';
}

export function worseBy(change, lowerIsBetter, threshold) {
  return (lowerIsBetter ? change : -change) >= threshold;
}

export function sumMetrics(metrics, prefix) {
  const sums = new Map();
  for (const [name, points] of Object.entries(metrics)) {
    if (!name.startsWith(prefix)) continue;
    for (const p of points) {
      const key = `${p.date}|${p.commit}`;
      const sum = sums.get(key) ?? { date: p.date, commit: p.commit, value: 0 };
      sum.value += p.value;
      sums.set(key, sum);
    }
  }
  return [...sums.values()].sort((a, b) => time(a.date) - time(b.date));
}

export const highestRunId = (ci) =>
  ci.jobs.reduce((highest, job) => job.attempts.reduce((acc, a) => (a.runId > acc ? a.runId : acc), highest), null);

export function latestRunJobs(ci) {
  const latest = highestRunId(ci);
  if (latest === null) return [];
  return ci.jobs.filter((job) => job.attempts.some((a) => a.runId === latest));
}

const finished = (attempts) => attempts.filter((a) => a.conclusion && a.conclusion !== 'skipped');
const durations = (attempts) => attempts.filter((a) => a.conclusion === 'success').map((a) => a.durationSeconds);
const nextDay = (date) => new Date(time(date) + DAY).toISOString().slice(0, 10);

export function jobStats(attempts) {
  const done = finished(attempts);
  const passed = durations(done);
  return {
    median: median(passed),
    p90: percentile(passed, 90),
    wait: median(done.map((a) => a.queuedSeconds)),
    runs: done.length,
    reruns: done.filter((a) => a.attempt > 1).length,
    successRate: done.length ? (done.filter((a) => a.conclusion === 'success').length / done.length) * 100 : null,
  };
}

export function dailyStats(attempts, until) {
  const days = new Map();
  for (const a of finished(attempts)) days.set(a.date, [...(days.get(a.date) ?? []), a]);
  const dates = [...days.keys()].sort((a, b) => time(a) - time(b));
  const end = until?.slice(0, 10) ?? dates.at(-1);
  const stats = [];
  for (let date = dates[0]; date && date <= end; date = nextDay(date)) {
    const list = days.get(date) ?? [];
    const recorded = stats.findLast((d) => d.median !== null);
    if (!list.length && recorded) {
      stats.push({ ...recorded, date, runs: 0, passed: 0, failed: 0, lowSample: false, carriedFrom: recorded.carriedFrom ?? recorded.date });
      continue;
    }
    const passed = durations(list);
    stats.push({
      date,
      median: median(passed),
      p90: percentile(passed, 90),
      runs: list.length,
      passed: passed.length,
      failed: list.length - passed.length,
      ...(list.length && !passed.length ? { unsuccessfulMedian: median(list.map((a) => a.durationSeconds)) } : {}),
      lowSample: passed.length > 0 && passed.length < LOW_SAMPLE_RUNS,
    });
  }
  return stats;
}
