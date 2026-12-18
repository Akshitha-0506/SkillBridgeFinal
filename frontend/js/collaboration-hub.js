document.addEventListener('DOMContentLoaded', async () => {
  const sharedToken = new URLSearchParams(window.location.search).get('passport');
  const renderPassport = data => {
    const st = data.student || {};
    document.querySelector('#passport-badge').textContent = `${st.verificationStatus || 'VERIFIED'} · Share ready`;
    document.querySelector('#passport-content').className = '';
    document.querySelector('#passport-content').innerHTML = `
      <div class="panel-head" style="margin-bottom:10px">
        <div><h2 style="margin:0">${Portal.escape(st.fullName || 'Student')}</h2>
          <p class="muted" style="margin:4px 0">${Portal.escape(st.collegeName || '')} · ${Portal.escape(st.branch || '')} · Year ${st.yearOfStudy || ''} · CGPA ${st.cgpa ?? '—'}</p></div>
        <span class="badge">${Portal.escape(st.placementStatus || 'AVAILABLE')}</span>
      </div>
      <div class="dash-columns">
        <div>
          <h4>Verified skills (Proof-of-Skill approved)</h4>
          <div class="chips">${(data.verifiedSkills || []).map(s => `<span class="skill-chip">✓ ${Portal.escape(s)}</span>`).join('') || '<span class="muted">No verified proofs yet</span>'}</div>
          <h4>All recorded skills</h4>
          <div class="chips">${(data.allSkills || []).map(s => `<span class="chip">${Portal.escape(s)}</span>`).join('') || '<span class="muted">None</span>'}</div>
          <h4>Projects (${(data.projects || []).length})</h4>
          ${(data.projects || []).map(p => `<div class="skill-row"><div><strong>${Portal.escape(p.title)}</strong><br><small class="muted">${Portal.escape(p.technologies || '')} — ${Portal.escape(p.summary)}</small></div></div>`).join('') || '<p class="muted">No projects yet</p>'}
        </div>
        <div>
          <h4>Certifications &amp; achievements</h4>
          ${(data.certifications || []).map(c => `<div class="skill-row"><span>${Portal.escape(c.title)}</span><small class="muted">${Portal.escape(c.issuer)}</small></div>`).join('') || '<p class="muted">No certifications yet</p>'}
          ${(data.achievements || []).map(a => `<div class="skill-row"><span>${Portal.escape(a.title)} (${Portal.escape(a.category)})</span><strong>${Portal.escape(a.scoreOrRank || '')}</strong></div>`).join('')}
          <h4 style="margin-top:12px">Assessments &amp; mentor feedback</h4>
          ${(data.assessments || []).slice(0, 4).map(a => `<div class="skill-row"><span>${Portal.escape(a.title)}</span><strong>${a.percentage}%</strong></div>`).join('') || '<p class="muted">No assessments yet</p>'}
          ${(data.mentorFeedback || []).slice(0, 3).map(m => `<div class="skill-row"><span>${Portal.escape(m.mentorName)}: ${Portal.escape(m.notes)}</span></div>`).join('')}
        </div>
      </div>`;
  };

  if (sharedToken && !Portal.token()) {
    document.querySelectorAll('[data-auth-only],[data-student-only]').forEach(el => el.classList.add('hidden'));
    try {
      const data = await Portal.request(`/innovation/passport/share/${encodeURIComponent(sharedToken)}`);
      renderPassport(data);
    } catch (err) {
      document.querySelector('#passport-content').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`;
    }
    return;
  }

  if (!Portal.requireAuth()) return;
  const role = Portal.role();
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || role);
  document.querySelectorAll('[data-dashboard-link]').forEach(el => el.href = `${role.toLowerCase()}-dashboard.html`);
  if (role !== 'STUDENT') document.querySelectorAll('[data-student-only]').forEach(el => el.classList.add('hidden'));
  if (role === 'COMPANY') document.querySelectorAll('[data-company-only]').forEach(el => el.classList.remove('hidden'));
  if (role === 'COLLEGE') document.querySelectorAll('[data-college-only]').forEach(el => el.classList.remove('hidden'));

  let passportShareUrl = '';
  const loadPassport = async () => {
    if (sharedToken) {
      renderPassport(await Portal.request(`/innovation/passport/share/${encodeURIComponent(sharedToken)}`));
      return;
    }
    if (role !== 'STUDENT') {
      document.querySelector('#passport-panel').classList.add('hidden');
      return;
    }
    try {
      const data = await Portal.request('/innovation/passport');
      passportShareUrl = `${location.origin}${location.pathname}?passport=${encodeURIComponent(data.passportToken)}`;
      renderPassport(data);
    } catch (err) { document.querySelector('#passport-content').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadMilestones = async () => {
    try {
      if (role === 'STUDENT') {
        const apps = await Portal.request('/applications');
        const internApps = apps.filter(a => a.opportunityType === 'INTERNSHIP');
        document.querySelector('#milestone-app-select').innerHTML = internApps.length
          ? internApps.map(a => `<option value="${a.id}">${Portal.escape(a.opportunityTitle || 'Internship')}</option>`).join('')
          : '<option value="">Apply to an internship first</option>';
      } else if (role === 'COMPANY') {
        const studs = await Portal.request('/students');
        document.querySelector('#milestone-student-select').innerHTML = studs.map(s =>
          `<option value="${s.id}">${Portal.escape(s.fullName)} (${Portal.escape(s.branch)})</option>`
        ).join('');
      }
      const data = await Portal.request('/innovation/milestones');
      const sum = data.summary || {};
      document.querySelector('#milestone-summary-badge').textContent =
        `${sum.approved || 0}/${sum.total || 0} approved (${sum.completionPercentage || 0}%) · Avg rating ${sum.averageRating || 0}/100`;
      const host = document.querySelector('#milestones-list');
      const list = data.milestones || [];
      host.className = '';
      host.innerHTML = list.length ? list.map(m => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">Week ${m.weekNumber} · ${Portal.escape(m.companyName)}</span>
            <h3 style="margin-top:6px">${Portal.escape(m.title)}</h3>
            <small class="muted">${Portal.escape(m.studentName)}</small></div>
          <span class="status ${m.status === 'APPROVED' ? 'selected' : m.status === 'REVISION_NEEDED' ? 'rejected' : ''}">${Portal.escape(m.status)}</span>
        </div>
        ${m.mentorTask ? `<p><strong>Mentor task:</strong> ${Portal.escape(m.mentorTask)}</p>` : ''}
        ${m.reportText ? `<p>${Portal.escape(m.reportText)}</p>` : ''}
        ${m.mentorFeedback ? `<small class="muted">Mentor feedback (${m.mentorRating ?? '—'}/100): ${Portal.escape(m.mentorFeedback)}</small>` : ''}
        ${role === 'COMPANY' ? `<div class="action-inline" style="margin-top:8px">
          <button type="button" class="btn btn-primary btn-sm" data-review-milestone="${m.id}" data-ms-status="APPROVED">Approve</button>
          <button type="button" class="btn btn-outline btn-sm" data-review-milestone="${m.id}" data-ms-status="REVISION_NEEDED">Request revision</button>
        </div>` : ''}
      </article>`).join('') : '<div class="empty">No internship milestones recorded yet.</div>';
    } catch (err) { document.querySelector('#milestones-list').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadReverseMentoring = async () => {
    const host = document.querySelector('#reverse-mentoring-list');
    try {
      const list = await Portal.request('/innovation/reverse-mentoring');
      host.className = '';
      host.innerHTML = list.length ? list.map(s => `<div class="skill-row">
        <div><span class="badge">${Portal.escape(s.direction)}</span> <strong>${Portal.escape(s.topic)}</strong>
          <br><small class="muted">Host: ${Portal.escape(s.hostName)} · ${new Date(s.scheduledAt).toLocaleString()}</small>
          ${s.feedback ? `<br><small>Feedback: ${Portal.escape(s.feedback)}</small>` : ''}</div>
        <div class="action-inline">
          <span class="badge">${Portal.escape(s.status)}</span>
          ${s.status === 'SCHEDULED' ? `<button type="button" class="btn btn-outline btn-sm" data-complete-rm="${s.id}">Complete &amp; Feedback</button>` : ''}
        </div>
      </div>`).join('') : '<div class="empty">No reverse mentorship sessions scheduled yet.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadMarketplace = async () => {
    try {
      const data = await Portal.request('/innovation/marketplace');
      const pHost = document.querySelector('#marketplace-proposals');
      const props = data.proposals || [];
      pHost.className = '';
      pHost.innerHTML = props.length ? props.map(p => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${Portal.escape(p.proposalType)} · ${Portal.escape(p.domain)}</span>
            <h3 style="margin-top:6px">${Portal.escape(p.title)}</h3>
            <small class="muted">${Portal.escape(p.collegeName)}${p.requiredSupport ? ` · Needs: ${Portal.escape(p.requiredSupport)}` : ''}</small></div>
        </div>
        <p>${Portal.escape(p.summary)}</p>
        ${role === 'COMPANY' ? `<div class="action-inline">
          <button type="button" class="btn btn-primary btn-sm" data-collab-prop="${p.id}" data-collab-type="SPONSOR">Sponsor</button>
          <button type="button" class="btn btn-outline btn-sm" data-collab-prop="${p.id}" data-collab-type="MENTOR">Provide mentor</button>
          <button type="button" class="btn btn-outline btn-sm" data-collab-prop="${p.id}" data-collab-type="INTERNSHIP_OFFER">Offer internship</button>
        </div>` : ''}
      </article>`).join('') : '<div class="empty">No college proposals published yet.</div>';

      const rHost = document.querySelector('#marketplace-requests');
      const reqs = data.requests || [];
      rHost.className = '';
      rHost.innerHTML = reqs.length ? reqs.map(r => `<div class="skill-row">
        <div><span class="badge">${Portal.escape(r.requestType)}</span> <strong>${Portal.escape(r.proposalTitle)}</strong> — ${Portal.escape(r.companyName)}
          <br><small class="muted">${Portal.escape(r.message)}</small></div>
        <div class="action-inline">
          <span class="status ${r.status === 'APPROVED' ? 'selected' : r.status === 'DECLINED' ? 'rejected' : ''}">${Portal.escape(r.status)}</span>
          ${role === 'COLLEGE' && r.status === 'PENDING' ? `<button type="button" class="btn btn-primary btn-sm" data-decide-collab="${r.id}" data-collab-status="APPROVED">Approve</button>
            <button type="button" class="btn btn-outline btn-sm" data-decide-collab="${r.id}" data-collab-status="DECLINED">Decline</button>` : ''}
        </div>
      </div>`).join('') : '<div class="empty">No collaboration requests yet.</div>';
    } catch (err) { document.querySelector('#marketplace-proposals').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadCurriculumAndDemand = async () => {
    try {
      const data = await Portal.request('/innovation/curriculum-demand');
      document.querySelector('#demand-estimate-note').textContent = data.estimateLabel || '';
      const demanded = data.mostDemandedSkills || [];
      const maxW = Math.max(1, ...demanded.map(d => Number(d.demandWeight) || 0));
      Portal.renderMetricBars(document.querySelector('#demand-predictor-bars'), demanded.map(d => ({
        label: `${d.skill} (${d.estimatedTrend})`,
        percent: (Number(d.demandWeight) || 0) * 100 / maxW,
        value: `${d.coveragePercent}% student coverage`,
        note: `${d.gapPercent}% gap · ${d.trainingSuggestion}`
      })));
      document.querySelector('#curriculum-dept-gaps').innerHTML = (data.departmentGaps || []).map(g => `<div class="skill-row">
        <div><strong>${Portal.escape(g.department)}</strong> (${g.students} students)
          <br><small class="muted">${Portal.escape(g.curriculumAlert)}</small></div>
      </div>`).join('') || '<div class="empty">No department skill data yet.</div>';
    } catch (err) { document.querySelector('#curriculum-dept-gaps').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  document.querySelector('#export-passport-pdf-btn')?.addEventListener('click', () => window.print());
  document.querySelector('#copy-passport-link-btn')?.addEventListener('click', async () => {
    if (!passportShareUrl) return;
    await navigator.clipboard?.writeText(passportShareUrl).catch(() => {});
    Portal.toast('Secure portfolio share link copied');
  });
  document.querySelector('#run-refresh-alerts-btn')?.addEventListener('click', async () => {
    try {
      const res = await Portal.request('/innovation/skill-refresh/check', { method: 'POST' });
      Portal.toast(`Generated ${res.alertsGenerated} skill refresh alert(s) in notifications`);
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#milestone-submit-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const d = Portal.formData(e.currentTarget);
    d.applicationId = Number(d.applicationId);
    d.weekNumber = Number(d.weekNumber);
    if (!d.applicationId) { Portal.toast('Apply to an internship first'); return; }
    const res = await Portal.handleForm(e.currentTarget, '/innovation/milestones/submit', 'Milestone submitted', d);
    if (res) { Portal.toast('Weekly report submitted'); await loadMilestones(); }
  });

  document.querySelector('#milestone-assign-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const d = Portal.formData(e.currentTarget);
    d.studentId = Number(d.studentId);
    d.weekNumber = Number(d.weekNumber);
    const res = await Portal.handleForm(e.currentTarget, '/innovation/milestones/assign', 'Mentor task assigned', d);
    if (res) { Portal.toast('Task assigned to student'); await loadMilestones(); }
  });

  document.querySelector('#milestones-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-review-milestone]');
    if (!btn) return;
    const ratingStr = prompt('Mentor rating (0 - 100):', '90');
    if (ratingStr === null) return;
    const feedback = prompt('Mentor feedback:', 'Great weekly progress and clean code.');
    if (feedback === null) return;
    try {
      await Portal.request(`/innovation/milestones/${btn.dataset.reviewMilestone}/review`, {
        method: 'PATCH', body: JSON.stringify({ status: btn.dataset.msStatus, rating: Number(ratingStr), feedback })
      });
      Portal.toast('Milestone reviewed');
      await loadMilestones();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#reverse-mentoring-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const res = await Portal.handleForm(e.currentTarget, '/innovation/reverse-mentoring', 'Session scheduled');
    if (res) { Portal.toast('Reverse mentorship session scheduled'); await loadReverseMentoring(); }
  });

  document.querySelector('#reverse-mentoring-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-complete-rm]');
    if (!btn) return;
    const feedback = prompt('Enter session feedback:', 'Valuable knowledge exchange on emerging tools.');
    if (feedback === null) return;
    try {
      await Portal.request(`/innovation/reverse-mentoring/${btn.dataset.completeRm}`, {
        method: 'PATCH', body: JSON.stringify({ status: 'COMPLETED', feedback })
      });
      Portal.toast('Session feedback saved');
      await loadReverseMentoring();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#proposal-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const res = await Portal.handleForm(e.currentTarget, '/innovation/marketplace/proposals', 'Proposal published');
    if (res) { Portal.toast('Proposal published to marketplace'); await loadMarketplace(); }
  });

  document.querySelector('#marketplace-proposals')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-collab-prop]');
    if (!btn) return;
    const message = prompt('Enter collaboration message for the college:', `We would like to ${btn.dataset.collabType.toLowerCase()} this proposal.`);
    if (message === null) return;
    try {
      await Portal.request('/innovation/marketplace/requests', {
        method: 'POST', body: JSON.stringify({ proposalId: Number(btn.dataset.collabProp), requestType: btn.dataset.collabType, message })
      });
      Portal.toast('Collaboration request sent to college');
      await loadMarketplace();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#marketplace-requests')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-decide-collab]');
    if (!btn) return;
    try {
      await Portal.request(`/innovation/marketplace/requests/${btn.dataset.decideCollab}`, {
        method: 'PATCH', body: JSON.stringify({ status: btn.dataset.collabStatus })
      });
      Portal.toast(`Collaboration request ${btn.dataset.collabStatus.toLowerCase()}`);
      await loadMarketplace();
    } catch (err) { Portal.toast(err.message); }
  });

  await Promise.all([loadPassport(), loadMilestones(), loadReverseMentoring(), loadMarketplace(), loadCurriculumAndDemand()]);
});
