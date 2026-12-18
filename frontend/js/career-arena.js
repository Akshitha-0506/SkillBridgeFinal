document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  const role = Portal.role();
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || role);
  document.querySelectorAll('[data-dashboard-link]').forEach(el => el.href = `${role.toLowerCase()}-dashboard.html`);
  if (role !== 'STUDENT') document.querySelectorAll('[data-student-only]').forEach(el => el.classList.add('hidden'));
  if (role === 'COMPANY') document.querySelectorAll('[data-company-only]').forEach(el => el.classList.remove('hidden'));

  const loadDigitalTwin = async () => {
    if (role !== 'STUDENT') return;
    const career = document.querySelector('#twin-career-select').value;
    try {
      const data = await Portal.request(`/innovation/digital-twin?career=${encodeURIComponent(career)}`);
      const sel = data.selected;
      document.querySelector('#twin-selected-box').innerHTML = sel ? `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${Portal.escape(sel.currentSkillLevel)}</span><h3 style="margin-top:6px">${Portal.escape(sel.career)}</h3></div>
          <div class="mapping-score" style="font-size:2.2rem">${sel.readinessProgress}%</div>
        </div>
        <div class="metric-track" style="margin:8px 0"><i style="width:${sel.readinessProgress}%"></i></div>
        <p><strong>Matched:</strong> ${sel.matchedSkills.length ? Portal.escape(sel.matchedSkills.join(', ')) : 'None yet'} ·
           <strong>Missing:</strong> ${sel.missingSkills.length ? Portal.escape(sel.missingSkills.join(', ')) : 'All core skills covered!'}</p>
        <ul style="margin:6px 0;padding-left:18px;color:#b2bfd7">${(sel.roadmap || []).map(step => `<li>${Portal.escape(step)}</li>`).join('')}</ul>
      </article>` : '';

      document.querySelector('#twin-compare-grid').innerHTML = (data.comparisons || []).map(c => `<article class="feature-tile">
        <div class="panel-head" style="margin:0"><strong>${Portal.escape(c.career)}</strong><span class="badge">${c.readinessProgress}%</span></div>
        <div class="metric-track"><i style="width:${c.readinessProgress}%"></i></div>
        <small class="muted">${Portal.escape(c.currentSkillLevel)} · Missing: ${c.missingSkills.length ? Portal.escape(c.missingSkills.slice(0, 3).join(', ')) : 'None'}</small>
      </article>`).join('');
    } catch (err) { document.querySelector('#twin-selected-box').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadChallenges = async () => {
    const host = document.querySelector('#challenges-list');
    try {
      const list = await Portal.request('/innovation/challenges');
      host.className = '';
      host.innerHTML = list.length ? list.map(ch => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div><span class="badge">${Portal.escape(ch.domain)} · ${Portal.escape(ch.companyName)}</span>
            <h3 style="margin-top:6px">${Portal.escape(ch.title)}</h3>
            <small class="muted">Skills: ${Portal.escape(ch.requiredSkills)} · Deadline: ${Portal.escape(ch.deadline)}${ch.prizeOrReward ? ` · ${Portal.escape(ch.prizeOrReward)}` : ''}</small></div>
          <span class="badge">${ch.submissionCount} submissions</span>
        </div>
        <p style="margin:8px 0">${Portal.escape(ch.problemStatement)}</p>
        ${role === 'STUDENT' ? `<form class="data-form" data-submit-challenge="${ch.id}" style="margin-top:10px">
          <div class="field"><label>Team or solo name</label><input name="teamOrSoloName" required placeholder="e.g. Team Alpha"></div>
          <div class="field"><label>GitHub / Demo URL</label><input name="repoOrDemoUrl" type="url" placeholder="https://github.com/..."></div>
          <div class="field wide"><label>Solution summary</label><textarea name="solutionSummary" rows="2" required></textarea></div>
          <div class="wide"><button class="btn btn-primary btn-sm" type="submit">Submit solution</button></div>
        </form>` : ''}
        ${(ch.submissions || []).length ? `<div style="margin-top:12px"><strong>Submissions:</strong>
          ${ch.submissions.map(s => `<div class="skill-row">
            <div><strong>${Portal.escape(s.teamOrSoloName)}</strong> (${Portal.escape(s.studentName)})
              <br><small class="muted">${Portal.escape(s.solutionSummary)}${s.feedback ? ` · Feedback: ${Portal.escape(s.feedback)}` : ''}</small></div>
            <div class="action-inline">
              <span class="badge">${Portal.escape(s.status)}${s.score != null ? ` (${s.score}/100)` : ''}</span>
              ${role === 'COMPANY' ? `<button type="button" class="btn btn-primary btn-sm" data-eval-sub="${s.id}" data-eval-status="SHORTLISTED">Shortlist</button>
                <button type="button" class="btn btn-outline btn-sm" data-eval-sub="${s.id}" data-eval-status="WINNER">Winner</button>` : ''}
            </div></div>`).join('')}</div>` : ''}
      </article>`).join('') : '<div class="empty">No industry challenges published yet.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadTeams = async () => {
    if (role !== 'STUDENT') return;
    try {
      const [recs, mine] = await Promise.all([
        Portal.request('/innovation/teams/recommendations'),
        Portal.request('/innovation/teams')
      ]);
      const peers = recs.suggestedPeers || [];
      document.querySelector('#team-peers-list').className = '';
      document.querySelector('#team-peers-list').innerHTML = peers.length ? peers.map(p => `<div class="skill-row">
        <div><strong>${Portal.escape(p.fullName)}</strong> <small class="muted">(${Portal.escape(p.branch)})</small>
          <br><small class="muted">Complementary: ${Portal.escape((p.complementarySkills || []).join(', '))}</small></div>
        <span class="badge">${p.synergyScore}% synergy</span>
      </div>`).join('') : '<div class="empty">Add more peers in MySQL to compute complementary matches.</div>';

      document.querySelector('#team-invitees-select').innerHTML = peers.map(p =>
        `<option value="${p.studentId}">${Portal.escape(p.fullName)} — ${Portal.escape((p.complementarySkills || []).slice(0, 3).join(', '))}</option>`
      ).join('');

      const tHtml = (mine.teams || []).map(t => `<div class="skill-row">
        <div><strong>${Portal.escape(t.teamName)}</strong> — ${Portal.escape(t.projectTopic)}
          <br><small class="muted">Invites: ${(t.members || []).map(m => `${Portal.escape(m.inviteeName)} (${Portal.escape(m.status)})`).join(', ') || 'None'}</small></div>
      </div>`).join('');
      const iHtml = (mine.invitations || []).map(inv => `<div class="skill-row">
        <div><strong>Invite: ${Portal.escape(inv.teamName)}</strong> from ${Portal.escape(inv.leaderName)}<br><small class="muted">${Portal.escape(inv.projectTopic)}</small></div>
        <div class="action-inline">
          <span class="badge">${Portal.escape(inv.status)}</span>
          ${inv.status === 'PENDING' ? `<button type="button" class="btn btn-primary btn-sm" data-invite-resp="${inv.id}" data-invite-status="ACCEPTED">Accept</button>
            <button type="button" class="btn btn-outline btn-sm" data-invite-resp="${inv.id}" data-invite-status="REJECTED">Reject</button>` : ''}
        </div>
      </div>`).join('');
      document.querySelector('#teams-invitations-list').innerHTML = (tHtml || iHtml) ? tHtml + iHtml : '<p class="muted">No teams or invitations yet.</p>';
    } catch (err) { document.querySelector('#team-peers-list').innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadInterviewHistory = async () => {
    if (role !== 'STUDENT') return;
    const host = document.querySelector('#sim-history-list');
    try {
      const list = await Portal.request('/innovation/interview-sim/history');
      host.className = list.length ? 'table-wrap' : 'empty';
      host.innerHTML = list.length ? `<table><thead><tr><th>Role</th><th>Category</th><th>Readiness</th><th>Feedback</th><th>Date</th></tr></thead><tbody>
        ${list.map(s => `<tr><td><strong>${Portal.escape(s.targetRole)}</strong></td><td><span class="badge">${Portal.escape(s.category)}</span></td><td><strong>${s.readinessScore}%</strong></td><td>${Portal.escape(s.feedback)}</td><td>${new Date(s.practicedAt).toLocaleString()}</td></tr>`).join('')}
      </tbody></table>` : 'No mock interview sessions saved yet.';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  document.querySelector('#simulate-twin-btn')?.addEventListener('click', loadDigitalTwin);
  document.querySelector('#twin-career-select')?.addEventListener('change', loadDigitalTwin);

  document.querySelector('#challenge-create-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const res = await Portal.handleForm(e.currentTarget, '/innovation/challenges', 'Challenge published');
    if (res) { Portal.toast('Industry challenge published & students notified'); await loadChallenges(); }
  });

  document.querySelector('#challenges-list')?.addEventListener('submit', async e => {
    const form = e.target.closest('[data-submit-challenge]');
    if (!form) return;
    e.preventDefault();
    const res = await Portal.handleForm(form, `/innovation/challenges/${form.dataset.submitChallenge}/submit`, 'Solution submitted');
    if (res) { Portal.toast('Solution submitted'); await loadChallenges(); }
  });

  document.querySelector('#challenges-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-eval-sub]');
    if (!btn) return;
    const scoreStr = prompt('Score (0 - 100):', '88');
    if (scoreStr === null) return;
    const feedback = prompt('Evaluation feedback:', 'Strong technical architecture and clear execution.');
    if (feedback === null) return;
    try {
      await Portal.request(`/innovation/challenges/submissions/${btn.dataset.evalSub}/evaluate`, {
        method: 'PATCH', body: JSON.stringify({ score: Number(scoreStr), status: btn.dataset.evalStatus, feedback })
      });
      Portal.toast(`Submission marked ${btn.dataset.evalStatus}`);
      await loadChallenges();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#team-create-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.currentTarget;
    const inviteeStudentIds = [...document.querySelector('#team-invitees-select').selectedOptions].map(o => Number(o.value));
    const payload = {
      teamName: form.teamName.value.trim(),
      projectTopic: form.projectTopic.value.trim(),
      neededRoles: form.neededRoles.value.trim(),
      inviteeStudentIds
    };
    const res = await Portal.handleForm(form, '/innovation/teams', 'Team created & invitations sent', payload);
    if (res) { Portal.toast('Team created'); await loadTeams(); }
  });

  document.querySelector('#teams-invitations-list')?.addEventListener('click', async e => {
    const btn = e.target.closest('[data-invite-resp]');
    if (!btn) return;
    try {
      await Portal.request(`/innovation/teams/invitations/${btn.dataset.inviteResp}`, {
        method: 'PATCH', body: JSON.stringify({ status: btn.dataset.inviteStatus })
      });
      Portal.toast(`Invitation ${btn.dataset.inviteStatus.toLowerCase()}`);
      await loadTeams();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#load-sim-questions')?.addEventListener('click', async () => {
    const targetRole = document.querySelector('#sim-role').value.trim() || 'Software Engineer';
    const category = document.querySelector('#sim-category').value;
    const companyFocus = document.querySelector('#sim-company').value.trim();
    try {
      const pack = await Portal.request(`/innovation/interview-sim/questions?targetRole=${encodeURIComponent(targetRole)}&category=${encodeURIComponent(category)}&companyFocus=${encodeURIComponent(companyFocus)}`);
      document.querySelector('#sim-questions-container').innerHTML = (pack.questions || []).map((q, i) => `
        <div class="quiz-question"><label style="display:block;font-weight:700;margin-bottom:8px">Q${i + 1}. ${Portal.escape(q)}</label>
          <textarea name="ans_${i}" rows="3" placeholder="Type your structured technical or STAR answer…" required></textarea></div>`).join('');
      document.querySelector('#sim-form').classList.remove('hidden');
      document.querySelector('#sim-result-box').innerHTML = '';
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#sim-form')?.addEventListener('submit', async e => {
    e.preventDefault();
    const answers = [...e.currentTarget.querySelectorAll('textarea')].map(t => t.value);
    try {
      const res = await Portal.request('/innovation/interview-sim/submit', {
        method: 'POST',
        body: JSON.stringify({
          targetRole: document.querySelector('#sim-role').value.trim() || 'Software Engineer',
          category: document.querySelector('#sim-category').value,
          companyFocus: document.querySelector('#sim-company').value.trim(),
          answers
        })
      });
      document.querySelector('#sim-result-box').innerHTML = `<div class="notice success"><strong>Interview Readiness Score: ${res.readinessScore}/100</strong><br>${Portal.escape(res.feedback)}</div>`;
      Portal.toast(`Interview evaluated: ${res.readinessScore}%`);
      await loadInterviewHistory();
    } catch (err) { Portal.toast(err.message); }
  });

  await Promise.all([loadDigitalTwin(), loadChallenges(), loadTeams(), loadInterviewHistory()]);
});
