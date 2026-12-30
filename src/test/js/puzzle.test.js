'use strict';

const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { test } = require('node:test');
const { runInNewContext } = require('node:vm');

const assets = join(__dirname, '../../main/resources/static');
const engine = readFileSync(join(assets, 'js/engine.js'), 'utf8');
const narrative = readFileSync(join(assets, 'narrative.json'), 'utf8');

// Only the browser storage and HTTP boundary are simulated. Every test runs
// the same window.EscapeEngine API as the game. No server or npm install.
async function openGame(storage = new Map()) {
  const window = {};
  const localStorage = {
    getItem: key => storage.get(key) ?? null,
    setItem: (key, value) => storage.set(key, value),
    removeItem: key => storage.delete(key),
  };
  const session = { sessionId: 'test', nickname: null, finalReached: 'IN_PROGRESS' };
  const ok = data => ({ ok: true, json: async () => data });
  async function fetch(url, { method = 'GET' } = {}) {
    switch (method + ' ' + url) {
      case 'GET /narrative.json': return ok(JSON.parse(narrative));
      case 'POST /api/sessions':
      case 'GET /api/sessions/test': return ok(session);
      case 'POST /api/events': return ok({ ...session, totalScore: 0 });
      default: throw new Error('Unexpected request to ' + url);
    }
  }
  runInNewContext(engine, { window, fetch, localStorage }, { filename: 'engine.js' });
  await window.EscapeEngine.loadNarrative();
  return window.EscapeEngine;
}

async function choose(game, ...values) {
  for (const value of values) {
    const scene = game.getCurrentScene();
    const choice = scene.choices.find(c => c.value === value);
    assert.ok(choice, scene.id + ' must offer ' + value);
    await game.registerEvent(scene.id, choice.value);
    game.setCurrentScene(game.getScene(choice.next));
  }
}

async function playToPuzzle(game, first, second) {
  await game.startSession();
  game.setCurrentScene(game.getFirstScene());
  await choose(game, first, 'CONTINUE', second, 'CONTINUE');
  const puzzle = game.getCurrentScene();
  assert.equal(puzzle.type, 'puzzle');
  return puzzle;
}

const actions = ['DEFEND', 'SUPPORT', 'REPORT', 'IGNORE'];
// Expected final state after each sequence, indexed by chapters with action.
// A second request cannot overturn a refusal or duplicate a contribution.
const conversations = [
  [['PRESSURE'],             ['REFUSED', 'REFUSED', 'OPEN']],
  [['REASSURE'],             ['REFUSED', 'OPEN',    'GAVE']],
  [['TOGETHER'],             ['REFUSED', 'GAVE',    'GAVE']],
  [['PRESSURE', 'TOGETHER'], ['REFUSED', 'REFUSED', 'GAVE']],
  [['REASSURE', 'TOGETHER'], ['REFUSED', 'GAVE',    'GAVE']],
];

test('only complete, uncontaminated evidence earns a strong dossier', async t => {
  const game = await openGame();
  let checked = 0;
  for (const first of actions) {
    for (const second of actions) {
      const active = [first, second].filter(a => a !== 'IGNORE').length;
      for (const [requests, outcomes] of conversations) {
        const route = [first, second, ...requests].join(' / ');
        const puzzle = await playToPuzzle(game, first, second);
        assert.equal(game.companionDisposition(puzzle), ['REFUSES', 'HESITANT', 'WILLING'][active], route);
        for (const request of requests) await game.askCompanion(puzzle, request);
        assert.equal(game.getCompanionState(), outcomes[active], route);

        const options = game.getPuzzleOptions(puzzle);
        const received = Number(outcomes[active] === 'GAVE');
        assert.equal(options.length, 6 + received, route);
        assert.equal(new Set(options.map(o => o.id)).size, options.length, route);
        assert.equal(options.filter(o => o.id === puzzle.companion.evidence.id).length, received, route);
        assert.equal(options.filter(o => o.valid).length, active + received, route);

        // A bit per option makes the oracle independent of the engine's
        // ID-based implementation and of the order of the shuffled evidence.
        const valid = options.reduce((mask, o, i) => o.valid ? mask | (1 << i) : mask, 0);
        for (let mask = 0; mask < 2 ** options.length; mask++) {
          const ids = options.filter((_, i) => mask & (1 << i)).map(o => o.id);
          const expected = !(mask & valid) ? 'NENHUMA' : mask === valid ? 'FORTE' : 'FRACA';
          const actual = await game.submitPuzzle(puzzle, options, ids);
          assert.equal(actual, expected, route + ' with [' + ids.join(', ') + ']');
          checked++;
        }
      }
    }
  }
  assert.equal(checked, 8192);
  t.diagnostic(checked + ' selections across 16 routes and 5 dialogue sequences');
});

test('a resumed refusal stays final even when the player offers help', async () => {
  const storage = new Map();
  const game = await openGame(storage);
  const puzzle = await playToPuzzle(game, 'REPORT', 'IGNORE');
  await game.askCompanion(puzzle, 'PRESSURE');

  const reloaded = await openGame(storage);
  const restored = await reloaded.resumeSession();
  assert.equal(restored.id, puzzle.id);
  await reloaded.askCompanion(restored, 'TOGETHER');
  assert.equal(reloaded.getCompanionState(), 'REFUSED');
  assert.equal(reloaded.getEvidence().length, 4);
});

test('revisiting the puzzle retains the contribution and the submitted result exactly once', async () => {
  const storage = new Map();
  const game = await openGame(storage);
  const puzzle = await playToPuzzle(game, 'IGNORE', 'SUPPORT');
  await game.askCompanion(puzzle, 'TOGETHER');
  const options = game.getPuzzleOptions(puzzle);
  const valid = options.filter(o => o.valid).map(o => o.id);
  await game.submitPuzzle(puzzle, options, valid);

  const reloaded = await openGame(storage);
  const restored = await reloaded.resumeSession();
  await reloaded.askCompanion(restored, 'TOGETHER');
  assert.equal(reloaded.getEvidenceQuality(), 'FORTE');
  assert.equal(reloaded.getEvidence().length, 5);
  assert.equal(reloaded.evaluatePuzzle(reloaded.getPuzzleOptions(restored), valid), 'FORTE');
});

test('the English demo can finish without a backend or saved session', async () => {
  const window = {};
  const calls = [];
  const record = key => calls.push(key);
  const localStorage = { getItem: record, setItem: record, removeItem: record };
  async function fetch(url) {
    record(url);
    return { ok: true, json: async () => JSON.parse(narrative) };
  }
  const adapter = readFileSync(join(assets, 'js/english.js'), 'utf8');
  runInNewContext(adapter, { window }, { filename: 'english.js' });
  runInNewContext(engine, { window, localStorage, fetch }, { filename: 'engine.js' });
  const game = window.EscapeEngine;
  await game.loadNarrative();
  assert.equal(game.getScene('c1_s1').chapterTitle, 'The school corridor');
  for (const chapter of JSON.parse(narrative).chapters) {
    for (const original of chapter.scenes) {
      const scene = game.getScene(original.id);
      assert.ok(scene.text && scene.text !== original.text, original.id);
      for (const [i, choice] of scene.choices.entries()) {
        assert.ok(choice.text && choice.text !== original.choices[i].text, original.id);
      }
    }
  }

  const puzzle = await playToPuzzle(game, 'DEFEND', 'SUPPORT');
  await game.askCompanion(puzzle, 'TOGETHER');
  const options = game.getPuzzleOptions(puzzle);
  const valid = options.filter(o => o.valid).map(o => o.id);
  assert.equal(await game.submitPuzzle(puzzle, options, valid), 'FORTE');
  await choose(game, 'CONTINUE', 'REPORT');
  const result = await game.finishSession();
  assert.equal(result.finalScore, 6);
  assert.equal(result.finalReached, 'NEUTRAL');
  assert.equal((await game.fetchRanking()).length, 0);
  assert.deepEqual(calls, ['/narrative.json']);
});
