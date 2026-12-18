document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth('STUDENT')) return;
  const statsNode = document.querySelector('[data-stats]');
  const stat = (label, value, note) => `<article class="stat-card"><span>${label}</span><strong>${value}</strong><span>${note}</span></article>`;

  const loadStudentData = async () => {
    statsNode.innerHTML = Portal.loadingHtml('Loading your 360° profile from MySQL…');
    try {
      const [dashboard, profile, skills, match, apps, portfolio, skillClasses] = await Promise.all([
        Portal.request('/dashboard'), Portal.request('/profile'), Portal.request('/skills/student'),
        Portal.request('/skills/match'), Portal.request('/applications'), Portal.request('/student/portfolio'),
        Portal.request('/skill-classes').catch(() => [])
      ]);
      document.querySelectorAll('[data-user-name],[data-heading-name]').forEach(node => node.textContent = profile.fullName);
      const meta = document.querySelector('[data-student-meta]');
      if (meta) meta.textContent = `${profile.branch} · Year ${profile.yearOfStudy} · ${profile.collegeName}`;
      const verBadge = document.querySelector('#verification-badge');
      const sum = portfolio.summary || {};
      if (verBadge) verBadge.textContent = `Verification: ${sum.verificationStatus || 'PENDING'}`;

      const cgpa = Number(dashboard.cgpa ?? profile.cgpa) || 0;
      const attendance = Number(dashboard.attendancePercentage ?? profile.attendancePercentage) || 0;
      const readiness = Number(dashboard.placementReadiness) || 0;
      statsNode.innerHTML = stat('Cumulative GPA', `${cgpa.toFixed(2)} / 10`, 'Auto-calculated across semesters') +
        stat('Attendance', `${attendance.toFixed(1)}%`, 'Recorded in MySQL') +
        stat('Placement readiness', `${readiness}%`, 'Skills, CGPA & attendance') +
        stat('Skills & courses', `${sum.totalSkills ?? skills.length} / ${sum.completedCourses ?? 0}`, 'Total skills / completed courses') +
        stat('Certifications & projects', `${sum.totalCertifications ?? 0} / ${sum.totalProjects ?? 0}`, 'Verified portfolio items') +
        stat('Internships & apps', `${sum.internshipRecords ?? 0} / ${dashboard.applications ?? apps.length}`, `${dashboard.activeBacklogs ?? 0} active backlogs`);

      Portal.renderMetricBars(document.querySelector('#student-readiness-chart'), [
        { label: 'Academic performance', percent: cgpa * 10, value: `${cgpa.toFixed(2)} / 10` },
        { label: 'Attendance', percent: attendance, value: `${attendance.toFixed(1)}%` },
        { label: 'Required skill coverage', percent: match.matchingPercentage, value: `${match.matchingPercentage}%`, note: `${match.matchedCount} of ${match.totalRequired} required skills` },
        { label: 'Placement readiness', percent: readiness, value: `${readiness}%` }
      ]);

      Portal.renderLineChart(document.querySelector('#semester-chart'),
        (portfolio.academics || []).map(a => ({ label: `Sem ${a.semester}`, cgpa: Number(a.cgpa) })),
        'label', 'cgpa', 10);

      document.querySelector('#match-score').textContent = `${match.matchingPercentage}%`;
      document.querySelector('#missing-skills').innerHTML = match.missingSkills.length
        ? `<span class="muted">AI next skills:</span> ${match.missingSkills.slice(0, 4).map(s => `<span class="chip">${Portal.escape(s)}</span>`).join('')}`
        : '<span class="muted">Add more skills to unlock tailored recommendations.</span>';
      document.querySelector('#skill-list').innerHTML = skills.length ? skills.map(s =>
        `<span class="chip">${Portal.escape(s.name)} · ${Portal.escape(s.category.toLowerCase())} (${Portal.escape((s.proficiency || '').toLowerCase())})</span>`).join('')
        : '<span class="muted">Add your first skill to see your match.</span>';

      document.querySelector('#project-list').innerHTML = (portfolio.projects || []).length
        ? portfolio.projects.map(p => `<div class="skill-row"><div><strong>${Portal.escape(p.title)}</strong><br><small class="muted">${Portal.escape(p.technologies || '')} — ${Portal.escape(p.summary)}</small></div></div>`).join('')
        : '<p class="muted">No projects added yet.</p>';

      document.querySelector('#cert-list').innerHTML = (portfolio.certifications || []).length
        ? portfolio.certifications.map(c => `<div class="skill-row"><div><strong>${Portal.escape(c.title)}</strong><br><small class="muted">${Portal.escape(c.issuer)} · ${Portal.escape(c.issuedOn)}</small></div></div>`).join('')
        : '<p class="muted">No certifications added yet.</p>';

      document.querySelector('#achievement-list').innerHTML = (portfolio.achievements || []).length
        ? portfolio.achievements.map(a => `<div class="skill-row"><div><span class="badge">${Portal.escape(a.category)}</span> <strong>${Portal.escape(a.title)}</strong> <small class="muted">${Portal.escape(a.organization || '')}</small></div><strong>${Portal.escape(a.scoreOrRank || '')}</strong></div>`).join('')
        : '<p class="muted">Add competitive exams (GATE/GRE/CAT), higher education applications, courses, or hackathons.</p>';

      document.querySelector('#student-leaves-list').innerHTML = (portfolio.leaves || []).length
        ? portfolio.leaves.map(l => `<div class="skill-row"><div><span class="badge">${Portal.escape(l.requestType)}</span> ${Portal.escape(l.fromDate)} → ${Portal.escape(l.toDate)}<br><small class="muted">${Portal.escape(l.reason)}</small></div><span class="status ${l.status === 'APPROVED' ? 'selected' : l.status === 'REJECTED' ? 'rejected' : ''}">${Portal.escape(l.status)}</span></div>`).join('')
        : '<p class="muted">No OD or leave requests submitted yet.</p>';

      document.querySelector('#student-interviews-list').innerHTML = (portfolio.interviews || []).length
        ? `<h4>Scheduled interviews</h4>` + portfolio.interviews.map(i => `<div class="skill-row"><div><strong>${Portal.escape(i.companyName)}</strong> — ${Portal.escape(i.roundName)}<br><small class="muted">${new Date(i.scheduledAt).toLocaleString()} · ${Portal.escape(i.mode)} ${Portal.escape(i.locationOrLink || '')}</small></div><span class="badge">${Portal.escape(i.status)}</span></div>`).join('')
        : '<p class="muted">No interviews scheduled yet.</p>';

      document.querySelector('#student-mentoring-list').innerHTML = (portfolio.mentoring || []).length
        ? `<h4>Faculty mentoring notes</h4>` + portfolio.mentoring.slice(0, 4).map(m => `<div class="skill-row"><div><strong>${Portal.escape(m.mentorName)}</strong> (${Portal.escape(m.sessionDate)})<br><small class="muted">${Portal.escape(m.notes)}</small></div></div>`).join('')
        : '';

      let activeSkillFilter = '';
      const renderSkillClasses = () => {
        const enrolledClasses = (skillClasses || []).filter(c => c.enrolled);
        const attendedCount = enrolledClasses.filter(c => c.attended).length;
        const profileClassesHost = document.querySelector('#profile-skill-classes-summary');
        if (profileClassesHost) {
          profileClassesHost.innerHTML = `<div class="profile-departments"><span>Virtual Classes Registered (${enrolledClasses.length}) · Attended (${attendedCount})</span>
            <div class="chips">${enrolledClasses.length
              ? enrolledClasses.map(c => `<span class="skill-chip ${c.enrollmentStatus === 'COMPLETED' || c.attended ? '' : 'missing'}">${Portal.escape(c.title)} · ${Portal.escape(c.skillName)} (${Portal.escape(c.organizationName)} — ${c.enrollmentStatus === 'COMPLETED' ? 'Completed' : c.attended ? 'Attended' : 'Registered'})</span>`).join('')
              : '<span class="muted">Register for any upcoming or live virtual class below to add it to your profile.</span>'}</div></div>`;
        }
        const badge = document.querySelector('#skill-classes-badge');
        if (badge) badge.textContent = `${(skillClasses || []).length} classes · ${enrolledClasses.length} registered`;
        const q = (document.querySelector('#skill-class-search')?.value || '').trim().toLowerCase();
        const statusFilter = document.querySelector('#vc-status-filter')?.value || '';
        const filtered = (skillClasses || []).filter(c => {
          const hay = `${c.title} ${c.skillName} ${c.organizationName} ${c.instructorName} ${c.platform}`.toLowerCase();
          const skillOk = !activeSkillFilter || (c.skillName || '').toLowerCase().includes(activeSkillFilter.toLowerCase()) || (c.title || '').toLowerCase().includes(activeSkillFilter.toLowerCase());
          const statusOk = !statusFilter || (c.classStatus || 'UPCOMING') === statusFilter;
          return hay.includes(q) && skillOk && statusOk;
        });

        const listHost = document.querySelector('#student-skill-classes-list');
        if (!listHost) return;
        listHost.className = '';
        if (!filtered.length) {
          listHost.innerHTML = '<div class="empty">No virtual classes match your selected filters.</div>';
          return;
        }

        const renderCard = c => {
          const dt = new Date(c.scheduleDate);
          const dateStr = dt.toLocaleDateString();
          const timeStr = dt.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
          const st = c.classStatus || 'UPCOMING';
          const hasMeetingLink = c.meetingLinkOrVenue && /^https?:\/\//i.test(c.meetingLinkOrVenue);
          return `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line);margin:0">
            <div class="opportunity-top">
              <div>
                <div class="action-inline" style="margin-bottom:6px">
                  <span class="status ${st === 'ONGOING' ? 'selected' : st === 'COMPLETED' ? 'under_review' : ''}">${st === 'ONGOING' ? '● LIVE ONGOING' : Portal.escape(st)}</span>
                  <span class="badge">${Portal.escape(c.skillName)} · ${Portal.escape(c.platform || 'Online')}</span>
                </div>
                <h3>${Portal.escape(c.title)}</h3>
                <small class="muted">${Portal.escape(c.organizationName)} · Instructor: ${Portal.escape(c.instructorName)}</small><br>
                <small class="muted">Date: ${Portal.escape(dateStr)} · Time: ${Portal.escape(timeStr)} · Duration: ${Portal.escape(c.duration)}</small>
              </div>
              <span class="badge">${c.enrolledCount}${c.maxSeats ? `/${c.maxSeats}` : ''} seats</span>
            </div>
            <p style="margin:8px 0">${Portal.escape(c.description)}</p>
            <div class="action-inline">
              ${st === 'UPCOMING' && !c.enrolled
                ? `<button type="button" class="btn btn-outline btn-sm" data-enroll-class="${c.id}">Register</button>` : ''}
              ${st !== 'COMPLETED' && hasMeetingLink
                ? `<button type="button" class="btn btn-primary btn-sm" data-join-class="${c.id}">Join Class (${Portal.escape(c.platform || 'Live')}) ↗</button>`
                : (!hasMeetingLink && c.meetingLinkOrVenue ? `<span class="chip">${Portal.escape(c.meetingLinkOrVenue)}</span>` : '')}
              ${c.materialUrl ? `<a class="btn btn-outline btn-sm" href="${Portal.escape(c.materialUrl)}" target="_blank" rel="noopener noreferrer">Materials ↗</a>` : ''}
              ${c.recordingUrl ? `<a class="btn btn-outline btn-sm" href="${Portal.escape(c.recordingUrl)}" target="_blank" rel="noopener noreferrer">Recording ↗</a>` : ''}
              ${c.enrolled && c.enrollmentStatus !== 'COMPLETED'
                ? `<button type="button" class="btn btn-outline btn-sm" data-complete-class="${c.id}">Mark completed</button>` : ''}
              ${c.attended ? '<span class="status selected">Attended ✓</span>' : c.enrolled ? '<span class="status">Registered</span>' : ''}
            </div>
          </article>`;
        };

        const groups = [
          ['ONGOING', 'Ongoing Live Classes'],
          ['UPCOMING', 'Upcoming Classes'],
          ['COMPLETED', 'Completed Classes & Recordings']
        ];
        listHost.innerHTML = groups.map(([key, heading]) => {
          const items = filtered.filter(c => (c.classStatus || 'UPCOMING') === key);
          if (!items.length) return '';
          return `<div class="vc-status-group"><h4>${heading} <span class="badge">${items.length}</span></h4>
            <div class="vc-grid">${items.map(renderCard).join('')}</div></div>`;
        }).join('');
      };
      renderSkillClasses();
      const searchBox = document.querySelector('#skill-class-search');
      if (searchBox && !searchBox.dataset.bound) {
        searchBox.dataset.bound = 'true';
        searchBox.addEventListener('input', renderSkillClasses);
      }
      const statusBox = document.querySelector('#vc-status-filter');
      if (statusBox && !statusBox.dataset.bound) {
        statusBox.dataset.bound = 'true';
        statusBox.addEventListener('change', renderSkillClasses);
      }
      const pillsHost = document.querySelector('#vc-skill-filter-pills');
      if (pillsHost && !pillsHost.dataset.bound) {
        pillsHost.dataset.bound = 'true';
        pillsHost.addEventListener('click', event => {
          const pill = event.target.closest('[data-vc-skill]');
          if (!pill) return;
          activeSkillFilter = pill.dataset.vcSkill;
          pillsHost.querySelectorAll('[data-vc-skill]').forEach(p => p.classList.toggle('active', p === pill));
          renderSkillClasses();
        });
      }

      document.querySelector('#recent-applications').innerHTML = apps.length
        ? `<div class="table-wrap"><table><thead><tr><th>Opportunity</th><th>Type</th><th>Applied</th><th>Status</th></tr></thead><tbody>${apps.slice(0, 8).map(a => `<tr><td>${Portal.escape(a.opportunityTitle)}</td><td>${Portal.escape(a.opportunityType)}</td><td>${new Date(a.appliedAt).toLocaleDateString()}</td><td><span class="status ${a.status.toLowerCase()}">${Portal.escape(a.status)}</span></td></tr>`).join('')}</tbody></table></div>`
        : '<div class="empty">No applications yet. Explore internships and placements to get started.</div>';
    } catch (error) { statsNode.innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`; }
  };

  document.querySelector('#print-portfolio-btn').addEventListener('click', () => window.print());

  document.querySelector('#student-skill-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/skills/student', 'Skill added');
    if (result) { Portal.toast('Skill added to your profile'); await loadStudentData(); }
  });

  document.querySelector('#academic-form').addEventListener('submit', async event => {
    event.preventDefault();
    const data = Portal.formData(event.currentTarget);
    data.semester = Number(data.semester);
    data.cgpa = Number(data.cgpa);
    data.attendancePercentage = Number(data.attendancePercentage);
    data.backlogs = Number(data.backlogs);
    const result = await Portal.handleForm(event.currentTarget, '/student/academics', 'Semester record saved', data);
    if (result) { Portal.toast(`Updated overall CGPA: ${result.overallCgpa}`); await loadStudentData(); }
  });

  document.querySelector('#project-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/student/projects', 'Project added');
    if (result) { Portal.toast('Project saved'); await loadStudentData(); }
  });

  document.querySelector('#cert-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/student/certifications', 'Certification added');
    if (result) { Portal.toast('Certification saved'); await loadStudentData(); }
  });

  document.querySelector('#achievement-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/student/achievements', 'Record saved');
    if (result) { Portal.toast('Achievement / exam record saved'); await loadStudentData(); }
  });

  document.querySelector('#leave-form').addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Portal.handleForm(event.currentTarget, '/student/leaves', 'OD / Leave request submitted');
    if (result) { Portal.toast('Request sent to College Admin'); await loadStudentData(); }
  });

  document.querySelector('#student-skill-classes-list').addEventListener('click', async event => {
    const enrollBtn = event.target.closest('[data-enroll-class]');
    if (enrollBtn) {
      enrollBtn.disabled = true;
      try {
        await Portal.request(`/skill-classes/${enrollBtn.dataset.enrollClass}/enroll`, { method: 'POST' });
        Portal.toast('Registered for virtual class!');
        await loadStudentData();
      } catch (err) { Portal.toast(err.message); enrollBtn.disabled = false; }
      return;
    }
    const joinBtn = event.target.closest('[data-join-class]');
    if (joinBtn) {
      joinBtn.disabled = true;
      try {
        const res = await Portal.request(`/skill-classes/${joinBtn.dataset.joinClass}/join`, { method: 'POST' });
        Portal.toast(`Attendance recorded for ${res.title}! Opening ${res.platform}…`);
        if (res.meetingLinkOrVenue) window.open(res.meetingLinkOrVenue, '_blank', 'noopener,noreferrer');
        await loadStudentData();
      } catch (err) { Portal.toast(err.message); joinBtn.disabled = false; }
      return;
    }
    const completeBtn = event.target.closest('[data-complete-class]');
    if (completeBtn) {
      completeBtn.disabled = true;
      try {
        const res = await Portal.request(`/skill-classes/${completeBtn.dataset.completeClass}/complete`, { method: 'PATCH' });
        Portal.toast(`Class completed! ${res.addedSkill} added to your profile skills.`);
        await loadStudentData();
      } catch (err) { Portal.toast(err.message); completeBtn.disabled = false; }
    }
  });

  await loadStudentData();
});
