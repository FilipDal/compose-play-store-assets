// Ticket factory board: a read-only kanban over .factory/tickets/*.md
// Run from anywhere:  node tools/board/server.mjs   (PORT=4577 by default)

import http from 'node:http';
import { readdir, readFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const TICKETS_DIR = path.join(ROOT, '.factory', 'tickets');
const PORT = Number(process.env.PORT) || 4577;
const HOST = '127.0.0.1';

function parseTicket(file, text) {
  const lines = text.replace(/\r\n/g, '\n').split('\n');
  const meta = {};
  let bodyStart = 0;
  if (lines[0] !== undefined && lines[0].trim() === '---') {
    let i = 1;
    for (; i < lines.length && lines[i].trim() !== '---'; i++) {
      const m = /^([A-Za-z_]+):\s*(.*)$/.exec(lines[i]);
      if (m) meta[m[1]] = m[2].trim();
    }
    bodyStart = i + 1;
  }
  const body = lines.slice(bodyStart).join('\n').trim();

  let lastLog = '';
  const logAt = lines.findIndex((l, i) => i >= bodyStart && /^##\s+Log\s*$/i.test(l));
  if (logAt !== -1) {
    for (let i = logAt + 1; i < lines.length && !/^##\s/.test(lines[i]); i++) {
      const m = /^\s*-\s+(.*)$/.exec(lines[i]);
      if (m) lastLog = m[1].trim();
    }
  }

  return {
    file,
    id: meta.id || file.replace(/\.md$/, ''),
    title: meta.title || '(untitled)',
    type: meta.type || '',
    status: meta.status || 'unknown',
    priority: Number(meta.priority) || 3,
    depends_on: (meta.depends_on || '').split(',').map((s) => s.trim()).filter(Boolean),
    branch: meta.branch || '',
    question: meta.question || '',
    created: meta.created || '',
    updated: meta.updated || '',
    lastLog,
    body,
  };
}

async function loadTickets() {
  let names;
  try {
    names = await readdir(TICKETS_DIR);
  } catch (e) {
    if (e.code === 'ENOENT') return [];
    throw e;
  }
  const tickets = [];
  for (const name of names.filter((n) => n.endsWith('.md')).sort()) {
    try {
      tickets.push(parseTicket(name, await readFile(path.join(TICKETS_DIR, name), 'utf8')));
    } catch {
      // A file caught mid-write is simply picked up on the next poll.
    }
  }
  return tickets;
}

const PAGE = String.raw`<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Ticket factory</title>
<style>
  :root {
    --bg: #f4f5f7; --panel: #e9ebef; --card: #ffffff; --text: #1c2026; --muted: #667080;
    --line: #d5d9e0; --you: #b45309; --you-bg: #fff4e0; --you-line: #f0c98a;
    --feature: #2563eb; --bug: #c62828; --chore: #5b6472; --ok: #1f7a43;
  }
  @media (prefers-color-scheme: dark) {
    :root {
      --bg: #14161a; --panel: #1c1f25; --card: #252930; --text: #e7e9ee; --muted: #98a1b0;
      --line: #333843; --you: #f2b45c; --you-bg: #2e2619; --you-line: #6b5126;
      --feature: #7aa7ff; --bug: #ff8a80; --chore: #a3acba; --ok: #6fcf97;
    }
  }
  * { box-sizing: border-box; }
  body { margin: 0; background: var(--bg); color: var(--text);
    font: 14px/1.45 system-ui, -apple-system, "Segoe UI", sans-serif; }
  header { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 16px; padding: 14px 16px; }
  h1 { font-size: 17px; margin: 0; font-weight: 650; }
  #you { padding: 3px 10px; border-radius: 999px; font-weight: 600; font-size: 13px;
    background: var(--panel); color: var(--muted); }
  #you.waiting { background: var(--you-bg); color: var(--you); border: 1px solid var(--you-line); }
  #meta { margin-left: auto; color: var(--muted); font-size: 12px; display: flex; gap: 14px; align-items: center; }
  #meta label { cursor: pointer; user-select: none; }
  #state.down { color: var(--bug); font-weight: 600; }
  #board { display: grid; grid-auto-flow: column; grid-auto-columns: minmax(230px, 1fr);
    gap: 10px; padding: 0 16px 16px; overflow-x: auto; align-items: start; }
  .col { background: var(--panel); border-radius: 10px; padding: 8px; min-height: 120px; }
  .col.you { background: var(--you-bg); outline: 1px solid var(--you-line); }
  .col h2 { font-size: 12px; text-transform: uppercase; letter-spacing: .05em; margin: 4px 4px 8px;
    color: var(--muted); display: flex; justify-content: space-between; font-weight: 650; }
  .col.you h2 { color: var(--you); }
  .empty { color: var(--muted); font-size: 12px; padding: 6px 4px; }
  .card { background: var(--card); border: 1px solid var(--line); border-radius: 8px;
    padding: 9px 10px; margin-bottom: 8px; cursor: pointer; }
  .card:focus-visible { outline: 2px solid var(--feature); }
  .top { display: flex; gap: 6px; align-items: center; font-size: 12px; color: var(--muted); }
  .id { font-weight: 650; color: var(--text); font-variant-numeric: tabular-nums; }
  .tag { padding: 0 6px; border-radius: 4px; border: 1px solid currentColor; font-size: 11px; }
  .tag.feature { color: var(--feature); } .tag.bug { color: var(--bug); } .tag.chore { color: var(--chore); }
  .prio { margin-left: auto; }
  .title { margin: 5px 0 3px; font-weight: 550; overflow-wrap: anywhere; }
  .sub { font-size: 12px; color: var(--muted); overflow-wrap: anywhere; }
  .q { margin-top: 6px; padding: 6px 8px; border-radius: 6px; background: var(--you-bg);
    border: 1px solid var(--you-line); color: var(--you); font-size: 13px; overflow-wrap: anywhere; }
  pre { margin: 8px 0 0; padding: 8px; background: var(--panel); border-radius: 6px; font-size: 12px;
    white-space: pre-wrap; overflow-wrap: anywhere; max-height: 420px; overflow: auto;
    font-family: ui-monospace, Consolas, monospace; }
</style>
</head>
<body>
<header>
  <h1>Ticket factory</h1>
  <span id="you">Loading</span>
  <span id="meta">
    <label><input type="checkbox" id="showRejected"> Show rejected</label>
    <span id="state"></span>
  </span>
</header>
<main id="board"></main>
<script>
  var COLUMNS = [
    { status: 'proposed', name: 'Proposed', you: true, hint: 'approve or reject' },
    { status: 'approved', name: 'Ready' },
    { status: 'in_progress', name: 'In progress' },
    { status: 'needs_input', name: 'Needs your input', you: true, hint: 'answer' },
    { status: 'review', name: 'Review', you: true, hint: 'merge or send back' },
    { status: 'done', name: 'Done' }
  ];
  var REJECTED = { status: 'rejected', name: 'Rejected' };
  var open = {};
  var last = [];
  var board = document.getElementById('board');
  var showRejected = document.getElementById('showRejected');

  function el(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text !== undefined) n.textContent = text;
    return n;
  }

  function card(t) {
    var c = el('div', 'card');
    c.tabIndex = 0;
    var top = el('div', 'top');
    top.appendChild(el('span', 'id', t.id));
    if (t.type) top.appendChild(el('span', 'tag ' + t.type, t.type));
    top.appendChild(el('span', 'prio', 'P' + t.priority));
    c.appendChild(top);
    c.appendChild(el('div', 'title', t.title));
    if (t.depends_on.length) c.appendChild(el('div', 'sub', 'Depends on ' + t.depends_on.join(', ')));
    if (t.status === 'review' && t.branch) c.appendChild(el('div', 'sub', 'Branch ' + t.branch));
    if (t.status === 'needs_input' && t.question) c.appendChild(el('div', 'q', t.question));
    if (t.lastLog) c.appendChild(el('div', 'sub', t.lastLog));
    if (open[t.id]) c.appendChild(el('pre', '', t.body));
    function toggle() { open[t.id] = !open[t.id]; render(last); }
    c.addEventListener('click', function () {
      if (String(window.getSelection())) return;
      toggle();
    });
    c.addEventListener('keydown', function (e) { if (e.key === 'Enter') toggle(); });
    return c;
  }

  function render(tickets) {
    last = tickets;
    var cols = showRejected.checked ? COLUMNS.concat([REJECTED]) : COLUMNS;
    var known = {};
    COLUMNS.concat([REJECTED]).forEach(function (c) { known[c.status] = true; });
    var scroll = board.scrollLeft;
    board.textContent = '';
    var waiting = 0;
    cols.forEach(function (col) {
      var items = tickets.filter(function (t) {
        // A ticket with an unrecognised status is shown under Proposed rather than vanishing.
        return t.status === col.status || (col.status === 'proposed' && !known[t.status]);
      }).sort(function (a, b) { return a.priority - b.priority || a.id.localeCompare(b.id); });
      if (col.you) waiting += items.length;
      var box = el('section', 'col' + (col.you && items.length ? ' you' : ''));
      var h = el('h2');
      h.appendChild(el('span', '', col.name));
      h.appendChild(el('span', '', String(items.length)));
      box.appendChild(h);
      if (!items.length) box.appendChild(el('div', 'empty', 'Nothing here'));
      items.forEach(function (t) { box.appendChild(card(t)); });
      board.appendChild(box);
    });
    board.scrollLeft = scroll;
    var you = document.getElementById('you');
    you.textContent = waiting === 0 ? 'Nothing needs you'
      : waiting === 1 ? '1 item needs you' : waiting + ' items need you';
    you.className = waiting ? 'waiting' : '';
    document.title = (waiting ? '(' + waiting + ') ' : '') + 'Ticket factory';
  }

  function poll() {
    fetch('/api/tickets', { cache: 'no-store' })
      .then(function (r) { if (!r.ok) throw new Error(r.status); return r.json(); })
      .then(function (data) {
        var s = document.getElementById('state');
        s.className = '';
        s.textContent = 'Updated ' + new Date().toLocaleTimeString();
        if (JSON.stringify(data) !== JSON.stringify(last) || !board.firstChild) render(data);
      })
      .catch(function () {
        var s = document.getElementById('state');
        s.className = 'down';
        s.textContent = 'Board server not reachable';
      });
  }

  showRejected.addEventListener('change', function () { render(last); });
  poll();
  setInterval(poll, 2000);
</script>
</body>
</html>`;

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${HOST}`);
  if (req.method !== 'GET') {
    res.writeHead(405, { Allow: 'GET' }).end();
    return;
  }
  try {
    if (url.pathname === '/api/tickets') {
      const body = JSON.stringify(await loadTickets());
      res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
      res.end(body);
    } else if (url.pathname === '/') {
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
      res.end(PAGE);
    } else {
      res.writeHead(404).end('Not found');
    }
  } catch (e) {
    res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' }).end(String(e));
  }
});

server.on('error', (e) => {
  if (e.code === 'EADDRINUSE') {
    console.error(`Port ${PORT} is already in use. The board may already be running at http://${HOST}:${PORT}`);
    process.exit(1);
  }
  throw e;
});

server.listen(PORT, HOST, () => {
  console.log(`Ticket factory board: http://${HOST}:${PORT}`);
  console.log(`Reading tickets from ${TICKETS_DIR}`);
});
