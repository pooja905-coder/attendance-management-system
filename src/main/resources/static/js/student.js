let summary = [];

async function loadSummary() { summary = await api('GET', '/api/student/attendance/summary'); }

async function loadOverview() {
  const [p] = await Promise.all([api('GET', '/api/student/profile'), loadSummary()]);
  const present = summary.reduce((a, s) => a + s.present, 0);
  const absent = summary.reduce((a, s) => a + s.absent, 0);
  const total = present + absent;
  const pct = total ? Math.round(present * 1000 / total) / 10 : 0;
  const cards = [['Overall %', pct.toFixed(1) + '%', '📈', 'g6'], ['Present', present, '✅', 'g4'], ['Absent', absent, '❌', 'g5'], ['Total classes', total, '🗓️', 'g1']];
  $('#stuStats').innerHTML = cards.map(c =>
    '<div class="col-6 col-lg-3"><div class="card stat-card"><div class="card-body d-flex align-items-center gap-3"><div class="stat-icon bg-' + c[3] + '">' + c[2] +
    '</div><div><div class="stat-value">' + esc(c[1]) + '</div><div class="text-muted small">' + c[0] + '</div></div></div></div></div>').join('') +
    (total && pct < 75 ? '<div class="col-12"><div class="alert alert-warning mb-0">⚠️ Your overall attendance is below 75%. Please attend classes regularly.</div></div>' : '');
  $('#profileBox').innerHTML = '<dl class="row mb-0">' + [['Name', p.name], ['Roll No', p.rollNo], ['Email', p.email], ['Department', p.department],
    ['Semester', p.semester], ['Phone', p.phone || '-']].map(x => '<dt class="col-4 text-muted fw-normal">' + x[0] + '</dt><dd class="col-8 fw-semibold">' + esc(x[1]) + '</dd>').join('') + '</dl>';
  drawChart('chStudent', { type: 'bar',
    data: { labels: summary.map(s => s.code), datasets: [{ label: 'Attendance %', data: summary.map(s => s.percentage),
      backgroundColor: summary.map(s => s.total === 0 ? '#cbd5e1' : s.percentage >= 75 ? '#10b981' : s.percentage >= 60 ? '#f59e0b' : '#ef4444'), borderRadius: 6 }] },
    options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true, max: 100 } }, plugins: { legend: { display: false } } } });
}

async function loadSubjects() {
  await loadSummary();
  $('#subjectTable').innerHTML = tableHtml(['Subject', 'Present', 'Absent', 'Total', 'Attendance'],
    summary.map(s => [esc(s.code + ' - ' + s.name), s.present, s.absent, s.total, s.total ? pctBar(s.percentage) : '<span class="text-muted">No classes yet</span>']),
    'No subjects found for your department and semester.');
}

async function loadHistory() {
  if (!summary.length) await loadSummary();
  fillSelect($('#histSubject'), summary, s => s.subjectId, s => s.code + ' - ' + s.name, 'All subjects');
  const q = $('#histSubject').value ? '?subjectId=' + $('#histSubject').value : '';
  const rows = await api('GET', '/api/student/attendance/history' + q);
  $('#historyTable').innerHTML = tableHtml(['Date', 'Subject', 'Status'],
    rows.map(r => [esc(r.date), esc(r.subjectCode + ' - ' + r.subjectName), statusBadge(r.status)]), 'No attendance has been recorded yet.');
}

(async () => {
  const me = await requireRole('STUDENT');
  if (!me) return;
  $('#histSubject').onchange = () => loadHistory().catch(e => toast(e.message, 'danger'));
  initTabs({ overview: loadOverview, subjects: loadSubjects, history: loadHistory }, 'overview');
})();
