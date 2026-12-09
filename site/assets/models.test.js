import test from 'node:test';
import assert from 'node:assert/strict';
import { visibleMenu, ciModel, sizeModel, overviewModel } from './models.js';

const attempt = (date, runId, durationSeconds, conclusion = 'success') => ({
  date,
  runId,
  attempt: 1,
  conclusion,
  startedAt: `${date}T10:00:00Z`,
  completedAt: `${date}T10:10:00Z`,
  queuedSeconds: 10,
  durationSeconds,
});

const ci = {
  generated: '2026-12-08T10:00:00Z',
  jobs: [
    { name: 'removed-job', attempts: [attempt('2026-11-30', 1, 100)] },
    { name: 'lint', attempts: [attempt('2026-10-01', 1, 100), attempt('2026-12-08', 2, 200)] },
    { name: 'spotless', attempts: [attempt('2026-12-08', 2, 60, 'failure')] },
  ],
};

const points = (values, name) =>
  values.map((value, i) => ({ date: `2026-12-0${i + 1}`, commit: `c${i}`, value }));

const size = {
  generated: '2026-12-08T10:00:00Z',
  series: {
    'size/ios-framework.json': {
      'section/__text': points([100e6, 110e6]),
      'section/__data': points([10e6, 10e6]),
      'bridge/symbols': points([1000, 1100]),
    },
    'size/ios-modules.json': {
      'module/presenter/discover': points([4e6, 5e6]),
      'module/unattributed': points([6e6, 6e6]),
    },
  },
};

test('should hide Play vitals and Stability given no preview flag', () => {
  const labels = visibleMenu(false).map((item) => item.label);
  assert.deepEqual(labels.filter(Boolean), ['Overview', 'App size', 'CI']);
});

test('should show Play vitals and Stability given the preview flag', () => {
  const labels = visibleMenu(true).map((item) => item.label);
  assert.ok(labels.includes('Play vitals'));
  assert.ok(labels.includes('Stability'));
});

test('should list only the jobs of the latest run given a ci file with a removed job', () => {
  const model = ciModel(ci, 84, null);
  assert.deepEqual(model.rows.map((row) => row.name).sort(), ['lint', 'spotless']);
});

test('should chart the job with the longest median given no selection', () => {
  assert.equal(ciModel(ci, 84, null).selected, 'lint');
  assert.equal(ciModel(ci, 84, 'spotless').selected, 'spotless');
});

test('should measure each job over the range given a 4 week range', () => {
  const lint = ciModel(ci, 28, null).rows.find((row) => row.name === 'lint');
  assert.equal(lint.runs, 1);
  assert.equal(lint.median, 200);
  assert.equal(ciModel(ci, 84, null).rows.find((row) => row.name === 'lint').runs, 2);
});

test('should give an empty model given a ci file with no jobs', () => {
  const model = ciModel({ generated: '2026-12-08T10:00:00Z', jobs: [] }, 84, null);
  assert.deepEqual(model.rows, []);
  assert.equal(model.selected, null);
});

test('should sum the sections into the framework size given a size file', () => {
  const model = sizeModel(size, 84);
  assert.equal(model.chart.at(-1).total, 120e6);
  assert.equal(model.chart.at(-1).text, 110e6);
});

test('should rank modules by size with their share given a size file', () => {
  const rows = sizeModel(size, 84).modules;
  assert.deepEqual(rows.map((row) => row.name), ['unattributed', 'presenter/discover']);
  assert.equal(rows[1].share, 5 / 11);
});

test('should name the largest attributed module given a size file', () => {
  const tile = sizeModel(size, 84).tiles.at(-1);
  assert.equal(tile.value, 'presenter/discover');
});

test('should list a worse number on the overview given a size that grew by 5 percent or more', () => {
  const model = overviewModel({ overview: { generated: size.generated }, size, ci }, 84);
  assert.ok(model.attention.some((row) => row.label === 'iOS framework'));
});
