import { readFileSync, existsSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { RANGES, highestRunId } from './series.js';
import { baselineProfilesModel } from './models.js';
import { PAGES, menuLinks, sizeModel, ciModel, bazelJobs, nightlyJobs, pairSummaryModel, bazelBuildDataModel, overviewModel, buildTimesModel, jobPairsModel, SCENARIOS, SCENARIO_GROUPS, benchmarksModel, metricModel, METRICS, STARTUP_TABS } from './models.js';

const here = dirname(fileURLToPath(import.meta.url));
const siteDir = join(here, '..');
const dataDir = process.argv[2] ?? join(siteDir, '..', 'build', 'metrics-site', 'data');
const problems = [];
const fail = (message) => problems.push(message);

const read = (name) => {
  const path = join(dataDir, name);
  if (!existsSync(path)) {
    fail(`${name} is missing in ${dataDir}`);
    return null;
  }
  try {
    return JSON.parse(readFileSync(path, 'utf8'));
  } catch (error) {
    fail(`${name} is not valid JSON: ${error.message}`);
    return null;
  }
};

const clean = (label, model) => {
  const text = JSON.stringify(model);
  for (const bad of ['NaN', 'undefined', 'Infinity']) if (text.includes(bad)) fail(`${label} has ${bad} in its model`);
};

const views = {
  overview: (files, days) => overviewModel(files, days),
  androidSize: (files, days) => sizeModel(files.size, days).android,
  iosSize: (files, days) => sizeModel(files.size, days),
  buildTimes: (files, days) => {
    for (const scenario of SCENARIOS) clean(`buildTimes ${scenario.id}`, buildTimesModel(files['build-times'], days, scenario.group, scenario.id));
    for (const group of SCENARIO_GROUPS) clean(`buildTimes ${group.id}`, buildTimesModel(files['build-times'], days, group.id, null));
    for (const pair of jobPairsModel(files, days)) clean(`buildTimes ${pair.id}`, pair);
    return buildTimesModel(files['build-times'], days, null, null);
  },
  benchmarks: (files, days) => {
    for (const tab of STARTUP_TABS) clean(`benchmarks ${tab.id}`, benchmarksModel(files.benchmarks, days, tab.id));
    return benchmarksModel(files.benchmarks, days);
  },
  metric: (files, days) => {
    for (const metric of METRICS) {
      for (const journey of metric.journeys ?? [null]) clean(`metric ${metric.id} ${journey?.id}`, metricModel(files.benchmarks, days, metric.id, journey?.id));
    }
    return metricModel(files.benchmarks, days, null, null);
  },
  ci: (files, days) => {
    const first = ciModel(files.ci, days, null);
    for (const row of first.rows) clean(`ci ${row.name}`, ciModel(files.ci, days, row.name));
    return first;
  },
  releases: (files, days) => {
    const first = ciModel(files.releases, days, null, { allJobs: true });
    for (const row of first.rows) clean(`releases ${row.name}`, ciModel(files.releases, days, row.name, { allJobs: true }));
    return first;
  },
  nightly: (files, days) => {
    const nightly = nightlyJobs(files.nightly);
    const first = ciModel(nightly, days, null, { allJobs: true });
    for (const row of first.rows) clean(`nightly ${row.name}`, ciModel(nightly, days, row.name, { allJobs: true }));
    return first;
  },
  bazel: (files, days) => {
    const bazel = bazelJobs(files.ci, files.nightly);
    const first = ciModel(bazel, days, null, { allJobs: true });
    for (const row of first.rows) clean(`bazel ${row.name}`, ciModel(bazel, days, row.name, { allJobs: true }));
    clean('bazel pairs', pairSummaryModel(files, days));
    clean('Android baseline profiles', baselineProfilesModel(files['baseline-profiles'], days));
    clean('bazel build data', bazelBuildDataModel(files['bazel-build-data'], files.size, days));
    return first;
  },
};

for (const [key, page] of Object.entries(PAGES)) {
  const htmlPath = join(siteDir, page.file);
  if (!existsSync(htmlPath)) {
    fail(`${page.file} is missing`);
    continue;
  }
  const html = readFileSync(htmlPath, 'utf8');
  if (!html.includes(`data-page="${key}"`)) fail(`${page.file} has no data-page="${key}"`);
  if (!html.includes('assets/app.js') || !html.includes('assets/style.css')) fail(`${page.file} does not load app.js and style.css`);

  const files = Object.fromEntries(page.files.map((name) => [name.replace('.json', ''), read(name)]));
  if (Object.values(files).some((file) => file === null)) continue;
  for (const range of RANGES) {
    try {
      clean(`${key} ${range.label}`, views[key](files, range.days));
    } catch (error) {
      fail(`${key} ${range.label}: ${error.stack}`);
    }
  }
}

const ci = read('ci.json');
if (ci) {
  const model = ciModel(ci, 364, null);
  const latest = new Set(model.rows.map((row) => row.name));
  const highest = highestRunId(ci);
  const stale = ci.jobs.filter((job) => !latest.has(job.name) && job.attempts.some((a) => a.runId === highest));
  if (stale.length) fail(`ci page drops jobs of the latest run: ${stale.map((j) => j.name).join(', ')}`);
}

const pageFiles = new Set(Object.values(PAGES).map((page) => page.file));
for (const href of menuLinks()) if (!pageFiles.has(href.split('#')[0])) fail(`the menu links to ${href}, which is no page`);

for (const file of ['app.js', 'series.js', 'models.js']) {
  try {
    execFileSync(process.execPath, ['--check', join(here, file)], { stdio: 'pipe' });
  } catch (error) {
    fail(`${file} does not parse: ${error.stderr}`);
  }
}

if (problems.length) {
  console.error(problems.map((p) => `- ${p}`).join('\n'));
  process.exit(1);
}
console.log(`check-pages: ${Object.keys(PAGES).length} pages load their data from ${dataDir}`);
