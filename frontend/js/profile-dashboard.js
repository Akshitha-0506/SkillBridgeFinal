document.addEventListener('DOMContentLoaded', async () => {
  const dashboard = document.querySelector('[data-dashboard]');
  const profileCard = document.querySelector('[data-profile-card]');
  if (!dashboard || !profileCard || !Portal.requireAuth(dashboard.dataset.dashboard)) return;

  const role = dashboard.dataset.dashboard;
  const dialog = document.querySelector('#profile-editor');
  const form = document.querySelector('#profile-editor-form');
  let profile;

  const details = entries => entries.map(([label, value]) =>
    `<div class="profile-fact"><span>${Portal.escape(label)}</span><strong>${Portal.escape(value || 'Not added')}</strong></div>`
  ).join('');

  const renderProfile = data => {
    profile = data;
    const name = data.fullName || data.companyName || data.collegeName || 'Profile';
    const imageUrl = Portal.aiAvatar(role, name, data.profilePhotoUrl || data.logoUrl);
    const avatar = `<img class="profile-avatar-large" data-profile-image src="${Portal.escape(imageUrl)}" alt="${Portal.escape(name)}">`;
    const miniImg = document.querySelector('.profile-mini .profile-dot-img');
    if (miniImg) miniImg.src = imageUrl;

    let rows;
    if (role === 'STUDENT') {
      rows = [
        ['Student ID', data.rollNumber], ['Email', data.email], ['Phone', data.phoneNumber],
        ['College', data.collegeName], ['Department', data.department || data.branch],
        ['Course', data.course], ['Year', data.yearOfStudy ? `Year ${data.yearOfStudy}` : null],
        ['CGPA', data.cgpa], ['Skills', (data.skills || []).join(', ')]
      ];
    } else if (role === 'COMPANY') {
      rows = [
        ['Email', data.email], ['Phone', data.contactNumber], ['Location', data.location],
        ['Website', data.website], ['Industry', data.industryType]
      ];
    } else {
      rows = [
        ['College ID', data.collegeId], ['Email', data.email], ['Phone', data.contactNumber],
        ['Address', data.address], ['Website', data.website], ['University', data.universityName]
      ];
    }

    const departments = role === 'COLLEGE' && data.departments?.length
      ? `<div class="profile-departments"><span>Departments</span><div class="chips">${data.departments
          .map(item => `<span class="chip">${Portal.escape(item.name)}</span>`).join('')}</div></div>`
      : '';
    const description = data.description
      ? `<p class="profile-description">${Portal.escape(data.description)}</p>` : '';

    profileCard.innerHTML = `<div class="profile-summary">${avatar}<div class="profile-summary-main">
      <div class="profile-title"><div><h2>${Portal.escape(name)}</h2><span class="badge">${data.demoData ? 'DEMO SAMPLE · ' : ''}${Portal.escape(role.toLowerCase())} profile</span></div>
      <button class="btn btn-outline btn-sm" type="button" data-edit-profile>Edit profile</button></div>
      ${description}<div class="profile-facts">${details(rows)}</div>${departments}</div></div>`;

    const image = profileCard.querySelector('[data-profile-image]');
    image?.addEventListener('error', () => {
      const fallback = document.createElement('span');
      fallback.className = 'profile-avatar-large profile-avatar-fallback';
      fallback.setAttribute('aria-hidden', 'true');
      fallback.textContent = name.slice(0, 1).toUpperCase();
      image.replaceWith(fallback);
    }, { once: true });

    profileCard.querySelector('[data-edit-profile]').addEventListener('click', openEditor);
  };

  const fields = {
    STUDENT: [
      ['fullName', 'Full name', 'text', profile => profile.fullName, true],
      ['phoneNumber', 'Phone number', 'tel', profile => profile.phoneNumber, true],
      ['department', 'Department', 'text', profile => profile.department || profile.branch, true],
      ['course', 'Course', 'text', profile => profile.course, false],
      ['yearOfStudy', 'Year of study', 'number', profile => profile.yearOfStudy, true],
      ['cgpa', 'CGPA (0–10)', 'number', profile => profile.cgpa, false],
      ['profilePhotoUrl', 'Profile photo URL (HTTPS)', 'url', profile => profile.profilePhotoUrl, false]
    ],
    COMPANY: [
      ['companyName', 'Company name', 'text', profile => profile.companyName, true],
      ['industryType', 'Industry', 'text', profile => profile.industryType, true],
      ['location', 'Location', 'text', profile => profile.location, true],
      ['website', 'Website', 'url', profile => profile.website, false],
      ['contactNumber', 'Phone number', 'tel', profile => profile.contactNumber, true],
      ['description', 'Company description', 'textarea', profile => profile.description, false],
      ['logoUrl', 'Company logo URL (HTTPS)', 'url', profile => profile.logoUrl, false]
    ],
    COLLEGE: [
      ['universityName', 'University', 'text', profile => profile.universityName, true],
      ['address', 'Address', 'text', profile => profile.address, true],
      ['contactNumber', 'Phone number', 'tel', profile => profile.contactNumber, true],
      ['website', 'Website', 'url', profile => profile.website, false],
      ['description', 'College information', 'textarea', profile => profile.description, false],
      ['logoUrl', 'College logo URL (HTTPS)', 'url', profile => profile.logoUrl, false]
    ]
  };

  function openEditor() {
    const selected = fields[role];
    const photoField = role === 'STUDENT' ? 'profilePhotoUrl' : 'logoUrl';
    const avatarChoices = [
      'assets/avatars/student-1.jpg', 'assets/avatars/student-2.jpg',
      'assets/avatars/student-3.jpg', 'assets/avatars/student-4.jpg',
      'assets/avatars/college-1.jpg', 'assets/avatars/company-1.jpg'
    ];
    const currentPhoto = profile[photoField] || Portal.aiAvatar(role, profile.fullName || profile.companyName || profile.collegeName);
    form.innerHTML = `<div class="profile-editor-grid">${selected.map(([name, label, type, getter, required]) => {
      const value = getter(profile) ?? '';
      const isPhoto = name === photoField;
      const control = type === 'textarea'
        ? `<textarea name="${name}" maxlength="3000">${Portal.escape(value)}</textarea>`
        : `<input name="${name}" type="${isPhoto ? 'text' : type}" value="${Portal.escape(value)}" ${name === 'yearOfStudy' ? 'step="1" min="1" max="8"' : name === 'cgpa' ? 'step="0.01" min="0" max="10"' : ''} ${required ? 'required' : ''}>`;
      return `<label class="field${type === 'textarea' || isPhoto ? ' profile-editor-full' : ''}"><span>${label}</span>${control}</label>`;
    }).join('')}
      <div class="field profile-editor-full"><span>Choose an AI profile photo</span>
        <div class="avatar-picker">${avatarChoices.map(src => `
          <button type="button" class="avatar-option ${currentPhoto === src ? 'selected' : ''}" data-pick-avatar="${src}">
            <img src="${src}" alt="AI avatar option">
          </button>`).join('')}</div></div></div>
      <p class="muted profile-editor-note">Email and account identifiers are read-only to protect sign-in and existing records.</p>
      <div class="profile-editor-actions"><button class="btn btn-outline" type="button" data-close-editor>Cancel</button>
      <button class="btn btn-primary" type="submit">Save changes</button></div>
      <div class="notice hidden" data-profile-message role="status"></div>`;
    form.querySelectorAll('[data-pick-avatar]').forEach(btn => {
      btn.addEventListener('click', () => {
        const input = form.querySelector(`[name="${photoField}"]`);
        if (input) input.value = btn.dataset.pickAvatar;
        form.querySelectorAll('[data-pick-avatar]').forEach(b => b.classList.remove('selected'));
        btn.classList.add('selected');
      });
    });
    form.querySelector('[data-close-editor]').addEventListener('click', () => dialog.close());
    dialog.showModal();
  }

  form.addEventListener('submit', async event => {
    event.preventDefault();
    const message = form.querySelector('[data-profile-message]');
    const saveButton = form.querySelector('[type=submit]');
    const body = Object.fromEntries(new FormData(form).entries());
    for (const key of ['yearOfStudy', 'cgpa']) {
      if (body[key] === '') delete body[key];
      else if (body[key] !== undefined) body[key] = Number(body[key]);
    }
    saveButton.disabled = true;
    saveButton.textContent = 'Saving…';
    try {
      const updated = await Portal.request('/profile', { method: 'PUT', body: JSON.stringify(body) });
      renderProfile(updated);
      dialog.close();
      Portal.toast('Profile updated');
    } catch (error) {
      message.textContent = error.message;
      message.className = 'notice error';
    } finally {
      saveButton.disabled = false;
      saveButton.textContent = 'Save changes';
    }
  });

  try {
    renderProfile(await Portal.request('/profile'));
  } catch (error) {
    profileCard.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
  }

  if (role === 'COMPANY') loadCompanyOpportunities();
  if (role === 'COLLEGE') loadCollegeApplications();

  async function loadCompanyOpportunities() {
    const container = document.querySelector('#company-opportunities');
    if (!container) return;
    try {
      const data = await Portal.request('/company/opportunities');
      const opportunities = [
        ...(data.placements || []).map(item => ({ ...item, type: 'Placement' })),
        ...(data.internships || []).map(item => ({ ...item, type: 'Internship' }))
      ];
      container.innerHTML = opportunities.length ? opportunities.map(item =>
        `<article class="opportunity"><div class="opportunity-top"><div><span class="badge">${item.type}</span>
        <h3>${Portal.escape(item.title)}</h3></div><span class="muted">Apply by ${Portal.escape(item.deadline)}</span></div>
        <p>${Portal.escape(item.description || '')}</p></article>`
      ).join('') : '<div class="empty">Your posted internships and placements will appear here.</div>';
    } catch (error) {
      container.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
    }
  }

  async function loadCollegeApplications() {
    const container = document.querySelector('#college-applications');
    if (!container) return;
    try {
      const applications = await Portal.request('/applications');
      container.innerHTML = applications.length
        ? `<div class="table-wrap"><table><thead><tr><th>Student</th><th>Opportunity</th><th>Type</th><th>Status</th></tr></thead><tbody>
          ${applications.slice(0, 8).map(item => `<tr><td>${Portal.escape(item.studentName)}</td>
          <td>${Portal.escape(item.opportunityTitle || 'Opportunity')}</td><td>${Portal.escape(item.opportunityType)}</td>
          <td><span class="status ${Portal.escape(item.status.toLowerCase())}">${Portal.escape(item.status)}</span></td></tr>`).join('')}
          </tbody></table></div>`
        : '<div class="empty">Student application and placement outcomes will appear here.</div>';
    } catch (error) {
      container.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
    }
  }
});
