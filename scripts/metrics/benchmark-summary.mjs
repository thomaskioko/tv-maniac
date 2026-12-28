import { readFileSync } from 'node:fs';
import { baselineProfilesModel } from '../../site/assets/models.js';

const file = JSON.parse(readFileSync(process.argv[2], 'utf8'));
const trial = { 'profile-apks': 'bothApks', 'profile-device': 'profiles' }[process.env.PROFILE_MODE] ?? 'benchmarkApk';
const jobs = file.jobs.filter((job) => job.scope === trial);
const groups = baselineProfilesModel({ ...file, jobs }, Infinity);
const title = { bothApks: 'App and benchmark APKs', profiles: 'Device profiles', benchmarkApk: 'Standalone benchmark APK' };
console.log(`## ${title[trial]}\n`);
console.log('Times are in seconds. Savings compare build steps. A positive value means Bazel finished sooner.\n');
console.log('| Attempt | Cache | Gradle | Bazel | Saved |');
console.log('| --- | --- | --- | --- | --- |');
for (const { attempts } of groups) {
  for (const { attempt, rows, reason, buildSaved } of attempts) {
    const time = (tool) => rows.find((row) => row.tool === tool)?.buildSeconds ?? '—';
    const cache = rows.find((row) => row.inputs.cache)?.inputs.cache ?? '—';
    console.log(`| ${attempt} | ${cache} | ${time('gradle')} | ${time('bazel')} | ${reason ?? buildSaved} |`);
  }
}
if (!groups.length) console.log('\nNo benchmark job has completed yet.');
if (jobs.length) {
  if (trial === 'bothApks') {
    console.log('\nThe repeat uses the same checkout with unchanged inputs. The emulator is excluded.\n');
  } else if (trial === 'profiles') {
    console.log('\nJob time includes installation metadata and device setup. Build time covers both APKs only.\n');
  } else {
    console.log('\nJob times include any cache transfers. The app and emulator are excluded.\n');
  }
  for (const { inputs, attempt } of jobs.filter((job) => job.tool === 'gradle' && job.inputs.cacheRun)) {
    console.log(`Attempt ${attempt} used run ${inputs.cacheRun}, attempt ${inputs.cacheAttempt}, commit \`${inputs.cacheCommit}\`.\n`);
  }
  console.log('| Attempt | Tool | Preparation job | Upload | Restore | Measured job | Build details |');
  console.log('| --- | --- | --- | --- | --- | --- | --- |');
  for (const job of jobs) {
    const v = job.values;
    const details = job.tool === 'bazel'
      ? [`Analysis ${v.analysisSeconds ?? '—'}s`, `execution ${v.executionSeconds ?? '—'}s`, `critical path ${v.criticalPathSeconds ?? '—'}s`,
        `${v.actions ?? '—'} actions ran`, `${v.actionCacheHits ?? '—'} action hits`, `${v.cacheHits ?? '—'} disk hits`]
      : [`${v.gradleTasks ?? '—'} tasks`, `${v.gradleFromCache ?? '—'} from cache`];
    if (trial !== 'benchmarkApk') {
      details.push(`app ${v.appBytes ?? '—'} bytes`, `benchmark ${v.apkBytes ?? '—'} bytes`);
      if (trial === 'bothApks') details.push(`repeat ${job.repeatSeconds ?? '—'}s`);
      if (trial === 'profiles') {
        details.push(`installation metadata ${job.installMetadataSeconds ?? '—'}s`, `generation ${job.generationSeconds ?? '—'}s`, `baseline ${v.baselineRules ?? '—'}`,
          `startup ${v.startupRules ?? '—'}`, `missing ${v.missingRules ?? '—'}`, `added ${v.extraRules ?? '—'}`);
      }
    }
    const result = job.failedStep ? `${job.status} at ${job.failedStep}` : details.join(', ');
    const cells = [job.attempt, `[${job.tool}](${job.url})`, job.seedJobSeconds, job.saveSeconds, job.restoreSeconds, job.jobSeconds, result];
    console.log(`| ${cells.map((value) => value ?? '—').join(' | ')} |`);
  }
}
