document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  const role = Portal.role();
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || role);
  document.querySelectorAll('[data-dashboard-link]').forEach(el => el.href = `${role.toLowerCase()}-dashboard.html`);
  if (role !== 'STUDENT') {
    document.querySelectorAll('[data-student-only]').forEach(el => el.classList.add('hidden'));
  }

  let assessmentData = { assessments: [], attempts: [] };
  let activeTimer = null;

  const renderResume = data => {
    const host = document.querySelector('#resume-results');
    if (!host) return;
    if (!data || data.empty) {
      host.className = 'empty';
      host.textContent = 'Submit or upload your resume to view your ATS score, detected skills, and improvement checklist.';
      return;
    }
    host.className = '';
    const sections = Object.entries(data.sectionChecklist || {});
    host.innerHTML = `
      <div class="panel-head" style="margin-bottom:10px">
        <div><span class="badge">ATS Readiness Score</span><div class="mapping-score" style="font-size:2.6rem">${data.atsScore}/100</div></div>
        <span class="muted">${Portal.escape(data.fileName || 'Resume')}</span>
      </div>
      <div class="metric-track"><i style="width:${data.atsScore}%"></i></div>
      <p style="margin-top:10px">${Portal.escape(data.summary || '')}</p>
      <h4 style="margin:12px 0 6px">Extracted skills</h4>
      <div class="chips">${(data.extractedSkills || []).map(s => `<span class="skill-chip">${Portal.escape(s)}</span>`).join('') || '<span class="muted">None detected</span>'}</div>
      <h4 style="margin:12px 0 6px">Missing high-demand skills</h4>
      <div class="chips">${(data.missingSkills || []).map(s => `<span class="skill-chip missing">${Portal.escape(s)}</span>`).join('') || '<span class="muted">All target skills covered</span>'}</div>
      ${sections.length ? `<div class="checklist-grid">${sections.map(([k, ok]) => `<div class="check-item ${ok ? 'ok' : 'miss'}"><span>${Portal.escape(k)}</span><strong>${ok ? 'Present' : 'Missing'}</strong></div>`).join('')}</div>` : ''}
      <h4 style="margin:12px 0 6px">Strengths &amp; next improvements</h4>
      <ul style="margin:0;padding-left:18px;color:#b2bfd7">
        ${(data.strengths || []).map(s => `<li>${Portal.escape(s)}</li>`).join('')}
        ${(data.improvements || []).map(s => `<li>${Portal.escape(s)}</li>`).join('')}
      </ul>`;
  };

  const loadSkillMatrix = async () => {
    if (role !== 'STUDENT') return;
    try {
      const matrix = await Portal.request('/assessments/skill-matrix');
      document.querySelector('#skill-index-badge').textContent = `Index: ${matrix.overallSkillIndex}/100`;
      document.querySelector('#skill-matrix-stats').innerHTML = `
        <article class="stat-card"><span>Overall Skill Index</span><strong>${matrix.overallSkillIndex}%</strong><span>Across ${matrix.totalSkills} skills</span></article>
        <article class="stat-card"><span>Technical Average</span><strong>${matrix.technicalAverage}%</strong><span>Verified &amp; declared proficiency</span></article>
        <article class="stat-card"><span>Verified Badges</span><strong>${matrix.verifiedCount} / ${matrix.totalSkills}</strong><span>Passed assessment checks</span></article>`;
      Portal.renderMetricBars(document.querySelector('#skill-matrix-list'), (matrix.skills || []).map(s => ({
        label: `${s.name} (${s.badge})`,
        percent: s.masteryScore,
        value: `${s.masteryScore}%`,
        note: `${s.demandLevel}${s.inResume ? ' · Evidenced in resume' : ''}`
      })));

      const verifyHost = document.querySelector('#skill-verify-box');
      if (matrix.skills && matrix.skills.length) {
        const questions = matrix.verificationQuestions || [];
        verifyHost.innerHTML = `<div class="quiz-question">
          <div class="panel-head" style="margin-bottom:10px"><h4>Verify a skill badge</h4><span class="badge">3 quick checks</span></div>
          <form id="skill-verify-form">
            <div class="field"><label>Select skill to verify</label>
              <select name="skillName">${matrix.skills.map(s => `<option value="${Portal.escape(s.name)}">${Portal.escape(s.name)} (${Portal.escape(s.badge)})</option>`).join('')}</select></div>
            ${questions.map(q => `<div style="margin:10px 0"><strong>${Portal.escape(q.prompt)}</strong>
              <div class="quiz-options">${q.options.map(opt => `<label class="quiz-option"><input type="radio" name="${q.id}" value="${opt.charAt(0)}" required> ${Portal.escape(opt)}</label>`).join('')}</div></div>`).join('')}
            <button class="btn btn-primary btn-sm" type="submit" style="margin-top:8px">Submit verification</button>
          </form></div>`;
        verifyHost.querySelector('#skill-verify-form').addEventListener('submit', async event => {
          event.preventDefault();
          const raw = Portal.formData(event.currentTarget);
          const skillName = raw.skillName;
          delete raw.skillName;
          try {
            const res = await Portal.request('/assessments/skill-verify', {
              method: 'POST',
              body: JSON.stringify({ skillName, answers: raw })
            });
            Portal.toast(res.feedback);
            await Promise.all([loadSkillMatrix(), loadAssessments()]);
          } catch (error) { Portal.toast(error.message); }
        });
      }
    } catch (error) {
      document.querySelector('#skill-matrix-list').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
    }
  };

  const renderAttempts = attempts => {
    const host = document.querySelector('#attempts-list');
    if (!attempts || !attempts.length) {
      host.className = 'empty';
      host.textContent = 'No completed assessments yet. Launch an aptitude or coding test above.';
      return;
    }
    host.className = 'table-wrap';
    host.innerHTML = `<table><thead><tr>${role !== 'STUDENT' ? '<th>Student</th><th>Branch</th>' : ''}<th>Assessment</th><th>Category</th><th>Score</th><th>Status</th><th>Date</th></tr></thead><tbody>
      ${attempts.map(a => `<tr>
        ${role !== 'STUDENT' ? `<td><strong>${Portal.escape(a.studentName)}</strong></td><td>${Portal.escape(a.branch || '')}</td>` : ''}
        <td><strong>${Portal.escape(a.title)}</strong><br><small class="muted">${Portal.escape(a.feedback || '')}</small></td>
        <td><span class="badge">${Portal.escape(a.category)}</span></td>
        <td><strong>${a.score}/${a.maxScore}</strong> (${a.percentage}%)</td>
        <td><span class="status ${a.passed ? 'selected' : 'rejected'}">${a.passed ? 'PASSED' : 'REVIEW'}</span></td>
        <td>${new Date(a.completedAt).toLocaleString()}</td>
      </tr>`).join('')}</tbody></table>`;
  };

  const startTimer = minutes => {
    if (activeTimer) clearInterval(activeTimer);
    let remaining = minutes * 60;
    const badge = document.querySelector('#timer-badge');
    const tick = () => {
      const m = String(Math.floor(remaining / 60)).padStart(2, '0');
      const s = String(remaining % 60).padStart(2, '0');
      badge.textContent = `Time left ${m}:${s}`;
      if (remaining <= 0) clearInterval(activeTimer);
      remaining--;
    };
    tick();
    activeTimer = setInterval(tick, 1000);
  };

  const openAssessment = key => {
    const spec = assessmentData.assessments.find(a => a.key === key);
    if (!spec) return;
    const runner = document.querySelector('#assessment-runner');
    runner.classList.remove('hidden');
    if (role === 'STUDENT') startTimer(spec.durationMinutes || 15);
    runner.innerHTML = `<div class="quiz-question" style="border-color:rgba(76,145,247,.4)">
      <div class="panel-head"><div><span class="badge">${Portal.escape(spec.category)} · ${spec.durationMinutes} min</span>
      <h3 style="margin-top:6px">${Portal.escape(spec.title)}</h3></div>
      <button type="button" class="btn btn-outline btn-sm" id="close-runner">Close</button></div>
      <form id="active-assessment-form">
        ${(spec.questions || []).map((q, idx) => `<div class="quiz-question">
          <strong>Q${idx + 1}. ${Portal.escape(q.prompt)}</strong>
          <div class="quiz-options">${q.options.map(opt => `<label class="quiz-option">
            <input type="radio" name="ans_${q.id}" value="${opt.charAt(0)}" required> ${Portal.escape(opt)}</label>`).join('')}
          </div></div>`).join('')}
        ${spec.codingPrompt ? `<div class="quiz-question">
          <div class="panel-head"><strong>Coding Challenge</strong><span class="badge">${Portal.escape(spec.codingTestSample || '')}</span></div>
          <p>${Portal.escape(spec.codingPrompt)}</p>
          <textarea class="code-editor" name="codeSubmission" id="code-editor">${Portal.escape(spec.codingStarter || '')}</textarea>
          <div style="display:flex;gap:10px;align-items:center;margin-top:10px;flex-wrap:wrap">
            <button type="button" class="btn btn-outline btn-sm" id="run-sample-code">Run sample test</button>
            <span id="code-test-output" class="muted"></span>
          </div></div>` : ''}
        ${role === 'STUDENT'
          ? '<button class="btn btn-primary" type="submit">Submit assessment</button>'
          : '<p class="muted">Preview mode (student accounts can submit graded attempts).</p>'}
      </form>
      <div id="assessment-result-box" style="margin-top:14px"></div>
    </div>`;

    runner.querySelector('#close-runner').addEventListener('click', () => {
      runner.classList.add('hidden');
      if (activeTimer) clearInterval(activeTimer);
      document.querySelector('#timer-badge').textContent = 'Ready';
    });

    const runBtn = runner.querySelector('#run-sample-code');
    if (runBtn) {
      runBtn.addEventListener('click', () => {
        const code = runner.querySelector('#code-editor').value;
        const out = runner.querySelector('#code-test-output');
        try {
          if (spec.codingFunction === 'twoSum') {
            const fn = new Function(`${code}; return twoSum([2, 7, 11, 15], 9);`);
            const res = fn();
            out.textContent = JSON.stringify(res) === '[0,1]' ? 'Sample passed: [0, 1]' : `Output: ${JSON.stringify(res)}`;
          } else {
            const fn = new Function(`${code}; return isBalanced('({[]})') && !isBalanced('([)]');`);
            out.textContent = fn() ? 'Sample passed: balanced check returned true' : 'Sample check returned false';
          }
        } catch (err) {
          out.textContent = `Syntax/runtime error: ${err.message}`;
        }
      });
    }

    runner.querySelector('#active-assessment-form')?.addEventListener('submit', async event => {
      event.preventDefault();
      if (role !== 'STUDENT') return;
      const raw = Portal.formData(event.currentTarget);
      const answers = {};
      for (const [k, v] of Object.entries(raw)) {
        if (k.startsWith('ans_')) answers[k.slice(4)] = v;
      }
      try {
        const res = await Portal.request(`/assessments/${encodeURIComponent(spec.key)}/submit`, {
          method: 'POST',
          body: JSON.stringify({ answers, codeSubmission: raw.codeSubmission || '' })
        });
        if (activeTimer) clearInterval(activeTimer);
        document.querySelector('#timer-badge').textContent = `Scored ${res.attempt.percentage}%`;
        runner.querySelector('#assessment-result-box').innerHTML = `
          <div class="notice success"><strong>${Portal.escape(res.attempt.title)}: ${res.attempt.score}/${res.attempt.maxScore} (${res.attempt.percentage}%)</strong> — ${Portal.escape(res.attempt.feedback)}</div>
          ${res.codingNote ? `<p class="muted">${Portal.escape(res.codingNote)}</p>` : ''}
          ${(res.review || []).map(r => `<div class="skill-row"><span>${Portal.escape(r.id.toUpperCase())}: ${r.correct ? 'Correct' : `Expected ${Portal.escape(r.expected)}`}</span><span class="muted">${Portal.escape(r.explanation || '')}</span></div>`).join('')}`;
        Portal.toast(`Assessment submitted: ${res.attempt.percentage}%`);
        await Promise.all([loadAssessments(), loadSkillMatrix()]);
      } catch (error) { Portal.toast(error.message); }
    });
  };

  const loadAssessments = async () => {
    try {
      assessmentData = await Portal.request('/assessments');
      document.querySelector('#assessment-catalog').innerHTML = (assessmentData.assessments || []).map(a => `
        <article class="feature-tile">
          <div class="panel-head" style="margin:0"><span class="badge">${Portal.escape(a.category)}</span><span class="muted">${a.durationMinutes} min</span></div>
          <h3 style="margin:6px 0 4px">${Portal.escape(a.title)}</h3>
          <p>${Portal.escape(a.description)}</p>
          <button type="button" class="btn btn-primary btn-sm" data-start-assessment="${Portal.escape(a.key)}">${role === 'STUDENT' ? 'Start test' : 'Preview test'}</button>
        </article>`).join('');
      renderAttempts(assessmentData.attempts || []);
    } catch (error) {
      document.querySelector('#attempts-list').textContent = error.message;
    }
  };

  document.querySelector('#assessment-catalog').addEventListener('click', event => {
    const btn = event.target.closest('[data-start-assessment]');
    if (btn) openAssessment(btn.dataset.startAssessment);
  });

  if (role === 'STUDENT') {
    let uploadedBase64 = '';
    let uploadedName = '';
    const fileInput = document.querySelector('#resume-file');
    fileInput?.addEventListener('change', () => {
      const file = fileInput.files?.[0];
      if (!file) return;
      uploadedName = file.name;
      const reader = new FileReader();
      reader.onload = () => {
        if (file.name.endsWith('.txt') || file.name.endsWith('.md')) {
          document.querySelector('#resume-text').value = String(reader.result || '');
          uploadedBase64 = '';
        } else {
          uploadedBase64 = String(reader.result || '');
        }
      };
      if (file.name.endsWith('.txt') || file.name.endsWith('.md')) reader.readAsText(file);
      else reader.readAsDataURL(file);
    });

    document.querySelector('#sample-resume-btn')?.addEventListener('click', () => {
      document.querySelector('#target-role').value = 'Java Full-Stack Developer';
      document.querySelector('#resume-text').value =
        'Aarav Sharma | aarav@example.com | +91 9876543210\n' +
        'Education: B.Tech Computer Science Engineering, CGPA 8.6\n' +
        'Skills: Java, Spring Boot, REST API, SQL, MySQL, React, Git, Communication, Problem Solving\n' +
        'Projects: Built Campus Career Tracker reducing placement coordination effort by 40% for 500+ students. Developed Smart Attendance Portal using Spring Boot and MySQL.\n' +
        'Experience: Software Engineering Intern - implemented backend endpoints and automated unit tests.\n' +
        'Certifications: Java Foundations, SQL Essentials';
    });

    document.querySelector('#resume-form')?.addEventListener('submit', async event => {
      event.preventDefault();
      const msg = document.querySelector('[data-resume-message]');
      msg.className = 'notice hidden';
      try {
        const res = await Portal.request('/resume/analyze', {
          method: 'POST',
          body: JSON.stringify({
            fileName: uploadedName || 'Resume Text',
            targetRole: document.querySelector('#target-role').value,
            resumeText: document.querySelector('#resume-text').value,
            fileBase64: uploadedBase64
          })
        });
        renderResume(res);
        Portal.toast(`Resume analyzed: ATS score ${res.atsScore}/100`);
        await loadSkillMatrix();
      } catch (error) {
        msg.textContent = error.message;
        msg.className = 'notice error';
      }
    });

    try {
      const latest = await Portal.request('/resume/latest');
      renderResume(latest);
    } catch (_) {}
  }

  await Promise.all([loadSkillMatrix(), loadAssessments()]);
});
