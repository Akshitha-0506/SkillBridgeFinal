document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('STUDENT')) return;
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || 'Student');

  const loadAll = async () => {
    try {
      const [match, skills, recs] = await Promise.all([
        Portal.request('/skills/match'),
        Portal.request('/skills/student'),
        Portal.request('/skills/recommendations')
      ]);
      document.querySelector('#match-score').textContent = `${match.matchingPercentage}%`;
      document.querySelector('#match-progress').style.width = `${match.matchingPercentage}%`;
      document.querySelector('#match-summary').textContent =
        `${match.matchedCount} of ${match.totalRequired} industry-required skills match your profile.`;
      const list = (items, missing) => items.length ? items.map(name =>
        `<span class="skill-chip ${missing ? 'missing' : ''}">${Portal.escape(name)}</span>`).join('')
        : '<span class="muted">No skills in this group yet.</span>';
      document.querySelector('#matching-skills').innerHTML = list(match.matchingSkills, false);
      document.querySelector('#missing-skills').innerHTML = list(match.missingSkills, true);
      document.querySelector('#my-skill-list').innerHTML = skills.length
        ? skills.map(s => `<span class="chip">${Portal.escape(s.name)} · ${Portal.escape((s.proficiency || 'intermediate').toLowerCase())}</span>`).join('')
        : '<span class="muted">Add skills from your student dashboard.</span>';

      const recList = recs.recommendations || [];
      document.querySelector('#ai-recommendations').innerHTML = recList.length
        ? recList.map(r => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
            <div class="opportunity-top">
              <div><span class="badge">${Portal.escape(r.priority)} priority · +${r.matchBoost}% match boost</span>
              <h3 style="margin-top:8px">${Portal.escape(r.skill)}</h3></div>
              ${r.priority === 'Upgrade'
                ? '<span class="chip">Already in profile</span>'
                : `<button type="button" class="btn btn-primary btn-sm" data-add-skill="${Portal.escape(r.skill)}" data-add-category="${Portal.escape(r.category)}">+ Add to skills</button>`}
            </div>
            <p style="margin:6px 0">${Portal.escape(r.reason)}</p>
            <small class="muted">Next step: ${Portal.escape(r.learningPath)}</small>
          </article>`).join('')
        : '<div class="empty">Great work — your profile already covers the top required skills.</div>';

      const tracks = recs.careerTracks || [];
      document.querySelector('#career-tracks').innerHTML = tracks.map(t => `<article class="feature-tile">
        <div class="panel-head" style="margin:0"><strong>${Portal.escape(t.track)}</strong><span class="badge">${t.fitPercentage}% fit</span></div>
        <div class="metric-track"><i style="width:${t.fitPercentage}%"></i></div>
        <p class="muted">Matched: ${t.matchedSkills.length ? Portal.escape(t.matchedSkills.join(', ')) : 'None yet'}</p>
        <p class="muted">Learn next: ${t.nextSkills.length ? Portal.escape(t.nextSkills.join(', ')) : 'Track complete'}</p>
      </article>`).join('');
    } catch (error) {
      document.querySelector('#match-summary').textContent = error.message;
    }
  };

  document.querySelector('#ai-recommendations').addEventListener('click', async event => {
    const btn = event.target.closest('[data-add-skill]');
    if (!btn) return;
    btn.disabled = true;
    try {
      await Portal.request('/skills/student', {
        method: 'POST',
        body: JSON.stringify({ name: btn.dataset.addSkill, category: btn.dataset.addCategory, proficiency: 'INTERMEDIATE' })
      });
      Portal.toast(`${btn.dataset.addSkill} added to your skills`);
      await loadAll();
    } catch (error) {
      Portal.toast(error.message);
      btn.disabled = false;
    }
  });

  await loadAll();
});
