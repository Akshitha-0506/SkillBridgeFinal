document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('COLLEGE')) return;
  const user = Portal.user();
  document.querySelectorAll('[data-user-name],[data-heading-name]').forEach(node => node.textContent = user.displayName || 'College');
  const statsNode = document.querySelector('[data-stats]');
  const stat = (label, value, note) => `<article class="stat-card"><span>${label}</span><strong>${value}</strong><span>${note}</span></article>`;
  let currentPage = 0;

  const loadStudents = async (page = 0) => {
    currentPage = page;
    const query = document.querySelector('#student-search').value.trim();
    const branch = document.querySelector('#student-branch-filter').value;
    const tbody = document.querySelector('#student-rows');
    tbody.innerHTML = `<tr><td colspan="8">${Portal.loadingHtml('Loading students from MySQL…')}</td></tr>`;
    try {
      const params = new URLSearchParams({ page: String(page), size: '10' });
      if (query) params.set('q', query);
      if (branch) params.set('branch', branch);
      const res = await Portal.request(`/students/paged?${params.toString()}`);
      const students = res.items || [];
      tbody.innerHTML = students.length ? students.map(s => `<tr>
        <td><strong>${Portal.escape(s.fullName)}</strong><br><span class="muted">${Portal.escape(s.rollNumber)} · ${Portal.escape(s.email)}</span></td>
        <td>${Portal.escape(s.branch)}</td>
        <td>Year ${s.yearOfStudy}</td>
        <td>${Number(s.cgpa || 0).toFixed(2)}</td>
        <td><div class="action-inline">
          <span>${Number(s.attendancePercentage || 0).toFixed(1)}%</span>
          <button type="button" class="btn btn-outline btn-sm" data-edit-att="${s.id}" data-cur-att="${Number(s.attendancePercentage || 85)}">Update</button>
        </div></td>
        <td><span class="status ${s.verificationStatus === 'VERIFIED' ? 'selected' : s.verificationStatus === 'FLAGGED' ? 'rejected' : ''}">${Portal.escape(s.verificationStatus || 'PENDING')}</span></td>
        <td>${s.skills.length ? Portal.escape(s.skills.join(', ')) : '<span class="muted">No skills</span>'}<br><small class="muted">${s.matchingPercentage}% match</small></td>
        <td><div class="action-inline">
          <button type="button" class="btn btn-primary btn-sm" data-verify-student="${s.id}" data-verify-status="VERIFIED">Verify</button>
          <button type="button" class="btn btn-outline btn-sm" data-verify-student="${s.id}" data-verify-status="FLAGGED">Flag</button>
        </div></td>
      </tr>`).join('') : '<tr><td colspan="8" class="empty">No student profiles found.</td></tr>';
      Portal.renderPagination(document.querySelector('#student-pagination'), res.page, res.totalPages, res.totalItems, loadStudents);
    } catch (error) {
      tbody.innerHTML = `<tr><td colspan="8" class="empty">${Portal.escape(error.message)}</td></tr>`;
    }
  };

  const loadDepartments = async () => {
    try {
      const departments = await Portal.request('/departments');
      document.querySelector('#department-list').innerHTML = departments.length ? departments.map(d =>
        `<div class="skill-row"><strong>${Portal.escape(d.name)}</strong><span class="muted">${Portal.escape(d.description || '')}</span></div>`
      ).join('') : '<p class="muted">Add your institution’s departments to get started.</p>';
    } catch (error) { document.querySelector('#department-list').textContent = error.message; }
  };

  const loadFaculty = async () => {
    try {
      const list = await Portal.request('/faculty');
      document.querySelector('#faculty-count-badge').textContent = `${list.length} faculty`;
      document.querySelector('#faculty-list').innerHTML = list.length ? list.map(f =>
        `<div class="skill-row"><div><strong>${Portal.escape(f.name)}</strong><br><small class="muted">${Portal.escape(f.designation)} · ${Portal.escape(f.department)}</small></div><span class="badge">${f.mentor ? 'Mentor' : 'Faculty'}</span></div>`
      ).join('') : '<p class="muted">No faculty mentors added yet.</p>';
    } catch (error) { document.querySelector('#faculty-list').textContent = error.message; }
  };

  const loadLeaves = async () => {
    const host = document.querySelector('#leave-list');
    try {
      const list = await Portal.request('/leaves');
      host.className = '';
      host.innerHTML = list.length ? list.slice(0, 8).map(l => `<div class="skill-row">
        <div><span class="badge">${Portal.escape(l.requestType)}</span> <strong>${Portal.escape(l.studentName)}</strong> (${Portal.escape(l.fromDate)} → ${Portal.escape(l.toDate)})
          <br><small class="muted">${Portal.escape(l.reason)}</small></div>
        <div class="action-inline">
          <span class="status ${l.status === 'APPROVED' ? 'selected' : l.status === 'REJECTED' ? 'rejected' : ''}">${Portal.escape(l.status)}</span>
          ${l.status === 'PENDING' ? `<button type="button" class="btn btn-primary btn-sm" data-leave-id="${l.id}" data-leave-decision="APPROVED">Approve</button>
            <button type="button" class="btn btn-outline btn-sm" data-leave-id="${l.id}" data-leave-decision="REJECTED">Reject</button>` : ''}
        </div>
      </div>`).join('') : '<div class="empty">No OD or leave requests submitted yet.</div>';
    } catch (error) { host.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };

  const loadMentoring = async () => {
    const host = document.querySelector('#mentoring-list');
    try {
      const list = await Portal.request('/mentoring');
      host.innerHTML = list.length ? list.slice(0, 6).map(m =>
        `<div class="skill-row"><div><strong>${Portal.escape(m.studentName)}</strong> · <small class="muted">${Portal.escape(m.mentorName)} (${Portal.escape(m.sessionDate)})</small><br><small>${Portal.escape(m.notes)}</small></div></div>`
      ).join('') : '<p class="muted">No mentoring sessions recorded yet.</p>';
    } catch (error) { host.textContent = error.message; }
  };

  const loadImportLogs = async () => {
    const host = document.querySelector('#import-logs');
    try {
      const logs = await Portal.request('/imports/logs');
      host.className = '';
      host.innerHTML = logs.length ? logs.slice(0, 5).map(l => `<div class="skill-row">
        <div><strong>${Portal.escape(l.fileName)}</strong> <span class="badge">${Portal.escape(l.fileType)}</span>
          <br><small class="muted">Imported ${l.importedCount}/${l.totalRows} · Duplicates ${l.duplicateCount} · Errors ${l.errorCount}</small></div>
        <small class="muted">${new Date(l.importedAt).toLocaleDateString()}</small>
      </div>`).join('') : '<div class="empty">No bulk imports run yet.</div>';
    } catch (error) { host.textContent = error.message; }
  };

  const loadErpAndRankings = async () => {
    try {
      const [erps, rankings] = await Promise.all([Portal.request('/integrations/erp'), Portal.request('/colleges/rankings')]);
      document.querySelector('#erp-status-list').innerHTML = erps.length ? erps.map(e =>
        `<div class="skill-row"><div><strong>${Portal.escape(e.providerName)}</strong> (${Portal.escape(e.schedule)})<br><small class="muted">${Portal.escape(e.lastMessage || '')}</small></div><span class="status ${e.lastStatus === 'SYNCED' ? 'selected' : 'rejected'}">${Portal.escape(e.lastStatus)}</span></div>`
      ).join('') : '<p class="muted">No external ERP endpoint configured. Sync runs only against an authorized institutional API.</p>';

      const rankHost = document.querySelector('#ranking-list');
      rankHost.className = 'table-wrap';
      rankHost.innerHTML = rankings.length ? `<table><thead><tr><th>Rank</th><th>College</th><th>Students</th><th>Placement %</th><th>Avg CGPA</th></tr></thead><tbody>
        ${rankings.map(r => `<tr><td><span class="badge">#${r.rank}</span></td><td><strong>${Portal.escape(r.collegeName)}</strong></td><td>${r.students}</td><td>${r.placementPercentage}%</td><td>${Number(r.averageCgpa || 0).toFixed(2)}</td></tr>`).join('')}
      </tbody></table>` : '<div class="empty">No colleges ranked yet.</div>';
    } catch (error) { document.querySelector('#ranking-list').textContent = error.message; }
  };

  const loadOverview = async () => {
    try {
      const [data, profile] = await Promise.all([Portal.request('/dashboard'), Portal.request('/profile')]);
      document.querySelectorAll('[data-user-name],[data-heading-name]').forEach(node => node.textContent = profile.collegeName);
      statsNode.innerHTML = stat('Students', data.totalStudents, 'In your institution') +
        stat('Faculty', data.facultyCount, 'Institution directory') +
        stat('Departments', data.totalDepartments, 'Academic units') +
        stat('Average CGPA', Number(data.averageCgpa).toFixed(2), 'Calculated from student records') +
        stat('Attendance', `${Number(data.attendancePercentage).toFixed(1)}%`, 'Calculated from student records') +
        stat('Placement rate', `${Number(data.placementPercentage).toFixed(1)}%`, `${data.selectedStudents} selected · ${data.availableInternships} internships`);

      const branchSet = [...new Set((data.students || []).map(s => s.branch).filter(Boolean))].sort();
      const filterSelect = document.querySelector('#student-branch-filter');
      filterSelect.innerHTML = '<option value="">All branches</option>' + branchSet.map(b => `<option value="${Portal.escape(b)}">${Portal.escape(b)}</option>`).join('');

      const mentSelect = document.querySelector('#mentoring-student-select');
      mentSelect.innerHTML = (data.students || []).map(s => `<option value="${s.id}">${Portal.escape(s.fullName)} (${Portal.escape(s.branch)})</option>`).join('');

      const departments = (data.students || []).reduce((groups, student) => {
        const group = groups[student.branch] || (groups[student.branch] = { sum: 0, count: 0 });
        if (student.cgpa != null) { group.sum += Number(student.cgpa); group.count++; }
        return groups;
      }, {});
      Portal.renderMetricBars(document.querySelector('#college-performance-chart'), Object.entries(departments).map(([name, group]) => {
        const average = group.count ? group.sum / group.count : 0;
        return { label: name, percent: average * 10, value: `${average.toFixed(2)} / 10`, note: `${group.count} students` };
      }));
    } catch (error) { statsNode.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };

  document.querySelector('#student-rows').addEventListener('click', async event => {
    const verifyBtn = event.target.closest('[data-verify-student]');
    if (verifyBtn) {
      const id = verifyBtn.dataset.verifyStudent;
      const status = verifyBtn.dataset.verifyStatus;
      try {
        await Portal.request(`/students/${id}/verify`, { method: 'PATCH', body: JSON.stringify({ status, notes: `Updated to ${status}` }) });
        Portal.toast(`Student marked ${status}`);
        await loadStudents(currentPage);
      } catch (err) { Portal.toast(err.message); }
      return;
    }
    const attBtn = event.target.closest('[data-edit-att]');
    if (attBtn) {
      const val = prompt('Enter updated attendance percentage (0 - 100):', attBtn.dataset.curAtt || '85');
      if (val === null) return;
      const num = Number(val);
      if (Number.isNaN(num) || num < 0 || num > 100) { Portal.toast('Enter a number between 0 and 100'); return; }
      try {
        await Portal.request('/attendance', { method: 'POST', body: JSON.stringify({ studentId: Number(attBtn.dataset.editAtt), attendancePercentage: num }) });
        Portal.toast('Attendance updated in MySQL');
        await Promise.all([loadStudents(currentPage), loadOverview()]);
      } catch (err) { Portal.toast(err.message); }
    }
  });

  document.querySelector('#leave-list').addEventListener('click', async event => {
    const btn = event.target.closest('[data-leave-id]');
    if (!btn) return;
    try {
      await Portal.request(`/leaves/${btn.dataset.leaveId}`, {
        method: 'PATCH',
        body: JSON.stringify({ status: btn.dataset.leaveDecision, reviewerNote: 'Reviewed by College Admin' })
      });
      Portal.toast(`Request ${btn.dataset.leaveDecision.toLowerCase()}`);
      await loadLeaves();
    } catch (err) { Portal.toast(err.message); }
  });

  document.querySelector('#student-search').addEventListener('input', () => loadStudents(0));
  document.querySelector('#student-branch-filter').addEventListener('change', () => loadStudents(0));

  document.querySelector('#department-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/departments', 'Department added');
    if (result) { await Promise.all([loadDepartments(), loadOverview()]); Portal.toast('Department added'); }
  });

  document.querySelector('#faculty-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/faculty', 'Faculty mentor added');
    if (result) { await Promise.all([loadFaculty(), loadOverview()]); Portal.toast('Faculty mentor saved to MySQL'); }
  });

  document.querySelector('#mentoring-form').addEventListener('submit', async event => {
    event.preventDefault();
    const data = Portal.formData(event.currentTarget);
    data.studentId = Number(data.studentId);
    const result = await Portal.handleForm(event.currentTarget, '/mentoring', 'Mentoring record saved', data);
    if (result) { await loadMentoring(); Portal.toast('Mentoring session saved'); }
  });

  document.querySelector('#erp-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/integrations/erp', 'ERP sync status updated');
    if (result) { await loadErpAndRankings(); Portal.toast(`ERP status: ${result.lastStatus}`); }
  });

  let importFileName = 'students.csv';
  let importBase64 = '';
  document.querySelector('#import-file').addEventListener('change', event => {
    const file = event.target.files?.[0];
    if (!file) return;
    importFileName = file.name;
    const reader = new FileReader();
    reader.onload = () => {
      if (file.name.toLowerCase().endsWith('.csv')) {
        document.querySelector('#import-csv-text').value = String(reader.result || '');
        importBase64 = '';
      } else {
        importBase64 = String(reader.result || '');
      }
    };
    if (file.name.toLowerCase().endsWith('.csv')) reader.readAsText(file);
    else reader.readAsDataURL(file);
  });

  document.querySelector('#download-csv-template').addEventListener('click', () => {
    const sample = 'fullName,email,rollNumber,branch,year,phone,cgpa,attendance,backlogs,batch\n'
      + 'Karthik Verma,karthik.verma@college.edu,CS2027-101,Computer Science Engineering,3,9876500101,8.75,92.5,0,2027\n';
    const blob = new Blob([sample], { type: 'text/csv;charset=utf-8;' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'student-import-template.csv';
    a.click();
  });

  document.querySelector('#bulk-import-form').addEventListener('submit', async event => {
    event.preventDefault();
    const report = document.querySelector('#import-report');
    report.innerHTML = Portal.loadingHtml('Validating and importing into MySQL…');
    try {
      const res = await Portal.request('/imports/students', {
        method: 'POST',
        body: JSON.stringify({
          fileName: importFileName,
          csvText: document.querySelector('#import-csv-text').value,
          fileBase64: importBase64
        })
      });
      const l = res.log;
      report.innerHTML = `<div class="notice success"><strong>Import complete:</strong> ${l.importedCount} imported, ${l.duplicateCount} duplicates skipped, ${l.errorCount} errors.</div>
        ${(res.errors || []).length ? `<ul style="padding-left:18px;color:#fca5a5;font-size:.82rem">${res.errors.slice(0, 8).map(e => `<li>${Portal.escape(e)}</li>`).join('')}</ul>` : ''}`;
      Portal.toast(`Imported ${l.importedCount} student records`);
      await Promise.all([loadImportLogs(), loadStudents(0), loadOverview()]);
    } catch (err) {
      report.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`;
    }
  });

  document.querySelector('#remove-demo-btn').addEventListener('click', async () => {
    if (!confirm('Remove all demo sample records (demoData=true) from MySQL? Real user records will be kept.')) return;
    try {
      const res = await Portal.request('/admin/demo-data', { method: 'DELETE' });
      Portal.toast(`${res.removedStudents} demo students and ${res.removedCompanies} demo companies removed`);
      await Promise.all([loadOverview(), loadStudents(0), loadErpAndRankings()]);
    } catch (err) { Portal.toast(err.message); }
  });

  await Promise.all([loadOverview(), loadStudents(0), loadDepartments(), loadFaculty(), loadLeaves(), loadMentoring(), loadImportLogs(), loadErpAndRankings()]);
});
