document.addEventListener('DOMContentLoaded', async () => {
  if (!Portal.requireAuth()) return;
  const role = Portal.role();
  const user = Portal.user();
  document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user.displayName || role);
  document.querySelectorAll('[data-dashboard-link]').forEach(el => el.href = `${role.toLowerCase()}-dashboard.html`);

  const stat = (label, value, note) => `<article class="stat-card"><span>${label}</span><strong>${value}</strong><span>${note}</span></article>`;

  const loadAnalytics = async () => {
    document.querySelector('#analytics-kpis').innerHTML = Portal.loadingHtml('Calculating live analytics from MySQL…');
    try {
      const [data, innov] = await Promise.all([
        Portal.request('/analytics/placement'),
        Portal.request('/innovation/curriculum-demand').catch(() => null)
      ]);
      const ov = data.overview || {};
      document.querySelector('#analytics-kpis').innerHTML =
        stat('Total students', ov.totalStudents ?? 0, `${ov.placedStudents ?? 0} placed · ${ov.notPlacedStudents ?? 0} not placed`) +
        stat('Companies & opportunities', `${ov.totalCompanies ?? 0} / ${(ov.activePlacements ?? 0) + (ov.activeInternships ?? 0)}`, `${ov.activePlacements ?? 0} jobs · ${ov.activeInternships ?? 0} internships`) +
        stat('Placement rate', `${ov.placementRate ?? 0}%`, `Top dept: ${Portal.escape(ov.topDepartment || '—')}`) +
        stat('Highest / Avg package', Portal.escape(ov.highestPackage || '—'), `Average: ${Portal.escape(ov.averagePackage || '—')}`) +
        stat('Average CGPA', Number(ov.averageCgpa || 0).toFixed(2), `Attendance ${ov.averageAttendance ?? 0}%`) +
        stat('Applications & tests', ov.totalApplications ?? 0, `Avg assessment score: ${ov.averageAssessmentScore ?? 0}%`);

      Portal.renderDonutChart(document.querySelector('#analytics-placed-donut'), [
        { label: 'Placed', value: Number(ov.placedStudents || 0), color: '#20b981' },
        { label: 'Not Placed / Seeking', value: Number(ov.notPlacedStudents || 0), color: '#4c91f7' }
      ]);

      Portal.renderLineChart(document.querySelector('#analytics-semester-line'),
        data.semesterTrend || [], 'semester', 'avgCgpa', 10);

      const funnel = data.funnel || [];
      const maxFunnel = Math.max(1, ...funnel.map(f => Number(f.count) || 0));
      Portal.renderMetricBars(document.querySelector('#analytics-funnel'), funnel.map(f => ({
        label: f.stage.replace(/_/g, ' '),
        percent: (Number(f.count) || 0) * 100 / maxFunnel,
        value: `${f.count} (${f.sharePercent}%)`
      })));

      const pkgs = data.packageDistribution || [];
      const maxPkg = Math.max(1, ...pkgs.map(p => Number(p.count) || 0));
      Portal.renderMetricBars(document.querySelector('#analytics-packages'), pkgs.map(p => ({
        label: p.band,
        percent: (Number(p.count) || 0) * 100 / maxPkg,
        value: `${p.count} roles`
      })));

      const dist = data.skillDistribution || [];
      const maxDist = Math.max(1, ...dist.map(d => Number(d.students) || 0));
      Portal.renderMetricBars(document.querySelector('#analytics-skill-dist'), dist.map(d => ({
        label: d.skill,
        percent: (Number(d.students) || 0) * 100 / maxDist,
        value: `${d.students} students`
      })));

      const gaps = data.skillGap || [];
      Portal.renderMetricBars(document.querySelector('#analytics-skill-gap'), gaps.map(g => ({
        label: g.skill,
        percent: g.studentCoveragePercent,
        value: `${g.studentCoveragePercent}% covered`,
        note: `Demanded in ${g.demandRoles} openings · ${g.gapPercent}% training gap`
      })));

      const branches = data.branchBreakdown || [];
      const branchHost = document.querySelector('#analytics-branches');
      if (!branches.length) {
        branchHost.className = 'empty';
        branchHost.textContent = 'No branch records available yet.';
      } else {
        branchHost.className = 'table-wrap';
        branchHost.innerHTML = `<table><thead><tr><th>Branch / Department</th><th>Students</th><th>Placed</th><th>Placement %</th><th>Average CGPA</th></tr></thead><tbody>
          ${branches.map(b => `<tr><td><strong>${Portal.escape(b.branch)}</strong></td><td>${b.students}</td><td>${b.placed}</td><td><span class="badge">${b.placementRate}%</span></td><td>${Number(b.avgCgpa || 0).toFixed(2)}</td></tr>`).join('')}
        </tbody></table>`;
      }

      if (innov) {
        document.querySelector('#analytics-innovation-summary').innerHTML =
          stat('Verified skill proofs', innov.verifiedSkillsTotal ?? 0, 'Mentor & evaluator approved') +
          stat('Challenge submissions', innov.challengeSubmissionsTotal ?? 0, `${innov.challengeShortlistedTotal ?? 0} shortlisted / winners`) +
          stat('Demand predictor', (innov.mostDemandedSkills || []).length, 'Portal-data estimates');
        document.querySelector('#analytics-curriculum-alerts').innerHTML = (innov.departmentGaps || []).map(g =>
          `<div class="skill-row"><div><strong>${Portal.escape(g.department)}</strong><br><small class="muted">${Portal.escape(g.curriculumAlert)}</small></div><span class="badge">${g.students} students</span></div>`
        ).join('') || '<div class="empty">No curriculum gap alerts.</div>';
      }
    } catch (error) {
      document.querySelector('#analytics-kpis').innerHTML = `<div class="notice error">${Portal.escape(error.message)}</div>`;
    }
  };

  document.querySelector('#refresh-analytics').addEventListener('click', loadAnalytics);
  await loadAnalytics();
});
