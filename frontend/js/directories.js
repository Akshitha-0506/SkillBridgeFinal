document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  document.querySelector('[data-dashboard-link]').href = `${Portal.role().toLowerCase()}-dashboard.html`;
  let colleges = [];
  let companies = [];
  let students = [];
  const card = (role, title, subtitle, detail, email) => `<article class="category-card"><img src="${Portal.escape(Portal.aiAvatar(role, title))}" alt="${Portal.escape(title)}" class="auth-card-avatar" style="margin-bottom:12px"><h3>${Portal.escape(title)}</h3><p>${Portal.escape(subtitle)}</p><span class="muted">${Portal.escape(detail)}</span>${email ? `<div class="directory-email">${Portal.escape(email)}</div>` : ''}</article>`;
  const renderColleges = () => {
    const query = document.querySelector('#college-search').value.trim().toLowerCase();
    const filtered = colleges.filter(c => `${c.collegeName} ${c.universityName} ${c.address}`.toLowerCase().includes(query));
    document.querySelector('#college-list').innerHTML = filtered.length
      ? filtered.map(c => card('COLLEGE', c.collegeName, c.universityName, c.address, c.email)).join('')
      : '<div class="empty">No colleges match your search.</div>';
  };
  const renderCompanies = () => {
    const query = document.querySelector('#company-search').value.trim().toLowerCase();
    const filtered = companies.filter(c => `${c.companyName} ${c.industryType} ${c.location}`.toLowerCase().includes(query));
    document.querySelector('#company-list').innerHTML = filtered.length
      ? filtered.map(c => card('COMPANY', c.companyName, c.industryType, `${c.location}${c.website ? ` · ${c.website}` : ''}`, c.email)).join('')
      : '<div class="empty">No companies match your search.</div>';
  };
  const renderStudents = () => {
    const query = document.querySelector('#students-search').value.trim().toLowerCase();
    const filtered = students.filter(s => `${s.fullName} ${s.collegeName} ${s.branch} ${(s.skills || []).join(' ')}`.toLowerCase().includes(query));
    document.querySelector('#student-rows').innerHTML = filtered.length ? filtered.map(s =>
      `<tr><td><strong>${Portal.escape(s.fullName)}</strong><br><span class="muted">${Portal.escape(s.email)}</span></td><td>${Portal.escape(s.collegeName)}</td><td>${Portal.escape(s.branch)} · Year ${s.yearOfStudy}</td><td>${s.skills.length ? Portal.escape(s.skills.join(', ')) : '<span class="muted">No skills added</span>'}</td><td>${s.matchingPercentage}%</td></tr>`
    ).join('') : '<tr><td class="empty" colspan="5">No students match your search.</td></tr>';
  };
  try {
    const [collegeRecords, companyRecords] = await Promise.all([Portal.request('/colleges'), Portal.request('/companies')]);
    colleges = collegeRecords;
    companies = companyRecords;
    document.querySelector('#directory-stats').innerHTML =
      `<article class="stat-card"><span>Colleges</span><strong>${colleges.length}</strong><span>Institution profiles</span></article>` +
      `<article class="stat-card"><span>Companies</span><strong>${companies.length}</strong><span>Industry profiles</span></article>`;
    renderColleges();
    renderCompanies();
    if (Portal.role() !== 'STUDENT') {
      document.querySelector('#students-panel').classList.remove('hidden');
      students = await Portal.request('/students');
      document.querySelector('#students-subtitle').textContent = Portal.role() === 'COMPANY'
        ? `${students.length} student profiles across the portal`
        : `${students.length} student profiles at your institution`;
      document.querySelector('#directory-stats').insertAdjacentHTML('beforeend',
        `<article class="stat-card"><span>Visible students</span><strong>${students.length}</strong><span>${Portal.role() === 'COMPANY' ? 'Across the portal' : 'At your institution'}</span></article>`);
      renderStudents();
    }
  } catch (error) {
    document.querySelector('#college-list').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
  }
  document.querySelector('#college-search').addEventListener('input', renderColleges);
  document.querySelector('#company-search').addEventListener('input', renderCompanies);
  document.querySelector('#students-search').addEventListener('input', renderStudents);
});
