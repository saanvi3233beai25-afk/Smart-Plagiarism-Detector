const $ = id => document.getElementById(id);

// Text from users is always added with textContent / text nodes, never innerHTML
function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children);
  return node;
}

function say(text, isError = false) {
  $('message').textContent = text;
  $('message').className = isError ? 'error' : '';
}

async function api(path, params) {
  const response = await fetch(path, params ? { method: 'POST', body: new URLSearchParams(params) } : {});
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || 'Request failed');
  return data;
}

/* ---------- documents ---------- */
function addDoc(name = '', text = '') {
  const card = el('div', { className: 'doc' });
  const nameBox = el('input', { value: name || `Document ${$('docs').children.length + 1}`, ariaLabel: 'Document name' });
  const remove = el('button', { className: 'danger', textContent: 'Remove', type: 'button' });
  remove.onclick = () => card.remove();
  const area = el('textarea', { value: text, placeholder: 'Paste text here', ariaLabel: 'Document text' });
  const picker = el('input', { type: 'file', accept: '.txt', ariaLabel: 'Load a .txt file into this box' });
  picker.onchange = async () => {
    const file = picker.files[0];
    if (file) await fillDoc(card, file);
    picker.value = '';
  };
  card.append(el('div', { className: 'row' }, nameBox, remove), area, picker);
  $('docs').append(card);
  return card;
}

async function fillDoc(card, file) {
  if (!file.name.toLowerCase().endsWith('.txt')) return say(`Not a TXT file: ${file.name}`, true);
  card.querySelector('input').value = file.name;
  card.querySelector('textarea').value = await file.text();
  say(`${file.name} loaded.`);
}

async function addFiles(fileList) {
  // Copy first: the browser empties this list when the input is reset
  for (const file of [...fileList]) {
    if (!file.name.toLowerCase().endsWith('.txt')) {
      say(`Not a TXT file: ${file.name}`, true);
      continue;
    }
    // Use the first empty box, add a new box only when none is empty
    const empty = [...$('docs').children].find(c => !c.querySelector('textarea').value.trim());
    await fillDoc(empty || addDoc(), file);
  }
}

function loadExample() {
  $('docs').textContent = '';
  addDoc('essay-1.txt', 'Artificial intelligence is transforming the way people live and work. Machine learning algorithms can analyze large amounts of data and find hidden patterns.');
  addDoc('essay-2.txt', 'Artificial intelligence is changing the way people live and work today. Machine learning algorithms can analyze large amounts of data to discover useful patterns.');
  addDoc('travel.txt', 'The Himalayas stretch across five countries and contain the highest peaks on Earth.');
}

/* ---------- highlighting ---------- */
function highlight(text, phrases, common, stopWords) {
  // Same cleaning as Java: lowercase, apostrophes removed, stop words skipped
  const words = [...text.matchAll(/[\p{L}\p{N}'’]+/gu)]
    .map(m => ({ word: m[0].toLowerCase().replace(/['’]/g, ''), start: m.index, end: m.index + m[0].length }))
    .filter(w => w.word && !stopWords.has(w.word));
  const ranges = [];
  for (const phrase of phrases) {
    const parts = phrase.split(' ');
    for (let i = 0; i + parts.length <= words.length; i++) {
      if (parts.every((p, k) => words[i + k].word === p)) {
        ranges.push([words[i].start, words[i + parts.length - 1].end]);
      }
    }
  }
  // Common words outside a phrase are underlined
  const single = new Set(common);
  for (const w of words) {
    if (single.has(w.word) && !ranges.some(([start, end]) => w.start >= start && w.end <= end)) {
      ranges.push([w.start, w.end, 'u']);
    }
  }
  ranges.sort((a, b) => a[0] - b[0]);
  const box = el('div', { className: 'text' });
  let done = 0;
  for (const [start, end, tag = 'mark'] of ranges) {
    if (end <= done) continue;
    const from = Math.max(start, done);
    box.append(text.slice(done, from), el(tag, { textContent: text.slice(from, end) }));
    done = end;
  }
  box.append(text.slice(done));
  return box;
}

function showResults(data, texts) {
  const stopWords = new Set(data.stopWords);
  const list = items => items.length ? items.join(', ') : '(none)';
  $('pairs').textContent = '';
  for (const r of data.results) {
    const column = name => el('div', {}, el('h4', { textContent: name }),
      highlight(texts.get(name), r.phrases, r.common, stopWords));
    $('pairs').append(el('article', { className: 'pair' },
      el('h3', { textContent: `${r.a} vs ${r.b}` }),
      el('p', { className: 'score', textContent: `${r.percent.toFixed(1)}%` }),
      el('meter', { min: 0, max: 100, low: 20, high: 50, optimum: 0, value: r.percent }),
      el('p', { textContent: `${r.level} similarity. ${r.phrases.length} matching phrases, ${r.common.length} common words.` }),
      el('p', { className: 'muted' }, el('mark', { textContent: 'Highlight' }), ' = matching phrase, ',
        el('u', { textContent: 'underline' }), ' = common word'),
      el('div', { className: 'texts' }, column(r.a), column(r.b)),
      el('details', {}, el('summary', { textContent: 'Words and calculation' }),
        el('p', { textContent: `Common: ${list(r.common)}` }),
        el('p', { textContent: `Only in ${r.a}: ${list(r.onlyA)}` }),
        el('p', { textContent: `Only in ${r.b}: ${list(r.onlyB)}` }),
        el('pre', { textContent: r.explanation }))));
  }
  $('results').hidden = false;
  $('results').scrollIntoView({ behavior: 'smooth' });
}

async function compare() {
  const docs = [...$('docs').children].map(c => [c.querySelector('input').value.trim(), c.querySelector('textarea').value]);
  if (docs.length < 2) return say('Kam se kam do documents chahiye.', true);
  if (docs.some(([name, text]) => !name || !text.trim())) return say('Har document ka naam aur text bharo.', true);
  const texts = new Map(docs);
  if (texts.size !== docs.length) return say('Har document ka naam alag rakho.', true);
  $('compare').disabled = true;
  say('Comparing...');
  try {
    const data = await api('/api/compare', docs.flatMap(([n, t]) => [['name', n], ['text', t]]));
    showResults(data, texts);
    say(`${data.results.length} comparison(s) history mein save hue.`);
    await refresh();
  } catch (e) {
    say(e.message, true);
  } finally {
    $('compare').disabled = false;
  }
}

/* ---------- history ---------- */
function showHistory(h) {
  $('stats').textContent = '';
  const levels = Object.entries(h.levels).map(([k, v]) => `${k} ${v}`).join(', ') || '-';
  for (const [label, value] of [['Comparisons', h.rows.length], ['Average match', `${h.average.toFixed(1)}%`],
    ['Highest match', `${h.highest.toFixed(1)}%`], ['Documents', h.documents], ['By level', levels]]) {
    $('stats').append(el('div', {}, el('dt', { textContent: label }), el('dd', { textContent: value })));
  }
  $('rows').textContent = '';
  for (const r of h.rows) {
    const note = el('input', { value: r.note, maxLength: 300, ariaLabel: `Note for record ${r.id}` });
    const save = el('button', { className: 'ghost', textContent: 'Save note' });
    const del = el('button', { className: 'danger', textContent: 'Delete' });
    save.onclick = () => change('/api/note', { id: r.id, note: note.value }, 'Note saved.');
    del.onclick = () => change('/api/delete', { ids: r.id }, 'Record deleted.');
    $('rows').append(el('tr', {}, ...[r.id, `${r.a} vs ${r.b}`, `${r.percent.toFixed(1)}% ${r.level}`, r.date, note]
      .map(v => el('td', {}, v instanceof Node ? v : String(v))), el('td', {}, save, ' ', del)));
  }
  if (!h.rows.length) $('rows').append(el('tr', {}, el('td', { colSpan: 6, textContent: 'Abhi koi comparison nahi hai.' })));
}

async function refresh() {
  try { showHistory(await api('/api/history')); } catch (e) { say(e.message, true); }
}

async function change(path, params, done) {
  try {
    showHistory(await api(path, params));
    say(done);
  } catch (e) {
    say(e.message, true);
  }
}

$('add').onclick = () => addDoc();
$('sample').onclick = loadExample;
$('compare').onclick = compare;
$('files').onchange = e => { addFiles(e.target.files); e.target.value = ''; };
$('import').onchange = async e => {
  const file = e.target.files[0];
  e.target.value = '';
  if (file) change('/api/import', { csv: await file.text() }, 'CSV imported.');
};
$('clear').onclick = () => { if (confirm('Poori history delete karein?')) change('/api/delete', { ids: 'all' }, 'History cleared.'); };
$('drop').ondragover = e => { e.preventDefault(); $('drop').classList.add('over'); };
$('drop').ondragleave = () => $('drop').classList.remove('over');
$('drop').ondrop = e => { e.preventDefault(); $('drop').classList.remove('over'); addFiles(e.dataTransfer.files); };

addDoc();
addDoc();
refresh();
