document.addEventListener('DOMContentLoaded', async () => {
  const container = document.querySelector('#virtual-classes-manager');
  if (!container || !Portal.token()) return;
  const role = Portal.role();
  if (role !== 'COLLEGE' && role !== 'COMPANY') return;

  container.innerHTML = `
    <div class="dash-columns">
      <form id="vc-form" class="data-form">
        <input type="hidden" name="editId" value="">
        <div class="field"><label>Class title</label><input name="title" placeholder="e.g. Live Java &amp; Spring Boot Bootcamp" required></div>
        <div class="field"><label>Skill taught</label><input name="skillName" list="vc-skill-presets" placeholder="e.g. Java, Python, AI, SQL" required>
          <datalist id="vc-skill-presets">
            <option value="Java"><option value="Python"><option value="JavaScript">
            <option value="HTML"><option value="CSS"><option value="AI">
            <option value="Machine Learning"><option value="SQL"><option value="Cloud Computing">
          </datalist></div>
        <div class="field"><label>Category</label><select name="category"><option value="TECHNICAL">Technical</option><option value="SOFT">Soft / Communication</option></select></div>
        <div class="field"><label>Instructor name</label><input name="instructorName" placeholder="e.g. Priya Nair (Tech Lead)" required></div>
        <div class="field"><label>Date &amp; time</label><input name="scheduleDate" type="datetime-local" required></div>
        <div class="field"><label>Duration</label><input name="duration" placeholder="e.g. 90 mins" required></div>
        <div class="field"><label>Mode</label><select name="mode"><option value="ONLINE">Online</option><option value="ONSITE">Onsite</option></select></div>
        <div class="field"><label>Platform</label><select name="platform">
          <option value="Google Meet">Google Meet</option>
          <option value="Zoom">Zoom</option>
          <option value="Microsoft Teams">Microsoft Teams</option>
          <option value="Other">Other</option>
        </select></div>
        <div class="field"><label>Class status</label><select name="classStatus">
          <option value="UPCOMING">Upcoming</option>
          <option value="ONGOING">Ongoing (Live now)</option>
          <option value="COMPLETED">Completed</option>
        </select></div>
        <div class="field"><label>Max seats</label><input name="maxSeats" type="number" min="1" max="1000" value="100"></div>
        <div class="field wide"><label>Virtual classroom link (Google Meet / Zoom / MS Teams)</label>
          <input name="meetingLinkOrVenue" type="url" placeholder="https://meet.google.com/xxx-yyyy-zzz" required></div>
        <div class="field"><label>Learning material link (optional)</label>
          <input name="materialUrl" type="url" placeholder="https://drive.google.com/... or docs URL"></div>
        <div class="field"><label>Recorded class link (optional)</label>
          <input name="recordingUrl" type="url" placeholder="https://youtube.com/... or recording URL"></div>
        <div class="field wide"><label>Syllabus &amp; class description</label><textarea name="description" rows="2" required></textarea></div>
        <div class="wide action-inline">
          <button class="btn btn-primary btn-sm" type="submit" id="vc-submit-btn">Publish virtual class</button>
          <button class="btn btn-outline btn-sm hidden" type="button" id="vc-cancel-edit">Cancel edit</button>
        </div>
        <div data-message class="notice hidden wide"></div>
      </form>
      <div>
        <div id="vc-host-list" class="empty">Loading your virtual classes…</div>
        <div id="vc-registrations-panel" class="hidden" style="margin-top:14px"></div>
      </div>
    </div>`;

  const form = container.querySelector('#vc-form');
  const submitBtn = container.querySelector('#vc-submit-btn');
  const cancelBtn = container.querySelector('#vc-cancel-edit');
  const listHost = container.querySelector('#vc-host-list');
  const regPanel = container.querySelector('#vc-registrations-panel');
  let classes = [];

  const resetFormMode = () => {
    form.reset();
    form.editId.value = '';
    submitBtn.textContent = 'Publish virtual class';
    cancelBtn.classList.add('hidden');
  };

  const loadClasses = async () => {
    try {
      const all = await Portal.request('/skill-classes');
      classes = all.filter(c => c.owned);
      if (!classes.length) {
        listHost.className = 'empty';
        listHost.textContent = 'No virtual classes published yet. Create your first session on the left.';
        return;
      }
      listHost.className = '';
      listHost.innerHTML = classes.map(c => `<article class="opportunity" style="background:rgba(14,21,40,.55);border-color:var(--line)">
        <div class="opportunity-top">
          <div>
            <div class="action-inline" style="margin-bottom:6px">
              <span class="status ${c.classStatus === 'ONGOING' ? 'selected' : c.classStatus === 'COMPLETED' ? 'under_review' : ''}">${Portal.escape(c.classStatus)}</span>
              <span class="badge">${Portal.escape(c.skillName)} · ${Portal.escape(c.platform)}</span>
            </div>
            <h3>${Portal.escape(c.title)}</h3>
            <small class="muted">Instructor: ${Portal.escape(c.instructorName)} · ${new Date(c.scheduleDate).toLocaleString()} · ${Portal.escape(c.duration)}</small>
          </div>
          <span class="badge">${c.enrolledCount} registered · ${c.attendedCount} attended</span>
        </div>
        <p style="margin:8px 0">${Portal.escape(c.description)}</p>
        <div class="action-inline">
          ${c.meetingLinkOrVenue ? `<a class="btn btn-outline btn-sm" href="${Portal.escape(c.meetingLinkOrVenue)}" target="_blank" rel="noopener noreferrer">Open classroom ↗</a>` : ''}
          <button type="button" class="btn btn-outline btn-sm" data-vc-regs="${c.id}">Registrations &amp; Attendance</button>
          <button type="button" class="btn btn-primary btn-sm" data-vc-edit="${c.id}">Edit</button>
          <button type="button" class="btn btn-outline btn-sm" data-vc-delete="${c.id}">Delete</button>
        </div>
      </article>`).join('');
    } catch (err) {
      listHost.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`;
    }
  };

  cancelBtn.addEventListener('click', resetFormMode);

  form.addEventListener('submit', async event => {
    event.preventDefault();
    const editId = form.editId.value;
    const data = Portal.formData(form);
    delete data.editId;
    if (data.maxSeats === '') delete data.maxSeats;
    else if (data.maxSeats !== undefined) data.maxSeats = Number(data.maxSeats);
    const path = editId ? `/skill-classes/${editId}` : '/skill-classes';
    const msg = editId ? 'Virtual class updated' : 'Virtual class published & students notified';
    const originalMethod = form.dataset.method;
    form.dataset.method = editId ? 'PUT' : 'POST';
    const res = await Portal.handleForm(form, path, msg, data);
    if (originalMethod) form.dataset.method = originalMethod;
    else delete form.dataset.method;
    if (res) {
      resetFormMode();
      Portal.toast(msg);
      await loadClasses();
    }
  });

  listHost.addEventListener('click', async event => {
    const editBtn = event.target.closest('[data-vc-edit]');
    if (editBtn) {
      const c = classes.find(x => String(x.id) === editBtn.dataset.vcEdit);
      if (!c) return;
      form.editId.value = c.id;
      form.title.value = c.title || '';
      form.skillName.value = c.skillName || '';
      form.category.value = c.category || 'TECHNICAL';
      form.instructorName.value = c.instructorName || '';
      form.scheduleDate.value = String(c.scheduleDate || '').slice(0, 16);
      form.duration.value = c.duration || '';
      form.mode.value = c.mode || 'ONLINE';
      form.platform.value = c.platform || 'Google Meet';
      form.classStatus.value = c.classStatus || 'UPCOMING';
      form.maxSeats.value = c.maxSeats ?? 100;
      form.meetingLinkOrVenue.value = c.meetingLinkOrVenue || '';
      form.materialUrl.value = c.materialUrl || '';
      form.recordingUrl.value = c.recordingUrl || '';
      form.description.value = c.description || '';
      submitBtn.textContent = 'Save class updates';
      cancelBtn.classList.remove('hidden');
      form.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      return;
    }

    const delBtn = event.target.closest('[data-vc-delete]');
    if (delBtn) {
      if (!confirm('Delete this virtual class and its registrations?')) return;
      try {
        await Portal.request(`/skill-classes/${delBtn.dataset.vcDelete}`, { method: 'DELETE' });
        Portal.toast('Virtual class deleted');
        regPanel.classList.add('hidden');
        await loadClasses();
      } catch (err) { Portal.toast(err.message); }
      return;
    }

    const regsBtn = event.target.closest('[data-vc-regs]');
    if (regsBtn) {
      regPanel.classList.remove('hidden');
      regPanel.innerHTML = Portal.loadingHtml('Loading registrations & attendance from MySQL…');
      try {
        const rows = await Portal.request(`/skill-classes/${regsBtn.dataset.vcRegs}/registrations`);
        regPanel.innerHTML = `<div class="quiz-question">
          <div class="panel-head"><h4>Student registrations &amp; attendance (${rows.length})</h4>
            <button type="button" class="btn btn-outline btn-sm" id="vc-close-regs">Close</button></div>
          ${rows.length ? `<div class="table-wrap"><table><thead><tr><th>Student</th><th>Branch</th><th>Status</th><th>Attendance</th></tr></thead><tbody>
            ${rows.map(r => `<tr><td><strong>${Portal.escape(r.studentName)}</strong><br><small class="muted">${Portal.escape(r.rollNumber)}</small></td>
              <td>${Portal.escape(r.branch)}</td>
              <td><span class="badge">${Portal.escape(r.status)}</span></td>
              <td>${r.attended ? `<span class="status selected">Attended ✓</span><br><small class="muted">${new Date(r.attendedAt).toLocaleString()}</small>` : '<span class="muted">Registered (Not joined yet)</span>'}</td></tr>`).join('')}
          </tbody></table></div>` : '<div class="empty">No students registered yet.</div>'}
        </div>`;
        regPanel.querySelector('#vc-close-regs')?.addEventListener('click', () => regPanel.classList.add('hidden'));
      } catch (err) {
        regPanel.innerHTML = `<div class="notice error">${Portal.escape(err.message)}</div>`;
      }
    }
  });

  await loadClasses();
});
