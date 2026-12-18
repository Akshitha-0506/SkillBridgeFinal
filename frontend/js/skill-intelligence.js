document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  const role = Portal.role();
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || role);
  document.querySelectorAll('[data-dashboard-link]').forEach(el => el.href = `${role.toLowerCase()}-dashboard.html`);
  if (role !== 'STUDENT') {
    document.querySelectorAll('[data-student-only]').forEach(el => el.classList.add('hidden'));
    document.querySelector('#proof-role-badge').textContent = 'Mentor / Evaluator Review Queue';
  }

  const loadSkillDna = async () => {
    if (role !== 'STUDENT') return;
    try {
      const dna = await Portal.request('/innovation/skill-dna');
      document.querySelector('#dna-score-badge').textContent = `DNA Index: ${dna.dnaIndex}%`;
      Portal.renderRadarChart(document.querySelector('#skill-dna-radar'), dna.radarAxes || []);
      document.querySelector('#dna-stats').innerHTML = `
        <article class="stat-card"><span>Verified proofs</span><strong>${dna.verifiedProofCount}</strong><span>Mentor approved</span></article>
        <article class="stat-card"><span>Assessment avg</span><strong>${dna.assessmentAverage}%</strong><span>Across tests</span></article>`;
      document.querySelector('#dna-strengths-weaknesses').innerHTML = `
        <p style="margin:10px 0 6px"><strong>Strong skills:</strong> ${(dna.strongSkills || []).map(s => `<span class="skill-chip">${Portal.escape(s)}</span>`).join('') || '<span class="muted">Build evidence to highlight strengths</span>'}</p>
        <p style="margin:6px 0"><strong>Needs focus:</strong> ${(dna.weakSkills || []).map(s => `<span class="skill-chip missing">${Portal.escape(s)}</span>`).join('') || '<span class="muted">No weak skills flagged</span>'}</p>`;
      Portal.renderMetricBars(document.querySelector('#dna-skill-bars'), (dna.skills || []).map(s => ({
        label: `${s.name}${s.verified ? ' ✓ Verified' : ''}`,
        percent: s.score,
        value: `${s.score}%`,
        note: `${s.proficiency || 'INTERMEDIATE'}${s.hasProject ? ' · Used in project' : ''}`
      })));
    } catch (err) {
      document.querySelector('#skill-dna-radar').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`;
    }
  };

  const loadRepairPlans = async () => {
    if (role !== 'STUDENT') return;
    const host = document.querySelector('#repair-plans-list');
    try {
      const plans = await Portal.request('/innovation/skill-repair');
      host.className = '';
      host.innerHTML = plans.length ? plans.map(p => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${p.progressPercent}% complete${p.reassessed ? ' · Reassessed ✓' : ''}</span>
          <h3 style="margin-top:8px">${Portal.escape(p.skillName)}</h3></div>
          <button type="button" class="btn btn-outline btn-sm" data-reassess-plan="${p.id}" data-reassessed="${!p.reassessed}">
            ${p.reassessed ? 'Reassessed ✓' : 'Mark reassessed'}
          </button>
        </div>
        <p><strong>Topics:</strong> ${Portal.escape(p.learningTopics)}</p>
        <p><strong>Weekly goal:</strong> ${Portal.escape(p.weeklyGoal)}<br><strong>Mini project:</strong> ${Portal.escape(p.miniProject)}</p>
        <div class="metric-track" style="margin:10px 0"><i style="width:${p.progressPercent}%"></i></div>
        <div style="display:grid;gap:8px">${(p.tasks || []).map(t => `<label class="quiz-option">
          <input type="checkbox" data-toggle-plan="${p.id}" data-task-index="${t.index}" ${t.done ? 'checked' : ''}>
          <span>${Portal.escape(t.label)}</span></label>`).join('')}</div>
      </article>`).join('') : '<div class="empty">No skill gaps detected — create a custom plan above anytime.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadProofs = async () => {
    const host = document.querySelector('#proof-list');
    try {
      const proofs = await Portal.request('/innovation/skill-proofs');
      host.className = '';
      host.innerHTML = proofs.length ? proofs.map(p => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${Portal.escape(p.proofType)} · ${Portal.escape(p.skillName)}</span>
            <h3 style="margin-top:6px">${Portal.escape(p.title)}</h3>
            <small class="muted">${Portal.escape(p.studentName)} (${Portal.escape(p.branch)})</small></div>
          <span class="status ${p.status === 'VERIFIED' ? 'selected' : p.status === 'REJECTED' ? 'rejected' : ''}">${p.status === 'VERIFIED' ? '✓ VERIFIED' : Portal.escape(p.status)}</span>
        </div>
        <p style="margin:8px 0">${Portal.escape(p.description)}</p>
        ${p.evidenceUrl ? `<a class="text-link" href="${Portal.escape(p.evidenceUrl)}" target="_blank" rel="noopener noreferrer">Open evidence link ↗</a>` : ''}
        ${p.evaluatorFeedback ? `<p class="muted" style="margin-top:6px">Evaluator (${Portal.escape(p.evaluatorName || '')}): ${Portal.escape(p.evaluatorFeedback)}</p>` : ''}
        ${role !== 'STUDENT' && p.status === 'PENDING' ? `<div class="action-inline" style="margin-top:10px">
          <button type="button" class="btn btn-primary btn-sm" data-review-proof="${p.id}" data-review-status="VERIFIED">Approve &amp; Verify</button>
          <button type="button" class="btn btn-outline btn-sm" data-review-proof="${p.id}" data-review-status="REJECTED">Reject</button>
        </div>` : ''}
      </article>`).join('') : '<div class="empty">No proof-of-skill submissions yet.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadRadar = async () => {
    if (role !== 'STUDENT') return;
    const host = document.querySelector('#radar-results');
    host.innerHTML = Portal.loadingHtml('Scanning opportunities…');
    try {
      const params = new URLSearchParams();
      const interests = document.querySelector('#radar-interests').value.trim();
      const loc = document.querySelector('#radar-location').value.trim();
      if (interests) params.set('interests', interests);
      if (loc) params.set('location', loc);
      const data = await Portal.request(`/innovation/opportunity-radar?${params.toString()}`);
      const items = data.items || [];
      host.className = '';
      host.innerHTML = items.length ? items.slice(0, 12).map(item => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${Portal.escape(item.opportunityType)}</span>
            <h3 style="margin-top:6px">${Portal.escape(item.title)}</h3>
            <span class="muted">${Portal.escape(item.companyName)} · ${Portal.escape(item.location)} · ${Portal.escape(item.compensation)}</span></div>
          <span class="badge">${item.matchPercentage}% match</span>
        </div>
        <div class="chips">
          ${(item.matchedSkills || []).map(s => `<span class="skill-chip">${Portal.escape(s)}</span>`).join('')}
          ${(item.missingSkills || []).map(s => `<span class="skill-chip missing">${Portal.escape(s)}</span>`).join('')}
        </div>
        <ul style="margin:6px 0;padding-left:18px;color:#b2bfd7;font-size:.84rem">
          ${(item.reasons || []).map(r => `<li>${Portal.escape(r)}</li>`).join('')}
        </ul>
        <button type="button" class="btn btn-primary btn-sm" data-radar-apply="${item.opportunityType}:${item.opportunityId}">Apply now</button>
      </article>`).join('') : '<div class="empty">No active openings found.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  document.querySelector('#repair-create-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const skillName = e.currentTarget.skillName.value.trim();
    if (!skillName) return;
    try {
      await Portal.request('/innovation/skill-repair', { method: 'POST', body: JSON.stringify({ skillName }) });
      e.currentTarget.reset();
      Portal.toast(`Learning plan ready for ${skillName}`);
      await loadRepairPlans();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#repair-plans-list')?.addEventListener('change', async e => {
    const cb = e.target.closest('[data-toggle-plan]');
    if (!cb) return;
    try {
      await Portal.request(`/innovation/skill-repair/${cb.dataset.togglePlan}`, {
        method: 'PATCH', body: JSON.stringify({ taskIndex: Number(cb.dataset.taskIndex) })
      });
      await loadRepairPlans();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#repair-plans-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-reassess-plan]');
    if (!btn) return;
    try {
      await Portal.request(`/innovation/skill-repair/${btn.dataset.reassessPlan}`, {
        method: 'PATCH', body: JSON.stringify({ reassessed: btn.dataset.reassessed === 'true' })
      });
      await loadRepairPlans();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#proof-submit-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const res = await Portal.handleForm(e.currentTarget, '/innovation/skill-proofs', 'Proof submitted for mentor review');
    if (res) { Portal.toast('Evidence submitted'); await loadProofs(); }
  });

  document.querySelector('#proof-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-review-proof]');
    if (!btn) return;
    const feedback = prompt('Optional evaluator feedback:', btn.dataset.reviewStatus === 'VERIFIED' ? 'Verified practical skill evidence.' : 'Please add clearer demo/code proof.');
    if (feedback === null) return;
    try {
      await Portal.request(`/innovation/skill-proofs/${btn.dataset.reviewProof}/review`, {
        method: 'PATCH', body: JSON.stringify({ status: btn.dataset.reviewStatus, feedback })
      });
      Portal.toast(`Proof ${btn.dataset.reviewStatus.toLowerCase()}`);
      await loadProofs();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#radar-filter-form')?.addEventListener('submit', e => { e.preventDefault(); loadRadar(); });

  document.querySelector('#radar-results')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-radar-apply]');
    if (!btn) return;
    const [opportunityType, id] = btn.dataset.radarApply.split(':');
    btn.disabled = true;
    try {
      await Portal.request('/applications', { method: 'POST', body: JSON.stringify({ opportunityType, opportunityId: Number(id) }) });
      btn.textContent = 'Applied ✓';
      Portal.toast('Application submitted');
    } catch (err) { Portal.toast(err.message); btn.disabled = false; }
  });

  await Promise.all([loadSkillDna(), loadRepairPlans(), loadProofs(), loadRadar()]);
});
