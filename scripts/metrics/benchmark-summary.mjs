import { readFileSync } from 'node:fs';
import { baselineProfilesModel } from '../../site/assets/models.js';

const file = JSON.parse(readFileSync(process.argv[2], 'utf8'));
const jobs = file.jobs.filter((job) => job.scope === 'benchmarkApk');
const groups = baselineProfilesModel({ ...file, jobs }, Infinity);
console.log('## Standalone benchmark APK\n');
console.log('The app build and the emulator are excluded. Positive savings mean Bazel finished sooner.\n');
console.log('| Attempt | Gradle (s) | Bazel (s) | Saved (s) |');
console.log('| --- | --- | --- | --- |');
for (const { attempts } of groups) {
  for (const { attempt, rows, reason, saved } of attempts) {
    const time = (tool) => rows.find((row) => row.tool === tool)?.buildSeconds ?? '—';
    console.log(`| ${attempt} | ${time('gradle')} | ${time('bazel')} | ${reason ?? saved} |`);
  }
}
if (!groups.length) console.log('\nNo benchmark job has completed yet.');
