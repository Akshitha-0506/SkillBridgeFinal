document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('ADMIN')) return;
  const user = Portal.user();
  document.querySelectorAll('[data-user-name],[data-heading-name]').forEach(node => {
    node.textContent = user.displayName || 'Platform Administrator';
  });

  const stat = (label, value, note) =>
    `<article class="stat-card"><span>${Portal.escape(label)}</span><strong>${Portal.escape(value)}</strong><span>${Portal.escape(note)}</span></article>`;

  const loadOverview = async () => {
    try {
      const data = await Portal.request('/admin/overview');
      const s = data.stats || {};
      document.querySelector('#admin-stats').innerHTML =
        stat('Total users', s.totalUsers ?? 0, `${s.demoRecordsCount ?? 0} demo records`) +
        stat('Partner colleges', s.totalColleges ?? 0, `${s.totalFaculty ?? 0} faculty listed`) +
        stat('Registered students', s.totalStudents ?? 0, `${s.verifiedStudents ?? 0} verified · ${s.placedStudents ?? 0} placed`) +
        stat('Industry companies', s.totalCompanies ?? 0, `${s.totalApplications ?? 0} total applications`) +
        stat('Jobs & internships', `${s.totalJobs ?? 0} / ${s.totalInternships ?? 0}`, `${s.placementRate ?? 0}% platform placement rate`) +
        stat('Virtual classes', s.totalVirtualClasses ?? 0, `${s.totalClassEnrollments ?? 0} student enrollments`);

      const depts = data.departments || [];
      Portal.renderMetricBars(document.querySelector('#admin-dept-chart'), depts.map(d => ({
        label: d.branch,
        value: `${d.placementRate}% (${d.placed}/${d.students})`,
        percent: d.placementRate
      })));

      const colleges = data.colleges || [];
      document.querySelector('#admin-colleges-rows').innerHTML = colleges.length ? colleges.map(c => `<tr>
        <td><strong>${Portal.escape(c.collegeName)}</strong><br><small class="muted">${Portal.escape(c.collegeId)}</small></td>
        <td>${Portal.escape(c.universityName)}</td>
        <td>${c.studentCount}</td>
        <td>${c.placedCount} (${c.placementRate}%)</td>
        <td>${Number(c.avgCgpa || 0).toFixed(2)}</td>
      </tr>`).join('') : '<tr><td colspan="5" class="empty">No colleges registered yet.</td></tr>';

      const companies = data.companies || [];
      document.querySelector('#admin-companies-rows').innerHTML = companies.length ? companies.map(c => `<tr>
        <td><strong>${Portal.escape(c.companyName)}</strong><br><small class="muted">${Portal.escape(c.location)}</small></td>
        <td>${Portal.escape(c.industryType)}</td>
        <td>${c.jobsCount}</td>
        <td>${c.internshipsCount}</td>
        <td>${c.applicationsCount}</td>
      </tr>`).join('') : '<tr><td colspan="5" class="empty">No companies registered yet.</td></tr>';

      const imports = data.recentImports || [];
      const importsHost = document.querySelector('#admin-imports-list');
      importsHost.className = '';
      importsHost.innerHTML = imports.length ? imports.map(log => `<div class="skill-row">
        <div><strong>${Portal.escape(log.fileName)}</strong> (${Portal.escape(log.collegeName || 'College')})
          <br><small class="muted">${log.importedCount} imported · ${log.duplicateCount} duplicates · ${log.errorCount} errors</small></div>
        <span class="badge">${Portal.escape(log.fileType)}</span>
      </div>`).join('') : '<div class="empty">No bulk import runs logged yet.</div>';
    } catch (error) {
      document.querySelector('#admin-stats').innerHTML = `<div class="notice error" style="grid-column:1/-1">${Portal.escape(error.message)}</div>`;
    }
  };

  let userPage = 0;
  const loadUsers = async (page = 0) => {
    userPage = page;
    const q = document.querySelector('#admin-user-search').value.trim();
    const role = document.querySelector('#admin-user-role').value;
    const tbody = document.querySelector('#admin-users-rows');
    tbody.innerHTML = `<tr><td colspan="5">${Portal.loadingHtml('Loading user accounts…')}</td></tr>`;
    try {
      const params = new URLSearchParams({ page: String(page), size: '10' });
      if (q) params.set('q', q);
      if (role) params.set('role', role);
      const res = await Portal.request(`/admin/users?${params.toString()}`);
      const items = res.items || [];
      tbody.innerHTML = items.length ? items.map(u => `<tr>
        <td><strong>${Portal.escape(u.displayName)}</strong></td>
        <td>${Portal.escape(u.email)}</td>
        <td><span class="badge">${Portal.escape(u.role)}</span></td>
        <td>${Portal.escape(u.organization)}</td>
        <td>${u.demoData ? '<span class="status">Demo</span>' : '<span class="status selected">Live</span>'}</td>
      </tr>`).join('') : '<tr><td colspan="5" class="empty">No matching user accounts.</td></tr>';
      Portal.renderPagination(document.querySelector('#admin-users-pagination'), res.page, res.totalPages, res.totalItems, loadUsers);
    } catch (error) {
      tbody.innerHTML = `<tr><td colspan="5" class="empty">${Portal.escape(error.message)}</td></tr>`;
    }
  };

  let studentPage = 0;
  const loadStudents = async (page = 0) => {
    studentPage = page;
    const q = document.querySelector('#admin-student-search').value.trim();
    const status = document.querySelector('#admin-student-status').value;
    const tbody = document.querySelector('#admin-students-rows');
    tbody.innerHTML = `<tr><td colspan="7">${Portal.loadingHtml('Loading students…')}</td></tr>`;
    try {
      const params = new URLSearchParams({ page: String(page), size: '10' });
      if (q) params.set('q', q);
      if (status) params.set('status', status);
      const res = await Portal.request(`/admin/students?${params.toString()}`);
      const items = res.items || [];
      tbody.innerHTML = items.length ? items.map(s => `<tr>
        <td><strong>${Portal.escape(s.fullName)}</strong><br><small class="muted">${Portal.escape(s.rollNumber)} · ${Portal.escape(s.email)}</small></td>
        <td>${Portal.escape(s.collegeName)}</td>
        <td>${Portal.escape(s.branch)}</td>
        <td>${Number(s.cgpa || 0).toFixed(2)}</td>
        <td><span class="status ${s.verificationStatus === 'VERIFIED' ? 'selected' : s.verificationStatus === 'FLAGGED' ? 'rejected' : ''}">${Portal.escape(s.verificationStatus)}</span></td>
        <td>${Portal.escape(s.placementStatus)}</td>
        <td><div class="action-inline">
          <button type="button" class="btn btn-primary btn-sm" data-admin-verify="${s.id}" data-status="VERIFIED">Verify</button>
          <button type="button" class="btn btn-outline btn-sm" data-admin-verify="${s.id}" data-status="FLAGGED">Flag</button>
        </div></td>
      </tr>`).join('') : '<tr><td colspan="7" class="empty">No students match the filter.</td></tr>';
      Portal.renderPagination(document.querySelector('#admin-students-pagination'), res.page, res.totalPages, res.totalItems, loadStudents);
    } catch (error) {
      tbody.innerHTML = `<tr><td colspan="7" class="empty">${Portal.escape(error.message)}</td></tr>`;
    }
  };

  const loadOpportunities = async () => {
    const tbody = document.querySelector('#admin-opportunities-rows');
    try {
      const res = await Portal.request('/admin/opportunities');
      const merged = [...(res.placements || []), ...(res.internships || [])];
      tbody.innerHTML = merged.length ? merged.slice(0, 20).map(o => `<tr>
        <td><span class="badge">${Portal.escape(o.type)}</span></td>
        <td><strong>${Portal.escape(o.title)}</strong></td>
        <td>${Portal.escape(o.companyName)}</td>
        <td>${Portal.escape(o.packageOrStipend || '—')}</td>
        <td>${Portal.escape(o.location || '—')}</td>
        <td>${Portal.escape(o.deadline || '—')}</td>
      </tr>`).join('') : '<tr><td colspan="6" class="empty">No opportunities posted yet.</td></tr>';
    } catch (error) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty">${Portal.escape(error.message)}</td></tr>`;
    }
  };

  const loadClasses = async () => {
    const tbody = document.querySelector('#admin-classes-rows');
    try {
      const rows = await Portal.request('/skill-classes');
      tbody.innerHTML = rows.length ? rows.map(c => `<tr>
        <td><strong>${Portal.escape(c.title)}</strong><br><small class="muted">${Portal.escape(c.instructorName)} · ${Portal.escape(c.platform || c.mode)}</small></td>
        <td>${Portal.escape(c.organizationName || c.companyName)} <small class="muted">(${Portal.escape(c.hostRole)})</small></td>
        <td>${Portal.escape(c.skillName)}</td>
        <td><span class="badge">${Portal.escape(c.classStatus || 'UPCOMING')}</span></td>
        <td>${c.enrolledCount || 0} / ${c.attendedCount || 0}</td>
      </tr>`).join('') : '<tr><td colspan="5" class="empty">No virtual classes scheduled yet.</td></tr>';
    } catch (error) {
      tbody.innerHTML = `<tr><td colspan="5" class="empty">${Portal.escape(error.message)}</td></tr>`;
    }
  };

  document.querySelector('#broadcast-form').addEventListener('submit', async e => {
    e.preventDefault();
    const res = await Portal.handleForm(e.target, '/admin/notifications/broadcast', 'Announcement broadcasted to users.');
    if (res) Portal.toast(`Sent to ${res.recipientCount} ${res.targetRole} user(s).`);
  });

  document.querySelector('#admin-students-rows').addEventListener('click', async e => {
    const btn = e.target.closest('[data-admin-verify]');
    if (!btn) return;
    try {
      await Portal.request(`/admin/students/${btn.dataset.adminVerify}/verification`, {
        method: 'PATCH',
        body: JSON.stringify({ status: btn.dataset.status, notes: `Updated to ${btn.dataset.status} by Platform Admin` })
      });
      Portal.toast(`Student marked ${btn.dataset.status}.`);
      await Promise.all([loadStudents(studentPage), loadOverview()]);
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#admin-user-search').addEventListener('input', () => loadUsers(0));
  document.querySelector('#admin-user-role').addEventListener('change', () => loadUsers(0));
  document.querySelector('#admin-student-search').addEventListener('input', () => loadStudents(0));
  document.querySelector('#admin-student-status').addEventListener('change', () => loadStudents(0));

  document.querySelector('#refresh-admin-btn').addEventListener('click', async () => {
    await Promise.all([loadOverview(), loadUsers(userPage), loadStudents(studentPage), loadOpportunities(), loadClasses()]);
    Portal.toast('Admin dashboard refreshed from MySQL.');
  });

  document.querySelector('#admin-remove-demo-btn').addEventListener('click', async () => {
    try {
      const res = await Portal.request('/admin/demo-data', { method: 'DELETE' });
      Portal.toast(res.message || 'Demo data removed.');
      await Promise.all([loadOverview(), loadUsers(0), loadStudents(0), loadOpportunities(), loadClasses()]);
    } catch (err) { Portal.toast(err.message); }
  });

  await Promise.all([loadOverview(), loadUsers(0), loadStudents(0), loadOpportunities(), loadClasses()]);
});
