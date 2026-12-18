document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('COMPANY')) return;
  const statsNode = document.querySelector('[data-stats]');
  const stat = (label, value, note) => `<article class="stat-card"><span>${label}</span><strong>${value}</strong><span>${note}</span></article>`;
  const statusLabel = status => status.toLowerCase().replace(/_/g, ' ').replace(/\b\w/g, letter => letter.toUpperCase());
  let appPage = 0;

  const renderApplications = async (page = 0) => {
    appPage = page;
    const container = document.querySelector('#recent-applications');
    container.innerHTML = Portal.loadingHtml('Loading applications…');
    try {
      const res = await Portal.request(`/applications/paged?page=${page}&size=10`);
      const applications = res.items || [];
      container.innerHTML = applications.length
        ? `<div class="table-wrap"><table><thead><tr><th>Student</th><th>Opportunity</th><th>Status</th><th>Update stage / Publish result</th></tr></thead><tbody>${applications.map(a => `
          <tr><td><strong>${Portal.escape(a.studentName)}</strong><br><span class="muted">${Portal.escape(a.branch || '')}</span></td>
          <td>${Portal.escape(a.opportunityTitle || 'Opportunity')}${a.demoData ? '<br><span class="badge">Demo sample</span>' : ''}</td>
          <td><span class="status ${Portal.escape(a.status.toLowerCase())}">${Portal.escape(statusLabel(a.status))}</span></td>
          <td><div class="application-action"><select aria-label="New application status" data-status-for="${a.id}">
            ${[['APPLIED','Applied'],['UNDER_REVIEW','Under review'],['SHORTLISTED','Shortlisted'],['INTERVIEW','Interview'],['SELECTED','Selected (Placed)'],['REJECTED','Rejected']]
              .map(([value,label]) => `<option value="${value}" ${a.status === value ? 'selected' : ''}>${label}</option>`).join('')}
          </select><button class="btn btn-primary btn-sm" type="button" data-update-application="${a.id}">Save</button></div></td></tr>`).join('')}</tbody></table></div>`
        : '<div class="empty">Applications will appear here when students apply.</div>';
      Portal.renderPagination(document.querySelector('#company-app-pagination'), res.page, res.totalPages, res.totalItems, renderApplications);

      const appSelect = document.querySelector('#interview-app-select');
      if (appSelect) {
        appSelect.innerHTML = applications.length
          ? applications.map(a => `<option value="${a.id}">${Portal.escape(a.studentName)} — ${Portal.escape(a.opportunityTitle || a.opportunityType)}</option>`).join('')
          : '<option value="">No applications yet</option>';
      }
    } catch (err) { container.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadCandidates = async (page = 0) => {
    const query = document.querySelector('#candidate-search').value.trim();
    const host = document.querySelector('#candidate-results');
    if (!query) {
      host.innerHTML = '<div class="empty">Enter a name, college, branch or skill to search.</div>';
      document.querySelector('#candidate-pagination').innerHTML = '';
      return;
    }
    host.innerHTML = Portal.loadingHtml('Searching student profiles…');
    try {
      const res = await Portal.request(`/students/paged?q=${encodeURIComponent(query)}&page=${page}&size=5`);
      const students = res.items || [];
      host.innerHTML = students.length ? students.map(s =>
        `<article class="opportunity"><div class="opportunity-top"><div><h3>${Portal.escape(s.fullName)}</h3><span class="muted">${Portal.escape(s.branch)} · ${Portal.escape(s.collegeName)} · CGPA ${Number(s.cgpa || 0).toFixed(2)}</span></div><span class="badge">${s.matchingPercentage}% skill match</span></div><div class="chips">${s.skills.map(skill => `<span class="chip">${Portal.escape(skill)}</span>`).join('') || '<span class="muted">No skills listed</span>'}</div></article>`
      ).join('') : '<div class="empty">No matching student profiles found.</div>';
      Portal.renderPagination(document.querySelector('#candidate-pagination'), res.page, res.totalPages, res.totalItems, loadCandidates);
    } catch (error) { host.textContent = error.message; }
  };

  const loadInterviews = async () => {
    const host = document.querySelector('#interview-list');
    try {
      const list = await Portal.request('/interviews');
      host.className = '';
      host.innerHTML = list.length ? list.map(i => `<div class="skill-row">
        <div><strong>${Portal.escape(i.studentName)}</strong> — ${Portal.escape(i.roundName)}
          <br><small class="muted">${new Date(i.scheduledAt).toLocaleString()} · ${Portal.escape(i.mode)} ${Portal.escape(i.locationOrLink || '')}</small></div>
        <div class="action-inline">
          <span class="badge">${Portal.escape(i.status)}</span>
          ${i.status === 'SCHEDULED' ? `<button type="button" class="btn btn-outline btn-sm" data-complete-interview="${i.id}">Complete</button>` : ''}
        </div>
      </div>`).join('') : '<div class="empty">No interviews scheduled yet.</div>';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  };

  const loadOpportunitySelector = async () => {
    try {
      const opps = await Portal.request('/company/opportunities');
      const sel = document.querySelector('#eligible-opportunity-select');
      const options = [
        ...(opps.placements || []).map(p => `<option value="PLACEMENT:${p.id}">Job: ${Portal.escape(p.title)} (${Portal.escape(p.salaryPackage)})</option>`),
        ...(opps.internships || []).map(i => `<option value="INTERNSHIP:${i.id}">Internship: ${Portal.escape(i.title)} (${Portal.escape(i.duration)})</option>`)
      ];
      sel.innerHTML = '<option value="">Select a posted job or internship…</option>' + options.join('');
    } catch (_) {}
  };

  const loadDashboardSummary = async () => {
    try {
      const [stats, profile, skills] = await Promise.all([
        Portal.request('/dashboard'), Portal.request('/profile'), Portal.request('/skills/required')
      ]);
      document.querySelectorAll('[data-user-name],[data-heading-name]').forEach(node => node.textContent = profile.companyName);
      statsNode.innerHTML = stat('Active vacancies', stats.jobOpportunities, 'Placement roles') +
        stat('Internship offers', stats.internshipOpportunities, 'Open internships') +
        stat('Applications', stats.totalApplications, 'Across your opportunities') +
        stat('Shortlisted', stats.shortlistedStudents, 'Candidates in review') +
        stat('Selected (Placed)', stats.selectedCandidates, 'Published outcomes') +
        stat('Top CTC', Portal.escape(stats.topCtcPackage), 'Highest posted package');
      const funnel = Object.entries(stats.applicationStages || {});
      const maxStage = Math.max(1, ...funnel.map(([, count]) => Number(count)));
      Portal.renderMetricBars(document.querySelector('#company-funnel-chart'), funnel.map(([stage, count]) => ({
        label: statusLabel(stage), percent: Number(count) * 100 / maxStage, value: count
      })));
      document.querySelector('#required-skill-list').innerHTML = skills.length
        ? skills.map(s => `<span class="chip">${Portal.escape(s.name)} · ${Portal.escape(s.category.toLowerCase())}</span>`).join('')
        : '<span class="muted">Add skills to describe your talent requirements.</span>';
    } catch (error) { statsNode.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };

  document.querySelector('#load-eligible-btn').addEventListener('click', async () => {
    const val = document.querySelector('#eligible-opportunity-select').value;
    const host = document.querySelector('#eligible-students-list');
    if (!val) { Portal.toast('Choose a job or internship first'); return; }
    const [type, id] = val.split(':');
    host.innerHTML = Portal.loadingHtml('Checking CGPA, backlogs, branch, batch, skills & certifications…');
    try {
      const data = await Portal.request(`/company/eligible-students?opportunityType=${type}&opportunityId=${id}`);
      const list = data.students || [];
      host.className = list.length ? 'table-wrap' : 'empty';
      host.innerHTML = list.length ? `<table><thead><tr><th>Student</th><th>Branch</th><th>CGPA</th><th>Backlogs</th><th>Certifications</th><th>Skills</th><th>Match</th></tr></thead><tbody>
        ${list.map(s => `<tr><td><strong>${Portal.escape(s.fullName)}</strong><br><small class="muted">${Portal.escape(s.collegeName)} · ${Portal.escape(s.email)}</small></td>
          <td>${Portal.escape(s.branch)}</td><td>${Number(s.cgpa || 0).toFixed(2)}</td><td>${s.activeBacklogs}</td><td>${s.certifications}</td>
          <td>${Portal.escape((s.skills || []).join(', '))}</td><td><span class="badge">${s.skillMatchPercentage}%</span></td></tr>`).join('')}
      </tbody></table>` : 'No students currently meet all eligibility criteria for this role.';
    } catch (err) { host.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`; }
  });

  document.querySelector('#candidate-search').addEventListener('input', () => loadCandidates(0));

  document.querySelector('#recent-applications').addEventListener('click', async event => {
    const button = event.target.closest('[data-update-application]');
    if (!button) return;
    const id = Number(button.dataset.updateApplication);
    const select = document.querySelector(`[data-status-for="${id}"]`);
    if (!Number.isSafeInteger(id) || id < 1 || !select) return;
    button.disabled = true;
    try {
      await Portal.request(`/applications/${id}`, { method: 'PATCH', body: JSON.stringify({ status: select.value }) });
      Portal.toast(select.value === 'SELECTED' ? 'Candidate marked Selected & student status set to Placed!' : 'Application stage updated');
      await Promise.all([renderApplications(appPage), loadDashboardSummary()]);
    } catch (error) {
      Portal.toast(error.message);
      button.disabled = false;
    }
  });

  document.querySelector('#interview-form').addEventListener('submit', async event => {
    event.preventDefault();
    const data = Portal.formData(event.currentTarget);
    data.applicationId = Number(data.applicationId);
    if (!data.applicationId) { Portal.toast('Select a candidate application first'); return; }
    const res = await Portal.handleForm(event.currentTarget, '/interviews', 'Interview scheduled', data);
    if (res) { Portal.toast('Interview scheduled & candidate notified'); await Promise.all([loadInterviews(), renderApplications(appPage), loadDashboardSummary()]); }
  });

  document.querySelector('#interview-list').addEventListener('click', async event => {
    const btn = event.target.closest('[data-complete-interview]');
    if (!btn) return;
    try {
      await Portal.request(`/interviews/${btn.dataset.completeInterview}`, {
        method: 'PATCH', body: JSON.stringify({ status: 'COMPLETED', feedback: 'Completed via Company Portal' })
      });
      Portal.toast('Interview marked completed');
      await loadInterviews();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#required-skill-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/skills/required', 'Requirement added');
    if (result) { Portal.toast('Skill requirement added'); await loadDashboardSummary(); }
  });

  await Promise.all([loadDashboardSummary(), renderApplications(0), loadInterviews(), loadOpportunitySelector()]);
});
