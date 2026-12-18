document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  document.querySelectorAll('[data-dashboard-link]').forEach(link => link.href = `${Portal.role().toLowerCase()}-dashboard.html`);
  const isCompany = Portal.role() === 'COMPANY';
  const formPanel = document.querySelector('#create-opportunity');
  if (isCompany) formPanel.classList.remove('hidden');
  let items = [];
  const render = () => {
    const query = document.querySelector('#opportunity-search').value.trim().toLowerCase();
    const skill = document.querySelector('#skill-filter').value.toLowerCase();
    const filtered = items.filter(item => `${item.title} ${item.companyName} ${item.requiredSkills}`.toLowerCase().includes(query)
      && (!skill || item.requiredSkills.toLowerCase().includes(skill)));
    document.querySelector('#opportunities-list').innerHTML = filtered.length ? filtered.map(item => {
      const tags = item.requiredSkills.split(',').map(s => `<span class="chip">${Portal.escape(s.trim())}</span>`).join('');
      return `<article class="opportunity"><div class="opportunity-top"><div><h3>${Portal.escape(item.title)}</h3><span class="muted">${Portal.escape(item.companyName)} · ${Portal.escape(item.duration)}${item.stipend ? ` · ${Portal.escape(item.stipend)}` : ''}</span></div><span class="badge">Apply by ${Portal.escape(item.deadline)}</span></div><div class="chips">${tags}</div><p>${Portal.escape(item.description)}</p><p class="muted">Eligibility: ${Portal.escape(item.eligibility)}${item.minCgpa ? ` · Min CGPA ${item.minCgpa}` : ''}</p>${Portal.role() === 'STUDENT' ? `<button class="btn btn-primary btn-sm" data-apply="${item.id}">Apply now</button>` : ''}</article>`;
    }).join('') : '<div class="panel empty">No internships match your search.</div>';
  };
  const load = async () => {
    try {
      items = await Portal.request('/internships');
      const skills = [...new Set(items.flatMap(item => item.requiredSkills.split(',').map(skill => skill.trim())).filter(Boolean))].sort();
      document.querySelector('#skill-filter').innerHTML = '<option value="">All skills</option>' + skills.map(skill => `<option>${Portal.escape(skill)}</option>`).join('');
      render();
    } catch (error) { document.querySelector('#opportunities-list').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };
  document.querySelector('#opportunity-search').addEventListener('input', render);
  document.querySelector('#skill-filter').addEventListener('change', render);
  document.querySelector('#opportunities-list').addEventListener('click', async event => {
    const button = event.target.closest('[data-apply]');
    if (!button) return;
    button.disabled = true;
    try { await Portal.request('/applications', { method: 'POST', body: JSON.stringify({ opportunityType: 'INTERNSHIP', opportunityId: Number(button.dataset.apply) }) }); Portal.toast('Your internship application was submitted'); button.textContent = 'Applied'; }
    catch (error) { Portal.toast(error.message); button.disabled = false; }
  });
  document.querySelector('#opportunity-form').addEventListener('submit', async event => {
    event.preventDefault();
    const data = Portal.formData(event.currentTarget);
    if (data.minCgpa === '') delete data.minCgpa;
    else if (data.minCgpa !== undefined) data.minCgpa = Number(data.minCgpa);
    const result = await Portal.handleForm(event.currentTarget, '/internships', 'Internship published', data);
    if (result) {
      Portal.toast(`Internship published · Notified ${result.notifiedEligibleCount ?? 0} eligible students`);
      load();
    }
  });
  load();
});
