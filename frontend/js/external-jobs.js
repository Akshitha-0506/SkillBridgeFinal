document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('STUDENT')) return;
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || 'Student');

  const searchInput = document.querySelector('#ext-search');
  const sourceSelect = document.querySelector('#ext-source');
  const typeSelect = document.querySelector('#ext-type');
  let jobs = [];

  const loadTracked = async () => {
    try {
      const tracked = await Portal.request('/external-jobs/tracked');
      document.querySelector('#tracked-count-badge').textContent = `${tracked.length} tracked`;
      const host = document.querySelector('#tracked-jobs-list');
      if (!tracked.length) {
        host.className = 'empty';
        host.textContent = 'Track any external job above to monitor your off-campus applications here.';
        return;
      }
      host.className = 'table-wrap';
      host.innerHTML = `<table><thead><tr><th>Role</th><th>Company</th><th>Portal</th><th>Type</th><th>Status</th><th>Tracked</th></tr></thead><tbody>
        ${tracked.map(t => `<tr>
          <td><strong>${Portal.escape(t.title)}</strong></td>
          <td>${Portal.escape(t.companyName)}</td>
          <td><span class="portal-pill ${Portal.escape(t.portalName.toLowerCase())}">${Portal.escape(t.portalName)}</span></td>
          <td>${Portal.escape(t.jobType || 'Job')}</td>
          <td><span class="status">${Portal.escape(t.status)}</span></td>
          <td>${new Date(t.trackedAt).toLocaleDateString()}</td>
        </tr>`).join('')}</tbody></table>`;
    } catch (error) {
      document.querySelector('#tracked-jobs-list').textContent = error.message;
    }
  };

  const loadJobs = async () => {
    const params = new URLSearchParams();
    if (sourceSelect.value) params.set('source', sourceSelect.value);
    if (typeSelect.value) params.set('type', typeSelect.value);
    if (searchInput.value.trim()) params.set('q', searchInput.value.trim());
    try {
      const data = await Portal.request(`/external-jobs?${params.toString()}`);
      jobs = data.jobs || [];
      const host = document.querySelector('#external-jobs-list');
      if (!jobs.length) {
        host.className = 'empty';
        host.textContent = 'No external openings match those filters.';
        return;
      }
      host.className = '';
      host.innerHTML = jobs.map(job => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div>
            <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-bottom:6px">
              <span class="portal-pill ${Portal.escape(job.portalName.toLowerCase())}">${Portal.escape(job.portalName)}</span>
              <span class="badge">${Portal.escape(job.jobType)}</span>
              <span class="muted">${Portal.escape(job.postedAgo)}</span>
            </div>
            <h3>${Portal.escape(job.title)}</h3>
            <span class="muted">${Portal.escape(job.companyName)} · ${Portal.escape(job.location)} · ${Portal.escape(job.compensation)}</span>
          </div>
          <div style="text-align:right">
            <span class="badge">${job.matchPercentage}% AI match</span>
          </div>
        </div>
        <div class="chips">
          ${(job.matchedSkills || []).map(s => `<span class="skill-chip">${Portal.escape(s)}</span>`).join('')}
          ${(job.missingSkills || []).map(s => `<span class="skill-chip missing">${Portal.escape(s)}</span>`).join('')}
        </div>
        <div style="display:flex;gap:10px;flex-wrap:wrap">
          <a class="btn btn-primary btn-sm" href="${Portal.escape(job.applyUrl)}" target="_blank" rel="noopener noreferrer">Apply on ${Portal.escape(job.portalName)} ↗</a>
          <button type="button" class="btn btn-outline btn-sm" data-track-id="${Portal.escape(job.externalId)}" ${job.tracked ? 'disabled' : ''}>
            ${job.tracked ? 'Tracked ✓' : 'Track in SkillBridge'}
          </button>
        </div>
      </article>`).join('');
    } catch (error) {
      document.querySelector('#external-jobs-list').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
    }
  };

  document.querySelector('#external-jobs-list').addEventListener('click', async event => {
    const btn = event.target.closest('[data-track-id]');
    if (!btn) return;
    const job = jobs.find(j => j.externalId === btn.dataset.trackId);
    if (!job) return;
    btn.disabled = true;
    try {
      await Portal.request('/external-jobs/track', {
        method: 'POST',
        body: JSON.stringify({
          externalId: job.externalId,
          portalName: job.portalName,
          title: job.title,
          companyName: job.companyName,
          location: job.location,
          jobType: job.jobType,
          applyUrl: job.applyUrl,
          status: 'APPLIED_EXTERNAL'
        })
      });
      btn.textContent = 'Tracked ✓';
      Portal.toast(`Tracked ${job.title} from ${job.portalName}`);
      await loadTracked();
    } catch (error) {
      Portal.toast(error.message);
      btn.disabled = false;
    }
  });

  searchInput.addEventListener('input', loadJobs);
  sourceSelect.addEventListener('change', loadJobs);
  typeSelect.addEventListener('change', loadJobs);
  await Promise.all([loadJobs(), loadTracked()]);
});
