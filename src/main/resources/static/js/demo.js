// The two English pages share an interface. Only en.html uses server-backed
// sessions, saved progress and the public ranking.
(() => {
  const engine = window.EscapeEngine;
  const online = document.documentElement.dataset.backend === 'spring';
  const get = id => document.getElementById(id);
  const panel = get('actions');
  const heading = get('heading');
  const stages = ['chapter1', 'chapter2', 'interlude', 'chapter3'];
  const names = ['Chapter 01', 'Chapter 02', 'Interlude', 'Chapter 03'];

  function element(tag, text, className) {
    const el = document.createElement(tag);
    el.textContent = text;
    if (className) el.className = className;
    return el;
  }

  function fail() {
    heading.textContent = 'The story couldn’t load';
    get('story').textContent = online
      ? 'Check that the game server is running, then return home to try again.'
      : 'Open demo.html through a local web server and restart the game.';
    get('stage').textContent = 'Story unavailable';
    document.body.classList.add('quiet');
    panel.replaceChildren();
  }

  function button(text, action, className = 'choice') {
    const btn = element('button', text, className);
    btn.addEventListener('click', async () => {
      if (document.body.hasAttribute('aria-busy')) return;
      btn.disabled = true;
      document.body.setAttribute('aria-busy', 'true');
      try {
        await action();
      } catch {
        fail();
      } finally {
        document.body.removeAttribute('aria-busy');
      }
    });
    return btn;
  }

  function draw(title, text, picture, stage) {
    document.querySelector('.witness')?.remove();
    panel.replaceChildren();
    panel.classList.remove('puzzle');
    document.body.classList.remove('puzzle-open');
    get('stage').textContent = names[stage] || 'Your ending';
    document.querySelectorAll('.meter i').forEach((mark, i) => {
      mark.classList.toggle('past', i <= stage);
    });
    heading.textContent = title;
    get('story').textContent = text;
    // Frame the illustration above its Portuguese caption.
    get('art').src = picture + '#svgView(viewBox(0,0,800,182))';
    get('score').textContent = 'Support score  ' + engine.getTotalScore() + ' / 9';
    heading.focus({ preventScroll: true });
    window.scrollTo(0, 0);
  }

  function present(scene) {
    engine.setCurrentScene(scene);
    const stage = stages.indexOf(scene.chapterId);
    const variant = scene.textVariants?.[engine.getEvidenceQuality()];
    draw(scene.chapterTitle, variant || scene.text, scene.image, stage);
    if (scene.type === 'puzzle') {
      const submitted = engine.getEvidenceQuality();
      if (submitted) return showOutcome(scene, submitted);
      puzzle(scene);
    } else {
      offerChoices(scene);
    }
  }

  function offerChoices(scene) {
    const multiple = scene.choices.length > 1;
    panel.append(element('h2', multiple ? 'What do you do?' : 'What happens next?'));
    scene.choices.forEach((choice, i) => {
      const btn = button(choice.text, async () => {
        await engine.registerEvent(scene.id, choice.value);
        if (choice.next === 'GAME_END') return finish();
        present(engine.getScene(choice.next));
      }, multiple ? 'choice' : 'primary');
      if (multiple) {
        const code = element('span', 'ABCD'[i], 'choice-code');
        code.setAttribute('aria-hidden', 'true');
        btn.prepend(code);
      }
      panel.append(btn);
    });
  }

  function showOutcome(scene, quality) {
    draw('Inside the office', scene.outcomes[quality].text, scene.image, 2);
    offerChoices(scene);
  }

  function puzzle(scene) {
    document.body.classList.add('puzzle-open');
    panel.classList.add('puzzle');
    const selected = new Set();
    const options = engine.getPuzzleOptions(scene);
    const list = element('div', '');
    list.style.display = 'contents';
    const submit = button(scene.submitLabel, async () => {
      const quality = await engine.submitPuzzle(scene, options, [...selected]);
      showOutcome(scene, quality);
    }, 'primary');

    function sync() {
      const canDocument = options.some(item => item.valid);
      submit.disabled = !selected.size && canDocument;
      submit.textContent = !selected.size && !canDocument
        ? 'Enter without documents' : scene.submitLabel;
    }

    function add(item) {
      const label = element('label', item.text);
      const box = document.createElement('input');
      box.type = 'checkbox';
      box.value = item.id;
      box.addEventListener('change', () => {
        if (box.checked) selected.add(item.id);
        else selected.delete(item.id);
        sync();
      });
      label.prepend(box);
      list.append(label);
    }
    options.forEach(add);
    panel.append(element('h2', 'What will you take inside?'), list, submit);
    sync();

    const witness = element('aside', '', 'witness');
    const prompt = element('p', scene.companion.intro);
    prompt.setAttribute('role', 'status');
    if (['GAVE', 'REFUSED'].includes(engine.getCompanionState())) {
      prompt.textContent = scene.companion.responses.already;
      witness.append(element('div', 'Rita', 'eyebrow'), prompt);
      get('story').after(witness);
      return;
    }
    const buttons = element('div', '');
    witness.append(element('div', 'Talk to Rita', 'eyebrow'), prompt, buttons);
    for (const approach of scene.companion.approaches) {
      buttons.append(button(approach.label, async () => {
        const result = await engine.askCompanion(scene, approach.id);
        prompt.textContent = result.texto;
        if (result.terminado) buttons.remove();
        if (result.entregou) {
          const item = scene.companion.evidence;
          options.push(item);
          add(item);
          sync();
        }
      }, 'reply'));
    }
    get('story').after(witness);
  }

  async function finish() {
    const result = await engine.finishSession();
    const endings = {
      POSITIVE: ['Taking a stand', 'You spoke up for Pedro. In this story, other people took their cue from you. Which choice made it easier for someone else to help?'],
      NEUTRAL: ['Finding your voice', 'Pedro had support at some moments and needed more at others. Which decision would you revisit?'],
      NEGATIVE: ['Looking back', 'Pedro faced much of this alone. Who could you have asked for help if stepping in felt unsafe?'],
    };
    const notes = {
      FORTE: 'You picked out the records someone could check and left out the guesses.',
      FRACA: 'Some of your records helped. Look again for dates, names and first-hand accounts.',
      NENHUMA: 'The file had no documents to check. You can still tell a trusted adult what you saw.',
    };
    draw(...endings[result.finalReached], 'img/support.svg', 4);
    panel.append(
      element('h2', 'Your evidence file'),
      element('p', notes[engine.getEvidenceQuality()]),
      element('p', 'The score reflects this game’s rules. The safest response depends on the situation.', 'hint'),
      button('Play again', online ? home : () => start(), 'primary')
    );
    if (online) await ranking();
  }

  async function ranking() {
    try {
      const entries = await engine.fetchRanking(10);
      const list = element('ol', '', 'ranking');
      for (const entry of entries) {
        const name = entry.nickname === 'Anónimo' ? 'Anonymous' : entry.nickname;
        list.append(element('li', name + ' · ' + entry.safeSupportScore + ' / 9'));
      }
      panel.append(element('h2', 'Top scores'), list);
    } catch {
      panel.append(element('p', 'The ranking is unavailable.', 'hint'));
    }
  }

  async function home() {
    const saved = engine.hasSavedProgress() ? await engine.resumeSession() : null;
    draw('A bystander’s choices',
      'Walk through three moments in Pedro’s school week. What can you do when someone is being bullied?',
      'img/corridor.svg', -1);
    get('stage').textContent = 'EscapeKind';
    get('score').textContent = '';
    if (saved) panel.append(button('Resume your game', () => present(saved), 'primary'));
    const nickname = element('input', '', 'nickname');
    nickname.id = 'nickname';
    nickname.type = 'text';
    nickname.placeholder = 'Anonymous';
    nickname.autocomplete = 'off';
    nickname.maxLength = 20;
    nickname.setAttribute('aria-describedby', 'privacy');
    const label = element('label', 'Nickname (optional)', 'nickname-label');
    label.htmlFor = nickname.id;
    const notice = element('p', 'The server records your choices. Your nickname and score appear in the public ranking. Use a made-up name or leave this blank.', 'hint');
    notice.id = 'privacy';
    const launch = button(saved ? 'Start over and replace this save' : 'Start the story',
      () => start(nickname.value.trim() || null), saved ? 'choice' : 'primary');
    nickname.addEventListener('keydown', event => {
      if (event.key === 'Enter' && !event.isComposing) launch.click();
    });
    panel.append(label, nickname, notice, launch);
  }

  async function start(nickname = null) {
    await engine.startSession(nickname);
    present(engine.getScene(engine.getFirstScene().id));
  }

  for (const [id, mode] of [['quiet', 'quiet'], ['text-size', 'large']]) {
    get(id).addEventListener('click', () => {
      const on = document.documentElement.classList.toggle(mode);
      get(id).setAttribute('aria-pressed', String(on));
    });
  }
  if (!engine || !window.EscapeEnglish) return fail();
  engine.loadNarrative().then(online ? home : () => start()).catch(fail);
})();
