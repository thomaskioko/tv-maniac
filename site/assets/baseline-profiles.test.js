import test from 'node:test';
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { baselineProfilesModel, PAGES } from './models.js';

const inputs = { cache: 'cold', device: 'pixel6Api34', image: 'ubuntu-24.04', jdk: '21', kotlin: '2.5', sdk: '37' };
const gradle = {
  date: '2026-12-27', scope: 'profiles', tool: 'gradle', event: 'schedule', branch: 'main',
  headSha: 'abc', attempt: 1, runId: 12, jobId: 1, status: 'success', labels: ['ubuntu-latest'], inputs,
  buildSeconds: 100, generationSeconds: 200, throughCheckSeconds: 305,
};
const bazel = { ...gradle, tool: 'bazel', jobId: 2, buildSeconds: 80, throughCheckSeconds: 333 };
const groups = (...jobs) => baselineProfilesModel({ generated: '2026-12-27', jobs }, 7);

function summary(t, mode, jobs) {
  const dir = mkdtempSync(join(tmpdir(), 'profile-summary-'));
  t.after(() => rmSync(dir, { recursive: true }));
  const file = join(dir, 'profiles.json');
  writeFileSync(file, JSON.stringify({ generated: gradle.date, jobs }));
  const script = fileURLToPath(new URL('../../scripts/metrics/benchmark-summary.mjs', import.meta.url));
  return execFileSync(process.execPath, [script, file], {
    encoding: 'utf8', env: { ...process.env, PROFILE_MODE: mode },
  });
}

test('should show both APK sizes and repeats even when one build stops', (t) => {
  const pair = [gradle, bazel].map((job) => ({
    ...job, scope: 'bothApks', repeatSeconds: 5, values: { appBytes: 1000, apkBytes: 500 },
  }));
  const report = summary(t, 'profile-apks', pair);
  assert.equal(report.match(/app 1000 bytes, benchmark 500 bytes, repeat 5s/g).length, 2);
  assert.match(report, /100 \| 80 \| 20/);
  const stopped = { ...pair[1], status: 'failure', failedStep: 'Build app and benchmark', buildSeconds: null, repeatSeconds: null, inputs: {}, values: {} };
  const partial = summary(t, 'profile-apks', [pair[0], stopped]);
  assert.match(partial, /100 \| — \| Build incomplete/);
  assert.match(partial, /failure at Build app and benchmark/);
});

test('should compare only build times in the build column of a device run', (t) => {
  const report = summary(t, 'profile-device', [gradle, bazel].map((job) => ({
    ...job, installMetadataSeconds: 12, values: { baselineRules: 100, startupRules: 77 },
  })));
  assert.match(report, /100 \| 80 \| 20/);
  assert.match(report, /installation metadata 12s, generation 200s, baseline 100, startup 77/);
});

test('should load Gradle durations before the first Bazel profile job', () => {
  assert.ok(PAGES.bazel.files.includes('baseline-profiles.json'));
  const [group] = groups(gradle);
  assert.deepEqual(group.summaries, []);
  assert.equal(group.attempts[0].reason, 'Gradle only');
  assert.equal(group.attempts[0].rows[0].buildSeconds, 100);
});

test('should keep valid profile pairs given a later publication failure', () => {
  const [group] = groups(bazel, { ...gradle, status: 'failure', openPr: 'failure' });
  assert.equal(group.publicationFailures, 1);
  assert.equal(group.firstFailures, 0);
  assert.equal(group.attempts[0].buildSaved, 20);
  assert.equal(group.attempts[0].saved, -28);
  assert.deepEqual(group.summaries, [{ cache: 'cold', pairs: 1, median: -28, p90: null }]);
});

test('should reject pairs with unrelated jobs, stale inputs, or incomplete validation', () => {
  for (const change of [
    { runId: 99 }, { attempt: 2 }, { scope: 'benchmarkApk' }, { headSha: 'other' },
    { event: 'workflow_dispatch' }, { branch: 'topic' },
    { labels: ['macos-26'] }, { inputs: {} }, { throughCheckSeconds: null, profileCheck: 'failure' },
    ...Object.keys(inputs).map((key) => ({ inputs: { ...inputs, [key]: 'other' } })),
  ]) {
    assert.ok(groups(gradle, { ...bazel, ...change }).every((group) => !group.summaries.length));
  }
  assert.deepEqual(groups(gradle, bazel, { ...bazel, jobId: 3 })[0].summaries, []);
  assert.deepEqual(groups({ ...gradle, inputs: {} }, { ...bazel, inputs: {} })[0].summaries, []);
});

test('should count the earliest valid pair once given duplicate attempts and reruns', () => {
  const [group] = groups({ ...gradle, attempt: 2, jobId: 3 }, { ...bazel, attempt: 2, jobId: 4, throughCheckSeconds: 30 }, gradle, bazel, bazel);
  assert.equal(group.retries, 1);
  assert.equal(group.attempts[0].reason, 'Already counted');
  assert.deepEqual(group.summaries, [{ cache: 'cold', pairs: 1, median: -28, p90: null }]);
});

test('should keep manual trials and APK scopes separate from the scheduled run', () => {
  const apk = { scope: 'benchmarkApk', event: 'workflow_dispatch', branch: 'trial', runId: 88, inputs: { ...inputs, device: undefined } };
  const [manual, scheduled] = groups(gradle, bazel, { ...gradle, ...apk, jobId: 3 }, { ...bazel, ...apk, jobId: 4 });
  assert.match(manual.title, /Manual · trial/);
  assert.equal(manual.summaries[0].median, 20);
  assert.equal(scheduled.summaries[0].median, -28);
});

test('should show timeouts and retry failures without carrying old durations into range', () => {
  assert.deepEqual(groups({ ...gradle, date: '2026-12-01' }), []);
  const [group] = groups({ ...gradle, status: 'timed_out', throughCheckSeconds: null }, bazel);
  assert.equal(group.timeouts, 1);
  assert.equal(group.firstFailures, 1);
  assert.deepEqual(group.summaries, []);
});

test('should use the retry given a failed initial check and a later failed merge', () => {
  const [group] = groups(
    { ...gradle, status: 'failure', profileCheck: 'failure', throughCheckSeconds: null }, bazel,
    { ...gradle, attempt: 2, jobId: 3, status: 'failure', mergePr: 'failure' }, { ...bazel, attempt: 2, jobId: 4 },
  );
  assert.equal(group.publicationFailures, 1);
  assert.equal(group.firstFailures, 1);
  assert.equal(group.retries, 1);
  assert.equal(group.attempts[0].saved, -28);
});

test('should show P90 for ten paired runs with the same cache policy', () => {
  const rows = Array.from({ length: 11 }, (_, i) => [gradle, bazel].map((job) => ({
    ...job, runId: i, jobId: 2 * i + job.jobId, inputs: { ...inputs, cache: i === 0 ? 'warm' : 'cold' },
    throughCheckSeconds: job.tool === 'gradle' ? 333 + i : 333,
  })));
  const [group] = groups(...rows.flat());
  assert.deepEqual(group.summaries, [
    { cache: 'cold', pairs: 10, median: 5.5, p90: 9 },
    { cache: 'warm', pairs: 1, median: 0, p90: null },
  ]);
});

test('should separate restored benchmark builds and reject missing restore steps', () => {
  const cold = [gradle, bazel].map((row) => ({ ...row, scope: 'benchmarkApk', event: 'workflow_dispatch' }));
  const restored = cold.map((row) => ({
    ...row, runId: 13, jobId: row.jobId + 2, restoreSeconds: 0, inputs: { ...inputs, cache: 'restored' },
  }));
  assert.equal(groups(...cold, ...restored)[0].summaries.length, 2);
  assert.equal(groups(restored[0], { ...restored[1], restoreSeconds: null })[0].attempts[0].reason, 'Cache state mismatch');
});

test('should pair previous outputs only when both tools restored the same run and attempt', () => {
  const origin = { ...inputs, cache: 'previous', cacheRun: '123', cacheAttempt: 2, cacheCommit: 'before' };
  const [g, b] = [gradle, bazel].map((row) => ({ ...row, inputs: origin, scope: 'benchmarkApk', restoreSeconds: 4 }));
  assert.equal(groups(g, b)[0].summaries[0].cache, 'previous');
  for (const change of [{ cacheRun: null }, { cacheAttempt: 1 }, { cacheCommit: 'elsewhere' }]) {
    assert.deepEqual(groups(g, { ...b, inputs: { ...origin, ...change } })[0].summaries, []);
  }
  const store = [g, b].map((row) => ({ ...row, inputs: { ...inputs, cache: 'store' }, restoreSeconds: null }));
  assert.equal(groups(...store)[0].attempts[0].reason, 'Cache state mismatch');
  assert.equal(groups(...store.map((row) => ({ ...row, saveSeconds: 2 })))[0].summaries[0].cache, 'store');
});
