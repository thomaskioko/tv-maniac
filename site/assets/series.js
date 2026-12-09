export const RANGES = [
  { id: '1w', label: '1 week', days: 7 },
  { id: '4w', label: '4 weeks', days: 28 },
  { id: '12w', label: '12 weeks', days: 84 },
  { id: '6m', label: '6 months', days: 182 },
  { id: '1y', label: '1 year', days: 364 },
];

const DAY = 86400000;
const time = (date) => Date.parse(date);
const numbers = (values) => values.filter((v) => typeof v === 'number');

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

export function jobStats(attempts) {
  const done = finished(attempts);
  return {
    median: median(done.map((a) => a.durationSeconds)),
    p90: percentile(done.map((a) => a.durationSeconds), 90),
    wait: median(done.map((a) => a.queuedSeconds)),
    runs: done.length,
    reruns: done.filter((a) => a.attempt > 1).length,
    successRate: done.length ? (done.filter((a) => a.conclusion === 'success').length / done.length) * 100 : null,
  };
}

export function dailyStats(attempts) {
  const days = new Map();
  for (const a of finished(attempts)) days.set(a.date, [...(days.get(a.date) ?? []), a]);
  return [...days.entries()]
    .sort(([a], [b]) => time(a) - time(b))
    .map(([date, list]) => ({
      date,
      median: median(list.map((a) => a.durationSeconds)),
      p90: percentile(list.map((a) => a.durationSeconds), 90),
      runs: list.length,
      failed: list.filter((a) => a.conclusion !== 'success').length,
    }));
}
