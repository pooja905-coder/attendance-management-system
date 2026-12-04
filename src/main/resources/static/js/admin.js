let formModal;
const cache = { students: [], faculty: [], subjects: [] };
const SEMS = [1, 2, 3, 4, 5, 6, 7, 8].map(n => ({ value: n, label: 'Semester ' + n }));
const deps = () => [...new Set([...cache.students, ...cache.faculty, ...cache.subjects].map(x => x.department))].sort();

/* ---------- generic modal form ---------- */
function openForm(title, fields, values, onSubmit) {
  $('#formTitle').textContent = title;
  $('#formFields').innerHTML = fields.map(f => {
    const v = (values && values[f.name] != null) ? values[f.name] : '';
    const req = f.required ? 'required' : '';
    let input;
    if (f.type === 'select') {
      input = '<select class="form-select" name="' + f.name + '" ' + req + '>' +
        f.options.map(o => '<option value="' + esc(o.value) + '"' + (String(o.value) === String(v) ? ' selected' : '') + '>' + esc(o.label) + '</option>').join('') + '</select>';
    } else {
      input = '<input class="form-control" name="' + f.name + '" type="' + (f.type || 'text') + '" value="' + esc(v) + '" ' + req +
        (f.minlength ? ' minlength="' + f.minlength + '"' : '') + (f.min ? ' min="' + f.min + '" max="' + f.max + '"' : '') +
        (f.list ? ' list="dl-' + f.name + '"' : '') + (f.type === 'password' ? ' autocomplete="new-password"' : '') + '>' +
        (f.list ? '<datalist id="dl-' + f.name + '">' + f.list.map(x => '<option value="' + esc(x) + '">').join('') + '</datalist>' : '');
    }
    return '<div class="mb-3"><label class="form-label">' + esc(f.label) + (f.required ? ' *' : '') + '</label>' + input +
      (f.hint ? '<div class="form-text">' + esc(f.hint) + '</div>' : '') + '</div>';
  }).join('');
  $('#formError').classList.add('d-none');
  const form = $('#entityForm');
  form.onsubmit = async ev => {
    ev.preventDefault();
    const data = Object.fromEntries(new FormData(form).entries());
    for (const k in data) if (data[k] === '') data[k] = null; // blank -> null (optional fields)
    try { await onSubmit(data); formModal.hide(); }
    catch (e) { $('#formError').textContent = e.message; $('#formError').classList.remove('d-none'); }
  };
  formModal.show();
}

function bind(sel, handler) {
  $(sel).onclick = e => {
    const b = e.target.closest('button[data-act]');
    if (b) handler(b.dataset.act, Number(b.dataset.id));
  };
}
const actBtns = id => '<button class="btn btn-sm btn-outline-primary me-1" data-act="edit" data-id="' + id + '">Edit</button>' +
  '<button class="btn btn-sm btn-outline-danger" data-act="delete" data-id="' + id + '">Delete</button>';

async function confirmDelete(url, label, reload) {
  if (!confirm('Delete ' + label + '? Related attendance records will also be removed.')) return;
  try { await api('DELETE', url); toast('Deleted'); reload(); } catch (e) { toast(e.message, 'danger'); }
}

/* ---------- dashboard ---------- */
async function loadDashboard() {
  const d = await api('GET', '/api/admin/dashboard');
  const cards = [
    ['Students', d.totalStudents, '🧑‍🎓', 'g1'], ['Faculty', d.totalFaculty, '👩‍🏫', 'g2'],
    ['Subjects', d.totalSubjects, '📚', 'g3'], ['Present', d.present, '✅', 'g4'],
    ['Absent', d.absent, '❌', 'g5'], ['Overall %', d.overallPercentage.toFixed(1) + '%', '📈', 'g6']
  ];
  $('#statCards').innerHTML = cards.map(c =>
    '<div class="col-6 col-md-4 col-xl-2"><div class="card stat-card"><div class="card-body d-flex align-items-center gap-3">' +
    '<div class="stat-icon bg-' + c[3] + '">' + c[2] + '</div><div><div class="stat-value">' + esc(c[1]) +
    '</div><div class="text-muted small">' + c[0] + '</div></div></div></div></div>').join('');
  drawChart('chSubjects', { type: 'bar',
    data: { labels: d.subjectStats.map(s => s.code), datasets: [{ label: 'Attendance %', data: d.subjectStats.map(s => s.percentage), backgroundColor: '#6366f1', borderRadius: 6 }] },
    options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true, max: 100 } }, plugins: { legend: { display: false } } } });
  drawChart('chPie', { type: 'doughnut',
    data: { labels: ['Present', 'Absent'], datasets: [{ data: [d.present, d.absent], backgroundColor: ['#10b981', '#ef4444'] }] },
    options: { maintainAspectRatio: false } });
  drawChart('chTrend', { type: 'line',
    data: { labels: d.trend.map(t => t.date), datasets: [
      { label: 'Present', data: d.trend.map(t => t.present), borderColor: '#10b981', backgroundColor: '#10b98133', fill: true, tension: .3 },
      { label: 'Absent', data: d.trend.map(t => t.absent), borderColor: '#ef4444', backgroundColor: '#ef444433', fill: true, tension: .3 }] },
    options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true } } } });
}

/* ---------- students ---------- */
const studentFields = isNew => [
  { name: 'rollNo', label: 'Roll number', required: true, hint: 'Also used as the student login username' },
  { name: 'name', label: 'Full name', required: true },
  { name: 'email', label: 'Email', type: 'email', required: true },
  { name: 'department', label: 'Department', required: true, list: deps() },
  { name: 'semester', label: 'Semester', type: 'select', options: SEMS, required: true },
  { name: 'phone', label: 'Phone (optional)', hint: '7-15 digits' },
  { name: 'password', label: isNew ? 'Initial password' : 'New password', type: 'password', required: isNew, minlength: 8,
    hint: isNew ? 'Minimum 8 characters' : 'Leave blank to keep the current password' }
];
const studentPayload = d => ({ ...d, semester: Number(d.semester) });

async function loadStudents() {
  cache.students = await api('GET', '/api/admin/students?q=' + encodeURIComponent($('#studentSearch').value.trim()));
  $('#studentsTable').innerHTML = tableHtml(['Roll No', 'Name', 'Email', 'Department', 'Sem', 'Phone', 'Actions'],
    cache.students.map(s => [esc(s.rollNo), esc(s.name), esc(s.email), esc(s.department), s.semester, esc(s.phone || '-'), actBtns(s.id)]),
    'No students yet. Click "+ Add Student".');
}

/* ---------- faculty ---------- */
const facultyFields = isNew => [
  { name: 'employeeId', label: 'Employee ID', required: true, hint: 'Also used as the faculty login username' },
  { name: 'name', label: 'Full name', required: true },
  { name: 'email', label: 'Email', type: 'email', required: true },
  { name: 'department', label: 'Department', required: true, list: deps() },
  { name: 'password', label: isNew ? 'Initial password' : 'New password', type: 'password', required: isNew, minlength: 8,
    hint: isNew ? 'Minimum 8 characters' : 'Leave blank to keep the current password' }
];

async function loadFaculty() {
  cache.faculty = await api('GET', '/api/admin/faculty');
  $('#facultyTable').innerHTML = tableHtml(['Employee ID', 'Name', 'Email', 'Department', 'Actions'],
    cache.faculty.map(f => [esc(f.employeeId), esc(f.name), esc(f.email), esc(f.department), actBtns(f.id)]),
    'No faculty yet. Click "+ Add Faculty".');
}

/* ---------- subjects ---------- */
const subjectFields = () => [
  { name: 'code', label: 'Subject code', required: true },
  { name: 'name', label: 'Subject name', required: true },
  { name: 'department', label: 'Department', required: true, list: deps() },
  { name: 'semester', label: 'Semester', type: 'select', options: SEMS, required: true },
  { name: 'credits', label: 'Credits', type: 'number', required: true, min: 1, max: 10 },
  { name: 'facultyId', label: 'Faculty', type: 'select',
    options: [{ value: '', label: '— Unassigned —' }, ...cache.faculty.map(f => ({ value: f.id, label: f.name + ' (' + f.employeeId + ')' }))] }
];
const subjectPayload = d => ({ ...d, semester: Number(d.semester), credits: Number(d.credits), facultyId: d.facultyId ? Number(d.facultyId) : null });

async function loadSubjects() {
  [cache.faculty, cache.subjects] = await Promise.all([api('GET', '/api/admin/faculty'), api('GET', '/api/admin/subjects')]);
  $('#subjectsTable').innerHTML = tableHtml(['Code', 'Name', 'Department', 'Sem', 'Credits', 'Faculty', 'Actions'],
    cache.subjects.map(s => [esc(s.code), esc(s.name), esc(s.department), s.semester, s.credits,
      s.facultyName ? esc(s.facultyName) : '<span class="text-muted">Unassigned</span>', actBtns(s.id)]),
    'No subjects yet. Click "+ Add Subject".');
}

/* ---------- assign ---------- */
async function loadAssign() {
  [cache.faculty, cache.subjects] = await Promise.all([api('GET', '/api/admin/faculty'), api('GET', '/api/admin/subjects')]);
  const opts = sel => '<option value="">— Unassigned —</option>' + cache.faculty.map(f =>
    '<option value="' + f.id + '"' + (f.id === sel ? ' selected' : '') + '>' + esc(f.name) + ' (' + esc(f.employeeId) + ')</option>').join('');
  $('#assignTable').innerHTML = tableHtml(['Subject', 'Dept / Sem', 'Assigned faculty', ''],
    cache.subjects.map(s => [esc(s.code + ' - ' + s.name), esc(s.department) + ' / ' + s.semester,
      '<select class="form-select form-select-sm" id="as-' + s.id + '">' + opts(s.facultyId) + '</select>',
      '<button class="btn btn-sm btn-primary" data-act="assign" data-id="' + s.id + '">Save</button>']),
    'Add subjects and faculty first.');
}

/* ---------- records ---------- */
async function loadRecords() {
  if (!cache.subjects.length) cache.subjects = await api('GET', '/api/admin/subjects');
  fillSelect($('#recSubject'), cache.subjects, s => s.id, s => s.code + ' - ' + s.name, 'All subjects');
  if (!$('#recTo').value) { $('#recTo').value = isoDate(); const d = new Date(); d.setDate(d.getDate() - 29); $('#recFrom').value = isoDate(d); }
  const p = new URLSearchParams({ from: $('#recFrom').value, to: $('#recTo').value });
  if ($('#recSubject').value) p.set('subjectId', $('#recSubject').value);
  if ($('#recQ').value.trim()) p.set('q', $('#recQ').value.trim());
  const rows = await api('GET', '/api/admin/attendance?' + p);
  $('#recordsTable').innerHTML = tableHtml(['Date', 'Roll No', 'Student', 'Subject', 'Status', 'Marked by'],
    rows.map(r => [esc(r.date), esc(r.rollNo), esc(r.studentName), esc(r.subjectCode + ' - ' + r.subjectName), statusBadge(r.status), esc(r.markedBy || '-')]),
    'No attendance records for these filters.');
}

/* ---------- reports ---------- */
function reportParams() {
  const p = new URLSearchParams({ from: $('#repFrom').value, to: $('#repTo').value });
  if ($('#repSubject').value) p.set('subjectId', $('#repSubject').value);
  if ($('#repDept').value.trim()) p.set('department', $('#repDept').value.trim());
  return p;
}
async function loadReports() {
  if (!cache.subjects.length) cache.subjects = await api('GET', '/api/admin/subjects');
  fillSelect($('#repSubject'), cache.subjects, s => s.id, s => s.code + ' - ' + s.name, 'All subjects');
  if (!$('#repTo').value) { $('#repTo').value = isoDate(); $('#repFrom').value = isoDate().slice(0, 8) + '01'; }
  const p = reportParams();
  $('#repCsv').href = '/api/admin/reports/export?' + p;
  const rows = await api('GET', '/api/admin/reports/attendance?' + p);
  $('#reportTable').innerHTML = tableHtml(['Roll No', 'Student', 'Subject', 'Present', 'Absent', 'Total', 'Attendance'],
    rows.map(r => [esc(r.rollNo), esc(r.studentName), esc(r.subjectCode), r.present, r.absent, r.total,
      r.percentage < 75 ? '<span class="text-danger fw-bold">' + pctBadge(r.percentage) + '</span>' : pctBadge(r.percentage)]),
    'No attendance data in this period.');
}

/* ---------- init ---------- */
(async () => {
  const me = await requireRole('ADMIN');
  if (!me) return;
  formModal = new bootstrap.Modal($('#formModal'));

  $('#addStudent').onclick = () => openForm('Add student', studentFields(true), { semester: 1 }, async d => {
    await api('POST', '/api/admin/students', studentPayload(d)); toast('Student added'); loadStudents(); });
  bind('#studentsTable', (act, id) => {
    const s = cache.students.find(x => x.id === id);
    if (act === 'edit') openForm('Edit student', studentFields(false), s, async d => {
      await api('PUT', '/api/admin/students/' + id, studentPayload(d)); toast('Student updated'); loadStudents(); });
    else confirmDelete('/api/admin/students/' + id, 'student ' + s.name, loadStudents);
  });
  let t; $('#studentSearch').oninput = () => { clearTimeout(t); t = setTimeout(() => loadStudents().catch(e => toast(e.message, 'danger')), 300); };

  $('#addFaculty').onclick = () => openForm('Add faculty', facultyFields(true), {}, async d => {
    await api('POST', '/api/admin/faculty', d); toast('Faculty added'); loadFaculty(); });
  bind('#facultyTable', (act, id) => {
    const f = cache.faculty.find(x => x.id === id);
    if (act === 'edit') openForm('Edit faculty', facultyFields(false), f, async d => {
      await api('PUT', '/api/admin/faculty/' + id, d); toast('Faculty updated'); loadFaculty(); });
    else confirmDelete('/api/admin/faculty/' + id, 'faculty ' + f.name, loadFaculty);
  });

  $('#addSubject').onclick = () => openForm('Add subject', subjectFields(), { semester: 1, credits: 3 }, async d => {
    await api('POST', '/api/admin/subjects', subjectPayload(d)); toast('Subject added'); loadSubjects(); });
  bind('#subjectsTable', (act, id) => {
    const s = cache.subjects.find(x => x.id === id);
    if (act === 'edit') openForm('Edit subject', subjectFields(), s, async d => {
      await api('PUT', '/api/admin/subjects/' + id, subjectPayload(d)); toast('Subject updated'); loadSubjects(); });
    else confirmDelete('/api/admin/subjects/' + id, 'subject ' + s.code, loadSubjects);
  });

  bind('#assignTable', async (act, id) => {
    const v = $('#as-' + id).value;
    try { await api('PUT', '/api/admin/subjects/' + id + '/faculty', { facultyId: v ? Number(v) : null }); toast('Assignment saved'); loadAssign(); }
    catch (e) { toast(e.message, 'danger'); }
  });

  $('#recGo').onclick = () => loadRecords().catch(e => toast(e.message, 'danger'));
  $('#repGo').onclick = () => loadReports().catch(e => toast(e.message, 'danger'));

  initTabs({ dashboard: loadDashboard, students: loadStudents, faculty: loadFaculty, subjects: loadSubjects,
             assign: loadAssign, records: loadRecords, reports: loadReports }, 'dashboard');
})();
