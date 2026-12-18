document.addEventListener('DOMContentLoaded', async () => {
  const badge = document.querySelector('#data-source-badge');
  const subtitle = document.querySelector('#dashboard-subtitle');
  const stat = (label, value, note) => `<article class="stat-card"><span>${Portal.escape(label)}</span><strong>${Portal.escape(value)}</strong><span>${Portal.escape(note)}</span></article>`;

  try {
    const live = await Portal.request('/analytics/public-overview');
    badge.textContent = 'Live MySQL data';
    subtitle.textContent = 'All metrics and charts below are recalculated automatically from MySQL database records.';

    document.querySelector('#rama-stats').innerHTML =
      stat('Registered students', live.totalStudents, `${live.placedStudents} placed · ${live.notPlacedStudents} not placed`) +
      stat('Registered companies', live.totalCompanies, `${live.totalColleges} partner colleges`) +
      stat('Available jobs', live.availableJobs, 'Active placement openings') +
      stat('Internship opportunities', live.availableInternships, 'Active internships') +
      stat('Highest / Avg package', live.highestPackage, `Average: ${live.averagePackage}`) +
      stat('Top-performing department', live.topDepartment, 'Highest placement rate');

    const depts = live.departments || [];
    const maxDept = Math.max(1, ...depts.map(d => Number(d.students) || 0));
    document.querySelector('#department-chart').innerHTML = depts.length ? depts.map(d =>
      `<div class="bar-row"><span>${Portal.escape(d.branch)}</span><div class="bar-track"><i style="width:${Math.round(d.students * 100 / maxDept)}%"></i></div><strong>${d.placementRate}% (${d.placed}/${d.students})</strong></div>`
    ).join('') : '<div class="empty">No department records yet.</div>';

    Portal.renderDonutChart(document.querySelector('#placement-chart'), [
      { label: 'Placed', value: Number(live.placedStudents || 0), color: '#20b981' },
      { label: 'Not Placed', value: Number(live.notPlacedStudents || 0), color: '#4c91f7' }
    ]);
    document.querySelector('#placement-note').textContent = `${live.placedStudents} placed out of ${live.totalStudents} registered students.`;

    const skills = live.skillDistribution || [];
    const maxSkill = Math.max(1, ...skills.map(s => Number(s.count) || 0));
    document.querySelector('#skill-dist-chart').innerHTML = skills.length ? skills.map(s =>
      `<div class="bar-row"><span>${Portal.escape(s.skill)}</span><div class="bar-track"><i style="width:${Math.round(s.count * 100 / maxSkill)}%"></i></div><strong>${s.count}</strong></div>`
    ).join('') : '<div class="empty">No skill records yet.</div>';

    Portal.renderLineChart(document.querySelector('#semester-trend-chart'),
      live.semesterTrend || [], 'semester', 'avgCgpa', 10);

    document.querySelector('#company-rows').innerHTML = (live.companies || []).length
      ? live.companies.map(c => `<tr><td><strong>${Portal.escape(c.name)}</strong></td><td>${Portal.escape(c.industry)}</td><td>${c.vacancies}</td><td>${Portal.escape(c.location)}</td></tr>`).join('')
      : '<tr><td colspan="4" class="empty">No companies registered yet.</td></tr>';
  } catch (error) {
    badge.textContent = 'Offline sample preview';
    subtitle.textContent = 'Spring Boot API is unreachable. Showing offline fallback preview until backend connects to MySQL.';
    const { colleges, students, companies } = window.RAMA_DEMO_DATA || { colleges: [], students: [], companies: [] };
    const placed = students.filter(s => s.placementStatus === 'Placed').length;
    document.querySelector('#rama-stats').innerHTML =
      stat('Colleges (offline)', colleges.length, 'Start backend for live MySQL') +
      stat('Students (offline)', students.length, `${placed} sample placed`) +
      stat('Companies (offline)', companies.length, 'Sample preview');
    document.querySelector('#company-rows').innerHTML = companies.map(c =>
      `<tr><td><strong>${Portal.escape(c.name)}</strong></td><td>${Portal.escape(c.industry)}</td><td>${c.vacancies}</td><td>${Portal.escape(c.location)}</td></tr>`
    ).join('');
  }
});
