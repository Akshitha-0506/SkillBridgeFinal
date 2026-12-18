document.addEventListener('DOMContentLoaded', () => {
  const data = window.RAMA_DEMO_DATA;
  const roleNames = { college: 'Colleges', student: 'Students', company: 'Companies' };
  const requestedRole = new URLSearchParams(window.location.search).get('role');
  const role = Object.prototype.hasOwnProperty.call(roleNames, requestedRole) ? requestedRole : 'college';
  const title = document.querySelector('.directory-title');
  const cards = document.querySelector('#directory-cards');
  const search = document.querySelector('#directory-search');
  const primary = document.querySelector('#filter-primary');
  const secondary = document.querySelector('#filter-secondary');
  const modal = document.querySelector('#profile-modal');
  const modalBody = document.querySelector('#modal-body');
  const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[char]);
  const distinct = values => [...new Set(values)].sort((a, b) => a.localeCompare(b));
  const setOptions = (select, label, values) => {
    select.innerHTML = `<option value="">All ${escapeHtml(label)}</option>` + values.map(value =>
      `<option value="${escapeHtml(value)}">${escapeHtml(value)}</option>`
    ).join('');
  };
  const aiPhotoFor = (kind, index) => {
    if (kind === 'college') return 'assets/avatars/college-1.jpg';
    if (kind === 'company') return 'assets/avatars/company-1.jpg';
    const pool = ['assets/avatars/student-1.jpg', 'assets/avatars/student-2.jpg', 'assets/avatars/student-3.jpg', 'assets/avatars/student-4.jpg'];
    return pool[Math.abs(Number(index) || 0) % pool.length];
  };
  const cardMarkup = (kind, item, index, subtitle, detail, tags, avatar) => `
    <article class="directory-profile-card">
      <div class="profile-card-top"><img class="profile-avatar" style="object-fit:cover" src="${aiPhotoFor(kind, index)}" alt="${escapeHtml(item)}"><span class="badge">${escapeHtml(subtitle)}</span></div>
      <h2>${escapeHtml(item)}</h2><p>${escapeHtml(detail)}</p>
      <div class="chips">${tags.map(tag => `<span class="chip">${escapeHtml(tag)}</span>`).join('')}</div>
      <button class="btn btn-outline profile-open" type="button" data-profile-index="${index}">View ${kind} profile</button>
    </article>`;
  const studentCollege = student => data.colleges[student.collegeIndex];
  const studentText = student => `${student.id} ${student.name} ${student.email} ${student.department} ${student.year} ${student.placementStatus} ${student.technicalSkills.join(' ')} ${student.programmingLanguages.join(' ')} ${studentCollege(student).name}`.toLowerCase();
  const configureFilters = () => {
    if (role === 'college') {
      setOptions(primary, 'locations', distinct(data.colleges.map(item => item.location)));
      setOptions(secondary, 'departments', distinct(data.colleges.flatMap(item => item.departments)));
      secondary.hidden = false;
    } else if (role === 'student') {
      setOptions(primary, 'departments', distinct(data.students.map(item => item.department)));
      setOptions(secondary, 'placement statuses', distinct(data.students.map(item => item.placementStatus)));
      secondary.hidden = false;
    } else {
      setOptions(primary, 'industries', distinct(data.companies.map(item => item.industry)));
      setOptions(secondary, 'locations', distinct(data.companies.map(item => item.location)));
      secondary.hidden = false;
    }
  };
  const collegeCard = (college, index) => {
    const enrolled = data.students.filter(student => student.collegeIndex === index).length;
    return cardMarkup('college', college.name, index, `${college.placementPercentage}% placement`, `${college.location} · ${college.totalStudents.toLocaleString()} enrolled`, [`${college.departments.length} departments`, `${enrolled} demo profiles`], 'C');
  };
  const studentCard = (student, index) => cardMarkup('student', student.name, index, student.placementStatus, `${student.department} · Year ${student.year} · ${studentCollege(student).name}`, [`CGPA ${student.cgpa}`, ...student.technicalSkills.slice(0, 2)], student.avatar);
  const companyCard = (company, index) => cardMarkup('company', company.name, index, company.industry, `${company.location} · ${company.vacancies} sample vacancies`, company.requiredSkills.slice(0, 3), company.logo);
  const render = () => {
    const query = search.value.trim().toLowerCase();
    const first = primary.value;
    const second = secondary.value;
    let markup = '';
    if (role === 'college') {
      const filtered = data.colleges.map((item, index) => ({ item, index })).filter(({ item }) => {
        const haystack = `${item.name} ${item.id} ${item.location} ${item.departments.join(' ')} ${item.technologies.join(' ')}`.toLowerCase();
        return haystack.includes(query) && (!first || item.location === first) && (!second || item.departments.includes(second));
      });
      markup = filtered.map(({ item, index }) => collegeCard(item, index)).join('');
    } else if (role === 'student') {
      const filtered = data.students.map((item, index) => ({ item, index })).filter(({ item }) =>
        studentText(item).includes(query) && (!first || item.department === first) && (!second || item.placementStatus === second)
      );
      markup = filtered.map(({ item, index }) => studentCard(item, index)).join('');
    } else {
      const filtered = data.companies.map((item, index) => ({ item, index })).filter(({ item }) => {
        const haystack = `${item.name} ${item.id} ${item.industry} ${item.location} ${item.about} ${item.requiredSkills.join(' ')} ${item.roles.map(entry => entry.title).join(' ')}`.toLowerCase();
        return haystack.includes(query) && (!first || item.industry === first) && (!second || item.location === second);
      });
      markup = filtered.map(({ item, index }) => companyCard(item, index)).join('');
    }
    cards.innerHTML = markup || '<div class="empty directory-empty">No profiles match those filters. Try broadening your search.</div>';
  };
  const stats = () => {
    if (role === 'college') return [
      ['Colleges', data.colleges.length, 'Telangana institutions'],
      ['Demo students', data.students.length, 'Across 10 colleges'],
      ['Departments', distinct(data.colleges.flatMap(item => item.departments)).length, 'Available study areas'],
      ['Avg. placement', `${Math.round(data.colleges.reduce((sum, item) => sum + item.placementPercentage, 0) / data.colleges.length)}%`, 'Reported sample rate']
    ];
    if (role === 'student') return [
      ['Student profiles', data.students.length, 'Preloaded fictional records'],
      ['Available', data.students.filter(item => item.placementStatus === 'Available').length, 'Seeking opportunities'],
      ['Placed', data.students.filter(item => item.placementStatus === 'Placed').length, 'Sample status'],
      ['Departments', distinct(data.students.map(item => item.department)).length, 'Represented']
    ];
    return [
      ['Companies', data.companies.length, 'Illustrative profiles'],
      ['Job openings', data.companies.reduce((sum, item) => sum + item.roles.length, 0), 'Sample job roles'],
      ['Vacancies', data.companies.reduce((sum, item) => sum + item.vacancies, 0), 'Illustrative only'],
      ['Industries', distinct(data.companies.map(item => item.industry)).length, 'Company sectors']
    ];
  };
  const list = role === 'college' ? data.colleges : role === 'student' ? data.students : data.companies;
  const openProfile = index => {
    if (role === 'college') {
      const college = data.colleges[index];
      const enrolled = data.students.filter(student => student.collegeIndex === index);
      modalBody.innerHTML = `<span class="eyebrow">College profile · ${escapeHtml(college.id)}</span><h2 id="modal-title">${escapeHtml(college.name)}</h2><p>${escapeHtml(college.location)}</p><div class="profile-facts"><span><strong>${college.totalStudents.toLocaleString()}</strong> total students</span><span><strong>${college.placementPercentage}%</strong> placement rate</span><span><strong>${enrolled.length}</strong> sample profiles</span></div><h3>Departments</h3><div class="chips">${college.departments.map(value => `<span class="chip">${escapeHtml(value)}</span>`).join('')}</div><h3>Available skills and technologies</h3><div class="chips">${college.technologies.map(value => `<span class="chip">${escapeHtml(value)}</span>`).join('')}</div><h3>Registered demo students</h3><div class="student-list">${enrolled.map(student => `<div><span class="profile-avatar student-avatar">${escapeHtml(student.avatar)}</span><span><strong>${escapeHtml(student.name)}</strong><small>${escapeHtml(student.department)} · Year ${student.year}</small></span><span class="status">${escapeHtml(student.placementStatus)}</span></div>`).join('')}</div><p class="demo-disclaimer">Sample contact: ${escapeHtml(college.contactEmail)}</p>`;
    } else if (role === 'student') {
      const student = data.students[index];
      modalBody.innerHTML = `<span class="eyebrow">Student profile · ${escapeHtml(student.id)}</span><div class="student-modal-heading"><span class="profile-avatar student-avatar">${escapeHtml(student.avatar)}</span><div><h2 id="modal-title">${escapeHtml(student.name)}</h2><p>${escapeHtml(student.department)} · Year ${student.year}</p></div></div><div class="profile-facts"><span><strong>${student.cgpa}</strong> CGPA</span><span><strong>${escapeHtml(student.placementStatus)}</strong> status</span><span><strong>${escapeHtml(studentCollege(student).name)}</strong> college</span></div><p>Fictional demo contact: ${escapeHtml(student.email)}</p><h3>Technical skills</h3><div class="chips">${student.technicalSkills.map(value => `<span class="chip">${escapeHtml(value)}</span>`).join('')}</div><h3>Programming languages</h3><div class="chips">${student.programmingLanguages.map(value => `<span class="chip">${escapeHtml(value)}</span>`).join('')}</div><h3>Projects</h3><ul>${student.projects.map(value => `<li>${escapeHtml(value)}</li>`).join('')}</ul><h3>Certifications</h3><ul>${student.certifications.map(value => `<li>${escapeHtml(value)}</li>`).join('')}</ul><p class="demo-disclaimer">This is a fictional demonstration student profile and does not represent a real person.</p>`;
    } else {
      const company = data.companies[index];
      modalBody.innerHTML = `<span class="eyebrow">Company profile · ${escapeHtml(company.id)}</span><div class="company-modal-heading"><span class="profile-avatar company-avatar">${escapeHtml(company.logo)}</span><div><h2 id="modal-title">${escapeHtml(company.name)}</h2><p>${escapeHtml(company.industry)} · ${escapeHtml(company.location)}</p></div></div><p>${escapeHtml(company.about)}</p><div class="profile-facts"><span><strong>${company.vacancies}</strong> sample vacancies</span><span><strong>${escapeHtml(company.salaryPackage)}</strong> package</span><span><strong>${company.roles.length}</strong> sample roles</span></div><h3>Required skills</h3><div class="chips">${company.requiredSkills.map(value => `<span class="chip">${escapeHtml(value)}</span>`).join('')}</div><h3>Sample job opportunities</h3><div class="student-list">${company.roles.map(item => `<div><span class="profile-avatar company-avatar">${escapeHtml(company.logo)}</span><span><strong>${escapeHtml(item.title)}</strong><small>${item.openings} illustrative openings</small></span></div>`).join('')}</div><h3>Eligibility</h3><p>${escapeHtml(company.eligibility)}</p><p class="demo-disclaimer">Sample contact: ${escapeHtml(company.contactEmail)} · No official affiliation or live vacancy is implied.</p>`;
    }
    modal.showModal();
  };

  title.textContent = `Explore ${roleNames[role]}`;
  document.querySelector('#directory-description').textContent = role === 'college'
    ? 'Search 10 Telangana college profiles and open each profile to view its student list.'
    : role === 'student'
      ? 'Search and filter 50 fictional student profiles by college, skills, study area and placement status.'
      : 'Explore three illustrative employer profiles with sample roles, skills and eligibility information.';
  document.title = `SkillBridge ${roleNames[role]} Directory`;
  document.querySelectorAll('[data-role-link]').forEach(link => link.classList.toggle('active', link.dataset.roleLink === role));
  document.querySelector('#directory-stats').innerHTML = stats().map(([label, value, note]) =>
    `<article class="stat-card"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong><span>${escapeHtml(note)}</span></article>`
  ).join('');
  configureFilters();
  search.placeholder = role === 'college' ? 'Search college, location, department or technology'
    : role === 'student' ? 'Search name, college, department, skill or project'
      : 'Search company, industry, location, role or skill';
  render();
  search.addEventListener('input', render);
  primary.addEventListener('change', render);
  secondary.addEventListener('change', render);
  cards.addEventListener('click', event => {
    const button = event.target.closest('[data-profile-index]');
    if (button) openProfile(Number(button.dataset.profileIndex));
  });
  modal.querySelector('.modal-close').addEventListener('click', () => modal.close());
  modal.addEventListener('click', event => {
    if (event.target === modal) modal.close();
  });
});
