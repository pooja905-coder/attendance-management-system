/* Shared helpers used by every page */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = v => String(v ?? '').replace(/[&<>"']/g,
  c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const isoDate = (d = new Date()) =>
  d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');

let csrf = null;
async function loadCsrf() {
  const r = await fetch('/api/csrf', { credentials: 'same-origin' });
  csrf = await r.json();
}

/** JSON fetch wrapper: adds CSRF header, handles 401 (redirect to login) and error messages. */
async function api(method, url, body) {
  const opts = { method, credentials: 'same-origin', headers: { 'Accept': 'application/json' } };
  if (method !== 'GET') {
    if (!csrf) await loadCsrf();
    opts.headers[csrf.headerName] = csrf.token;
  }
  if (body !== undefined) {
    opts.headers['Content-Type'] = 'application/json';
    opts.body = JSON.stringify(body);
  }
  const res = await fetch(url, opts);
  if (res.status === 401) { location.href = '/login.html'; throw new Error('Please log in'); }
  if (res.status === 204) return null;
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch (e) { /* not JSON */ }
  if (!res.ok) {
    if (res.status === 403) csrf = null; // token may have expired: fetch a new one next time
    throw new Error((data && data.message) || ('Request failed (' + res.status + ')'));
  }
  return data;
}

function toast(msg, type = 'success') {
  let box = $('#toastBox');
  if (!box) { box = document.createElement('div'); box.id = 'toastBox'; document.body.appendChild(box); }
  const el = document.createElement('div');
  el.className = 'toast align-items-center text-bg-' + type + ' border-0 show mb-2';
  el.innerHTML = '<div class="d-flex"><div class="toast-body">' + esc(msg) +
    '</div><button type="button" class="btn-close btn-close-white me-2 m-auto"></button></div>';
  el.querySelector('button').onclick = () => el.remove();
  box.appendChild(el);
  setTimeout(() => el.remove(), 4500);
}

async function logout() {
  try { await api('POST', '/api/logout'); } catch (e) { /* ignore */ }
  location.href = '/login.html';
}

async function requireRole(role) {
  const me = await api('GET', '/api/me');
  if (me.role !== role) { location.href = '/login.html'; return null; }
  const n = $('#userName'); if (n) n.textContent = me.name;
  return me;
}

/** Wire up the sidebar. loaders = { tabName: asyncFunction }. Returns go(tabName). */
function initTabs(loaders, first) {
  const go = tab => {
    $$('[id^="tab-"]').forEach(e => e.classList.add('d-none'));
    $('#tab-' + tab).classList.remove('d-none');
    $$('.sidebar .nav-link').forEach(a => a.classList.toggle('active', a.dataset.tab === tab));
    document.body.classList.remove('sidebar-open');
    Promise.resolve(loaders[tab]()).catch(e => toast(e.message, 'danger'));
  };
  $$('.sidebar .nav-link').forEach(a => a.onclick = ev => { ev.preventDefault(); go(a.dataset.tab); });
  const menu = $('#menuBtn'); if (menu) menu.onclick = () => document.body.classList.toggle('sidebar-open');
  const bd = $('.sidebar-backdrop'); if (bd) bd.onclick = () => document.body.classList.remove('sidebar-open');
  $('#logoutBtn').onclick = logout;
  go(first);
  return go;
}

function tableHtml(headers, rows, empty = 'No data found') {
  if (!rows.length) return '<div class="text-center text-muted py-4">' + esc(empty) + '</div>';
  return '<div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead><tr>' +
    headers.map(h => '<th>' + esc(h) + '</th>').join('') + '</tr></thead><tbody>' +
    rows.map(r => '<tr>' + r.map(c => '<td>' + c + '</td>').join('') + '</tr>').join('') + '</tbody></table></div>';
}

const pctClass = p => p >= 75 ? 'success' : p >= 60 ? 'warning' : 'danger';
const pctBadge = p => '<span class="badge text-bg-' + pctClass(p) + '">' + Number(p).toFixed(1) + '%</span>';
const pctBar = p => '<div class="d-flex align-items-center gap-2"><div class="progress flex-grow-1"><div class="progress-bar bg-' +
  pctClass(p) + '" style="width:' + Math.min(100, p) + '%"></div></div><span class="small fw-semibold">' + Number(p).toFixed(1) + '%</span></div>';
const statusBadge = s => s === 'PRESENT' ? '<span class="badge text-bg-success">Present</span>'
  : s === 'ABSENT' ? '<span class="badge text-bg-danger">Absent</span>'
  : '<span class="badge text-bg-light border text-muted">Not marked</span>';

function fillSelect(el, items, valueFn, labelFn, placeholder) {
  const keep = el.value;
  el.innerHTML = (placeholder ? '<option value="">' + esc(placeholder) + '</option>' : '') +
    items.map(i => '<option value="' + esc(valueFn(i)) + '">' + esc(labelFn(i)) + '</option>').join('');
  if (keep && [...el.options].some(o => o.value === keep)) el.value = keep;
}

const charts = {};
function drawChart(id, config) {
  if (charts[id]) charts[id].destroy();
  charts[id] = new Chart(document.getElementById(id), config);
}
