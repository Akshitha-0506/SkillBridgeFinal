document.addEventListener('DOMContentLoaded', async () => {
  const applicationsPage = document.querySelector('#application-rows');
  if (applicationsPage) {
    if (!Portal.requireAuth()) return;
    document.querySelectorAll('[data-dashboard-link]').forEach(link => link.href = `${Portal.role().toLowerCase()}-dashboard.html`);
    const role = Portal.role();
    const renderApplications = async () => {
      try {
        const [applications, notifications] = await Promise.all([Portal.request('/applications'), Portal.request('/notifications')]);
        const company = role === 'COMPANY';
        document.querySelector('#applications-heading').textContent = role === 'COLLEGE' ? 'Student applications' : company ? 'Candidate applications' : 'Your applications';
        document.querySelector('#application-head').innerHTML = `<tr>${company || role === 'COLLEGE' ? '<th>Student</th><th>College</th>' : ''}<th>Opportunity</th><th>Type</th><th>Applied</th><th>Status</th>${company ? '<th>Update</th>' : ''}</tr>`;
        document.querySelector('#application-rows').innerHTML = applications.length ? applications.map(app =>
          `<tr>${company || role === 'COLLEGE' ? `<td><strong>${Portal.escape(app.studentName)}</strong><br><span class="muted">${Portal.escape(app.studentEmail)}</span></td><td>${Portal.escape(app.collegeName)}</td>` : ''}<td>${Portal.escape(app.opportunityTitle)}</td><td>${Portal.escape(app.opportunityType)}</td><td>${new Date(app.appliedAt).toLocaleDateString()}</td><td><span class="status ${app.status.toLowerCase()}">${Portal.escape(app.status)}</span></td>${company ? `<td><div style="display:flex;gap:6px"><select class="search-input" data-status="${app.id}" style="width:auto;padding:6px">${['APPLIED','UNDER_REVIEW','SHORTLISTED','INTERVIEW','SELECTED','REJECTED'].map(s => `<option ${app.status === s ? 'selected' : ''}>${s}</option>`).join('')}</select><button class="btn btn-primary btn-sm" data-update="${app.id}">Save</button></div></td>` : ''}</tr>`
        ).join('') : `<tr><td class="empty" colspan="${company ? 7 : 5}">${role === 'STUDENT' ? 'You have not applied to any opportunities yet.' : 'No applications to display yet.'}</td></tr>`;
        document.querySelector('#notification-list').innerHTML = notifications.length ? notifications.map(notification =>
          `<div class="skill-row"><span>${Portal.escape(notification.message)}</span><time class="muted">${new Date(notification.createdAt).toLocaleString()}</time></div>`
        ).join('') : '<div class="empty">No notifications yet.</div>';
      } catch (error) { document.querySelector('#application-rows').innerHTML = `<tr><td class="empty">${Portal.escape(error.message)}</td></tr>`; }
    };
    document.querySelector('#refresh-applications').addEventListener('click', renderApplications);
    document.querySelector('#application-rows').addEventListener('click', async event => {
      const button = event.target.closest('[data-update]');
      if (!button) return;
      const id = button.dataset.update;
      const status = document.querySelector(`[data-status="${id}"]`).value;
      button.disabled = true;
      try { await Portal.request(`/applications/${id}`, { method: 'PATCH', body: JSON.stringify({ status }) }); Portal.toast('Application status updated'); renderApplications(); }
      catch (error) { Portal.toast(error.message); button.disabled = false; }
    });
    renderApplications();
    return;
  }

  if (!Portal.requireAuth()) return;
  document.querySelectorAll('[data-dashboard-link]').forEach(link => link.href = `${Portal.role().toLowerCase()}-dashboard.html`);
  const isCompany = Portal.role() === 'COMPANY';
  if (isCompany) document.querySelector('#create-opportunity').classList.remove('hidden');
  let items = [];
  const render = () => {
    const query = document.querySelector('#opportunity-search').value.trim().toLowerCase();
    const filtered = items.filter(item => `${item.title} ${item.companyName} ${item.requiredSkills} ${item.eligibleBranches} ${item.location}`.toLowerCase().includes(query));
    document.querySelector('#opportunities-list').innerHTML = filtered.length ? filtered.map(item =>
      `<article class="opportunity"><div class="opportunity-top"><div><h3>${Portal.escape(item.title)}</h3><span class="muted">${Portal.escape(item.companyName)} · ${Portal.escape(item.location)}</span></div><span class="badge">${Portal.escape(item.salaryPackage)}</span></div><div class="chips">${item.requiredSkills.split(',').map(s => `<span class="chip">${Portal.escape(s.trim())}</span>`).join('')}</div><p>${Portal.escape(item.description)}</p><p class="muted">${Portal.escape(item.qualification)} · Eligible: ${Portal.escape(item.eligibleBranches)}${item.minCgpa ? ` · Min CGPA ${item.minCgpa}` : ''}${item.maxBacklogs != null ? ` · Max backlogs ${item.maxBacklogs}` : ''} · Apply by ${Portal.escape(item.deadline)}</p>${Portal.role() === 'STUDENT' ? `<button class="btn btn-primary btn-sm" data-apply="${item.id}">Apply now</button>` : ''}</article>`
    ).join('') : '<div class="panel empty">No placements match your search.</div>';
  };
  const load = async () => {
    try { items = await Portal.request('/placements'); render(); }
    catch (error) { document.querySelector('#opportunities-list').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };
  document.querySelector('#opportunity-search').addEventListener('input', render);
  document.querySelector('#opportunities-list').addEventListener('click', async event => {
    const button = event.target.closest('[data-apply]');
    if (!button) return;
    button.disabled = true;
    try { await Portal.request('/applications', { method: 'POST', body: JSON.stringify({ opportunityType: 'PLACEMENT', opportunityId: Number(button.dataset.apply) }) }); Portal.toast('Your placement application was submitted'); button.textContent = 'Applied'; }
    catch (error) { Portal.toast(error.message); button.disabled = false; }
  });
  document.querySelector('#opportunity-form').addEventListener('submit', async event => {
    event.preventDefault();
    const data = Portal.formData(event.currentTarget);
    for (const k of ['minCgpa', 'maxBacklogs', 'graduationYear']) {
      if (data[k] === '') delete data[k];
      else if (data[k] !== undefined) data[k] = Number(data[k]);
    }
    const result = await Portal.handleForm(event.currentTarget, '/placements', 'Placement published', data);
    if (result) {
      Portal.toast(`Placement published · Notified ${result.notifiedEligibleCount ?? 0} eligible students`);
      load();
    }
  });
  load();
});
