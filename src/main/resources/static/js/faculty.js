let mySubjects = [];
let go;

async function ensureSubjects() {
  if (!mySubjects.length) mySubjects = await api('GET', '/api/faculty/subjects');
  return mySubjects;
}
const subjLabel = s => s.code + ' - ' + s.name;
function fillAll() {
  ['markSubject', 'dSubject', 'mSubject'].forEach(id =>
    fillSelect($('#' + id), mySubjects, s => s.id, subjLabel, mySubjects.length ? null : 'No subjects assigned'));
}

/* ---------- my subjects ---------- */
async function loadSubjects() {
  mySubjects = await api('GET', '/api/faculty/subjects');
  fillAll();
  $('#mySubjects').innerHTML = tableHtml(['Code', 'Subject', 'Department', 'Sem', 'Credits', 'Students', 'Actions'],
    mySubjects.map(s => [esc(s.code), esc(s.name), esc(s.department), s.semester, s.credits, s.studentCount,
      '<button class="btn btn-sm btn-outline-primary me-1" data-act="students" data-id="' + s.id + '">Students</button>' +
      '<button class="btn btn-sm btn-primary" data-act="mark" data-id="' + s.id + '">Mark attendance</button>']),
    'No subjects are assigned to you yet. Please contact the admin.');
}

async function showStudents(id) {
  const s = mySubjects.find(x => x.id === id);
  const list = await api('GET', '/api/faculty/subjects/' + id + '/students');
  $('#studentsModalTitle').textContent = subjLabel(s) + ' — ' + list.length + ' students';
  $('#studentsModalBody').innerHTML = tableHtml(['#', 'Roll No', 'Name', 'Email', 'Phone'],
    list.map((x, i) => [i + 1, esc(x.rollNo), esc(x.name), esc(x.email), esc(x.phone || '-')]),
    'No students in this department/semester yet.');
  new bootstrap.Modal($('#studentsModal')).show();
}

/* ---------- mark / edit ---------- */
async function loadMark() {
  await ensureSubjects(); fillAll();
  if (!$('#markDate').value) $('#markDate').value = isoDate();
  $('#markDate').max = isoDate();
  if ($('#markSubject').value) await loadSheet();
}

async function loadSheet() {
  const sid = $('#markSubject').value, date = $('#markDate').value;
  if (!sid || !date) { toast('Select a subject and a date', 'warning'); return; }
  const rows = await api('GET', '/api/faculty/sheet?subjectId=' + sid + '&date=' + date);
  $('#sheetActions').classList.toggle('d-none', !rows.length);
  if (!rows.length) { $('#sheet').innerHTML = '<div class="text-center text-muted py-4">No students found for this subject\'s department and semester.</div>'; return; }
  $('#sheet').innerHTML = '<div class="table-responsive"><table class="table align-middle mb-0"><thead><tr><th>#</th><th>Roll No</th><th>Name</th><th>Attendance</th><th>Saved?</th></tr></thead><tbody>' +
    rows.map((r, i) =>
      '<tr data-sid="' + r.studentId + '"><td>' + (i + 1) + '</td><td>' + esc(r.rollNo) + '</td><td>' + esc(r.name) + '</td><td>' +
      '<div class="btn-group btn-group-sm">' +
      '<input type="radio" class="btn-check" name="s' + r.studentId + '" id="p' + r.studentId + '" value="PRESENT"' + (r.status === 'PRESENT' ? ' checked' : '') + '>' +
      '<label class="btn btn-outline-success" for="p' + r.studentId + '">Present</label>' +
      '<input type="radio" class="btn-check" name="s' + r.studentId + '" id="a' + r.studentId + '" value="ABSENT"' + (r.status === 'ABSENT' ? ' checked' : '') + '>' +
      '<label class="btn btn-outline-danger" for="a' + r.studentId + '">Absent</label></div></td><td>' +
      (r.status ? '<span class="badge text-bg-secondary">Saved</span>' : '<span class="badge text-bg-light border text-muted">Not marked</span>') + '</td></tr>').join('') +
    '</tbody></table></div>';
}

function setAll(value) { $$('#sheet input[type=radio][value=' + value + ']').forEach(r => r.checked = true); }

async function saveSheet() {
  const records = []; let missing = 0;
  $$('#sheet tbody tr').forEach(tr => {
    const checked = tr.querySelector('input:checked');
    if (checked) records.push({ studentId: Number(tr.dataset.sid), status: checked.value }); else missing++;
  });
  if (missing) { toast(missing + ' student(s) not marked yet. Mark everyone Present or Absent.', 'warning'); return; }
  try {
    const r = await api('POST', '/api/faculty/attendance', { subjectId: Number($('#markSubject').value), date: $('#markDate').value, records });
    toast('Attendance saved for ' + r.saved + ' students');
    loadSheet();
  } catch (e) { toast(e.message, 'danger'); }
}

/* ---------- daily ---------- */
async function loadDaily() {
  await ensureSubjects(); fillAll();
  if (!$('#dDate').value) $('#dDate').value = isoDate();
  if (!$('#dSubject').value) { $('#dTable').innerHTML = '<div class="text-muted text-center py-4">No subjects assigned.</div>'; return; }
  const d = await api('GET', '/api/faculty/reports/daily?subjectId=' + $('#dSubject').value + '&date=' + $('#dDate').value);
  const c = [['Present', d.present, 'g4'], ['Absent', d.absent, 'g5'], ['Not marked', d.notMarked, 'g3']];
  $('#dCards').innerHTML = c.map(x => '<div class="col-4"><div class="card stat-card"><div class="card-body"><div class="stat-value">' + x[1] + '</div><div class="text-muted small">' + x[0] + '</div></div></div></div>').join('');
  $('#dTable').innerHTML = tableHtml(['Roll No', 'Name', 'Status'], d.rows.map(r => [esc(r.rollNo), esc(r.name), statusBadge(r.status)]), 'No students found.');
}

/* ---------- monthly ---------- */
async function loadMonthly() {
  await ensureSubjects(); fillAll();
  if (!$('#mMonth').value) $('#mMonth').value = isoDate().slice(0, 7);
  if (!$('#mSubject').value) { $('#mTable').innerHTML = '<div class="text-muted text-center py-4">No subjects assigned.</div>'; return; }
  const rows = await api('GET', '/api/faculty/reports/monthly?subjectId=' + $('#mSubject').value + '&month=' + $('#mMonth').value);
  $('#mTable').innerHTML = tableHtml(['Roll No', 'Student', 'Present', 'Absent', 'Total classes', 'Attendance'],
    rows.map(r => [esc(r.rollNo), esc(r.studentName), r.present, r.absent, r.total, pctBadge(r.percentage)]),
    'No attendance recorded for this month.');
}

(async () => {
  const me = await requireRole('FACULTY');
  if (!me) return;
  $('#mySubjects').onclick = e => {
    const b = e.target.closest('button[data-act]'); if (!b) return;
    const id = Number(b.dataset.id);
    if (b.dataset.act === 'students') showStudents(id).catch(x => toast(x.message, 'danger'));
    else { $('#markSubject').value = String(id); go('mark'); }
  };
  $('#markLoad').onclick = () => loadSheet().catch(e => toast(e.message, 'danger'));
  $('#allP').onclick = () => setAll('PRESENT');
  $('#allA').onclick = () => setAll('ABSENT');
  $('#saveSheet').onclick = saveSheet;
  $('#dGo').onclick = () => loadDaily().catch(e => toast(e.message, 'danger'));
  $('#mGo').onclick = () => loadMonthly().catch(e => toast(e.message, 'danger'));
  go = initTabs({ subjects: loadSubjects, mark: loadMark, daily: loadDaily, monthly: loadMonthly }, 'subjects');
})();
