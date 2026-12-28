import { readFileSync } from 'node:fs';
import { baselineProfilesModel } from '../../site/assets/models.js';

const file = JSON.parse(readFileSync(process.argv[2], 'utf8'));
const jobs = file.jobs.filter((job) => job.scope === 'benchmarkApk');
const groups = baselineProfilesModel({ ...file, jobs }, Infinity);
console.log('## Standalone benchmark APK\n');
console.log('Times are in seconds. Savings compare build steps. A positive value means Bazel finished sooner.\n');
console.log('| Attempt | Cache | Gradle | Bazel | Saved |');
console.log('| --- | --- | --- | --- | --- |');
for (const { attempts } of groups) {
  for (const { attempt, rows, reason, saved } of attempts) {
    const time = (tool) => rows.find((row) => row.tool === tool)?.buildSeconds ?? '—';
    const cache = rows.find((row) => row.inputs.cache)?.inputs.cache ?? '—';
    console.log(`| ${attempt} | ${cache} | ${time('gradle')} | ${time('bazel')} | ${reason ?? saved} |`);
  }
}
if (!groups.length) console.log('\nNo benchmark job has completed yet.');
if (jobs.length) {
  console.log('\nJob times include any cache transfers. The app and emulator are excluded.\n');
  for (const { inputs, attempt } of jobs.filter((job) => job.tool === 'gradle' && job.inputs.cacheRun)) {
    console.log(`Attempt ${attempt} used run ${inputs.cacheRun}, attempt ${inputs.cacheAttempt}, commit \`${inputs.cacheCommit}\`.\n`);
  }
  console.log('| Attempt | Tool | Preparation job | Upload | Restore | Measured job | Build details |');
  console.log('| --- | --- | --- | --- | --- | --- | --- |');
  for (const job of jobs) {
    const v = job.values;
    const details = job.tool === 'bazel'
      ? [`Analysis ${v.analysisSeconds ?? '—'}s`, `execution ${v.executionSeconds ?? '—'}s`, `critical path ${v.criticalPathSeconds ?? '—'}s`,
        `${v.actions ?? '—'} actions ran`, `${v.actionCacheHits ?? '—'} action hits`, `${v.cacheHits ?? '—'} disk hits`].join(', ')
      : `${v.gradleTasks ?? '—'} tasks, ${v.gradleFromCache ?? '—'} from cache`;
    const cells = [job.attempt, `[${job.tool}](${job.url})`, job.seedJobSeconds, job.saveSeconds, job.restoreSeconds, job.jobSeconds, details];
    console.log(`| ${cells.map((value) => value ?? '—').join(' | ')} |`);
  }
}
