const API_BASE = localStorage.getItem('portalApiBase') || 'http://localhost:8080/api';
const AI_AVATARS = {
  STUDENT: ['assets/avatars/student-1.jpg', 'assets/avatars/student-2.jpg', 'assets/avatars/student-3.jpg', 'assets/avatars/student-4.jpg'],
  COLLEGE: ['assets/avatars/college-1.jpg'],
  COMPANY: ['assets/avatars/company-1.jpg'],
  ADMIN: ['assets/avatars/college-1.jpg']
};
const Portal = {
  token: () => sessionStorage.getItem('portalToken') || localStorage.getItem('portalToken'),
  role: () => sessionStorage.getItem('portalRole') || localStorage.getItem('portalRole'),
  user: () => JSON.parse(sessionStorage.getItem('portalUser') || localStorage.getItem('portalUser') || '{}'),
  aiAvatar(role = 'STUDENT', seed = '', explicitUrl = '') {
    if (explicitUrl) return explicitUrl;
    const key = String(role || 'STUDENT').toUpperCase();
    const pool = AI_AVATARS[key] || AI_AVATARS.STUDENT;
    let hash = 0;
    const text = String(seed || key);
    for (let i = 0; i < text.length; i++) hash = ((hash << 5) - hash + text.charCodeAt(i)) | 0;
    return pool[Math.abs(hash) % pool.length];
  },
  async request(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (this.token()) headers.Authorization = `Bearer ${this.token()}`;
    let response;
    try {
      response = await fetch(`${API_BASE}${path}`, { ...options, headers });
    } catch (error) {
      throw new Error('Cannot reach the portal API. Start the Spring Boot backend and check its database connection.');
    }
    const payload = response.status === 204 ? null : await response.json().catch(() => ({}));
    if (!response.ok) {
      if (response.status === 401 && this.token()) this.logout();
      throw new Error(payload.error || payload.message || `Request failed (${response.status})`);
    }
    return payload;
  },
  saveAuth(data, remember = true) {
    const storage = remember ? localStorage : sessionStorage;
    const other = remember ? sessionStorage : localStorage;
    storage.setItem('portalToken', data.token);
    storage.setItem('portalRole', data.role);
    storage.setItem('portalUser', JSON.stringify(data));
    other.removeItem('portalToken');
    other.removeItem('portalRole');
    other.removeItem('portalUser');
    location.href = `${data.role.toLowerCase()}-dashboard.html`;
  },
  logout() {
    localStorage.removeItem('portalToken');
    localStorage.removeItem('portalRole');
    localStorage.removeItem('portalUser');
    sessionStorage.removeItem('portalToken');
    sessionStorage.removeItem('portalRole');
    sessionStorage.removeItem('portalUser');
    location.href = 'login.html';
  },
  requireAuth(role) {
    if (!this.token()) { location.href = `login.html?role=${(role || 'student').toLowerCase()}`; return false; }
    if (role && this.role() !== role.toUpperCase()) { location.href = `${this.role().toLowerCase()}-dashboard.html`; return false; }
    return true;
  },
  escape(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char]));
  },
  toast(message) {
    const node = document.createElement('div');
    node.className = 'toast'; node.textContent = message; document.body.appendChild(node);
    setTimeout(() => node.remove(), 3500);
  },
  renderMetricBars(container, metrics) {
    if (!container) return;
    if (!metrics || !metrics.length) { container.innerHTML = '<div class="empty">No chart data available yet.</div>'; return; }
    container.innerHTML = metrics.map(metric => {
      const percent = Math.max(0, Math.min(100, Number(metric.percent) || 0));
      return `<div class="metric-row"><div class="metric-label"><strong>${this.escape(metric.label)}</strong>
        <span>${this.escape(metric.value)}</span></div><div class="metric-track" role="progressbar"
        aria-label="${this.escape(metric.label)}" aria-valuemin="0" aria-valuemax="100"
        aria-valuenow="${percent}"><i style="width:${percent}%"></i></div>
        ${metric.note ? `<small>${this.escape(metric.note)}</small>` : ''}</div>`;
    }).join('');
  },
  renderLineChart(container, points, labelKey, valueKey, maxVal = 10) {
    if (!container) return;
    if (!points || !points.length) { container.innerHTML = '<div class="empty">No semester data recorded yet.</div>'; return; }
    const w = 520, h = 190, pad = 28;
    const step = points.length > 1 ? (w - pad * 2) / (points.length - 1) : 0;
    const coords = points.map((pt, idx) => {
      const val = Math.max(0, Math.min(maxVal, Number(pt[valueKey]) || 0));
      const x = points.length === 1 ? w / 2 : pad + idx * step;
      const y = h - pad - (val / maxVal) * (h - pad * 2);
      return { x, y, label: pt[labelKey], val };
    });
    const pathD = coords.map((c, i) => `${i === 0 ? 'M' : 'L'}${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ');
    const areaD = `${pathD} L${coords[coords.length - 1].x.toFixed(1)},${h - pad} L${coords[0].x.toFixed(1)},${h - pad} Z`;
    container.innerHTML = `<svg class="svg-chart" viewBox="0 0 ${w} ${h}" role="img" aria-label="Trend chart">
      <defs><linearGradient id="lineAreaGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#4c91f7" stop-opacity="0.38"/><stop offset="100%" stop-color="#4c91f7" stop-opacity="0.02"/>
      </linearGradient></defs>
      <line x1="${pad}" y1="${h - pad}" x2="${w - pad}" y2="${h - pad}" stroke="rgba(160,177,218,.22)" />
      <path d="${areaD}" fill="url(#lineAreaGrad)" />
      <path d="${pathD}" fill="none" stroke="#60a5fa" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />
      ${coords.map(c => `<circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="4.5" fill="#a78bfa" stroke="#0f172a" stroke-width="2" />
        <text x="${c.x.toFixed(1)}" y="${(c.y - 10).toFixed(1)}" text-anchor="middle" fill="#e2e8f0" font-size="11" font-weight="700">${this.escape(c.val)}</text>
        <text x="${c.x.toFixed(1)}" y="${h - 8}" text-anchor="middle" fill="#94a3b8" font-size="11">${this.escape(c.label)}</text>`).join('')}
    </svg>`;
  },
  renderRadarChart(container, axes) {
    if (!container) return;
    if (!axes || axes.length < 3) { container.innerHTML = '<div class="empty">Not enough axes for radar chart.</div>'; return; }
    const cx = 170, cy = 145, maxR = 92, n = axes.length;
    const pt = (idx, ratio) => {
      const ang = -Math.PI / 2 + (idx * 2 * Math.PI) / n;
      return [cx + maxR * ratio * Math.cos(ang), cy + maxR * ratio * Math.sin(ang)];
    };
    const rings = [0.25, 0.5, 0.75, 1].map(r => {
      const poly = axes.map((_, i) => pt(i, r).map(v => v.toFixed(1)).join(',')).join(' ');
      return `<polygon points="${poly}" fill="none" stroke="rgba(160,177,218,.18)" />`;
    }).join('');
    const spokes = axes.map((_, i) => {
      const [x, y] = pt(i, 1);
      return `<line x1="${cx}" y1="${cy}" x2="${x.toFixed(1)}" y2="${y.toFixed(1)}" stroke="rgba(160,177,218,.2)" />`;
    }).join('');
    const dataPoly = axes.map((a, i) => pt(i, Math.max(0.08, (Number(a.value) || 0) / 100)).map(v => v.toFixed(1)).join(',')).join(' ');
    const labels = axes.map((a, i) => {
      const [lx, ly] = pt(i, 1.24);
      const [px, py] = pt(i, Math.max(0.08, (Number(a.value) || 0) / 100));
      return `<circle cx="${px.toFixed(1)}" cy="${py.toFixed(1)}" r="4" fill="#a78bfa" stroke="#0f172a" stroke-width="1.5" />
        <text x="${lx.toFixed(1)}" y="${ly.toFixed(1)}" text-anchor="middle" dominant-baseline="middle" fill="#cbd5e1" font-size="11" font-weight="700">${this.escape(a.axis)} (${a.value}%)</text>`;
    }).join('');
    container.innerHTML = `<svg class="svg-chart" viewBox="0 0 340 290" role="img" aria-label="AI Skill DNA Radar Chart">
      ${rings}${spokes}
      <polygon points="${dataPoly}" fill="rgba(96,165,250,0.28)" stroke="#60a5fa" stroke-width="2.5" />
      ${labels}
    </svg>`;
  },
  renderDonutChart(container, segments) {
    if (!container) return;
    const total = (segments || []).reduce((sum, s) => sum + (Number(s.value) || 0), 0);
    if (!total) { container.innerHTML = '<div class="empty">No distribution data yet.</div>'; return; }
    const palette = ['#4c91f7', '#8b5cf6', '#f59e42', '#20b981', '#fb7185'];
    let offset = 0;
    const r = 42, c = 2 * Math.PI * r;
    const circles = segments.map((seg, i) => {
      const val = Number(seg.value) || 0;
      const len = (val / total) * c;
      const stroke = seg.color || palette[i % palette.length];
      const dash = `${len.toFixed(2)} ${(c - len).toFixed(2)}`;
      const node = `<circle cx="60" cy="60" r="${r}" fill="none" stroke="${stroke}" stroke-width="14" stroke-dasharray="${dash}" stroke-dashoffset="${(-offset).toFixed(2)}" transform="rotate(-90 60 60)" />`;
      offset += len;
      return node;
    }).join('');
    container.innerHTML = `<div class="donut-wrap">
      <svg width="120" height="120" viewBox="0 0 120 120" role="img" aria-label="Distribution chart">
        <circle cx="60" cy="60" r="${r}" fill="none" stroke="rgba(148,163,184,.16)" stroke-width="14" />
        ${circles}
        <text x="60" y="64" text-anchor="middle" fill="#f1f5f9" font-size="18" font-weight="800">${total}</text>
      </svg>
      <div class="donut-legend">${segments.map((seg, i) => {
        const stroke = seg.color || palette[i % palette.length];
        const pct = Math.round(((Number(seg.value) || 0) * 100) / total);
        return `<div class="donut-legend-row"><i style="background:${stroke}"></i><span>${this.escape(seg.label)}</span><strong>${seg.value} (${pct}%)</strong></div>`;
      }).join('')}</div>
    </div>`;
  },
  renderPagination(container, page, totalPages, totalItems, onPage) {
    if (!container) return;
    if (totalPages <= 1 && totalItems <= 10) { container.innerHTML = ''; return; }
    container.innerHTML = `<div class="pager">
      <button type="button" class="btn btn-outline btn-sm" data-page="${page - 1}" ${page <= 0 ? 'disabled' : ''}>← Prev</button>
      <span class="muted">Page ${page + 1} of ${totalPages} (${totalItems} records)</span>
      <button type="button" class="btn btn-outline btn-sm" data-page="${page + 1}" ${page + 1 >= totalPages ? 'disabled' : ''}>Next →</button>
    </div>`;
    container.querySelectorAll('[data-page]').forEach(btn => {
      btn.addEventListener('click', () => onPage(Number(btn.dataset.page)));
    });
  },
  loadingHtml(text = 'Loading records from MySQL…') {
    return `<div class="loading-box"><span class="spinner" aria-hidden="true"></span><span>${this.escape(text)}</span></div>`;
  },
  formData(form) { return Object.fromEntries(new FormData(form).entries()); },
  async handleForm(form, path, success = 'Saved successfully', payload = null) {
    const message = form.querySelector('[data-message]');
    const button = form.querySelector('[type=submit]');
    try {
      if (!form.checkValidity()) { form.reportValidity(); return null; }
      if (message) { message.textContent = ''; message.className = 'notice hidden'; }
      if (button) { button.disabled = true; button.dataset.originalText = button.textContent; button.textContent = 'Please wait…'; }
      const data = payload ?? this.formData(form);
      const result = await this.request(path, { method: form.dataset.method || 'POST', body: JSON.stringify(data) });
      if (message) { message.textContent = success; message.className = 'notice success'; }
      form.reset();
      return result;
    } catch (error) {
      if (message) { message.textContent = error.message; message.className = 'notice error'; }
      else this.toast(error.message);
      return null;
    } finally {
      if (button) { button.disabled = false; button.textContent = button.dataset.originalText || 'Submit'; }
    }
  },
  async initNotifications() {
    if (!this.token() || document.querySelector('[data-notif-widget]')) return;
    const host = document.querySelector('.dash-top') || document.querySelector('.site-header .nav');
    if (!host) return;
    const widget = document.createElement('div');
    widget.className = 'notif-widget';
    widget.dataset.notifWidget = 'true';
    widget.innerHTML = `<button type="button" class="notif-bell" aria-label="Notifications" aria-expanded="false">
      <span aria-hidden="true">🔔</span><span class="notif-badge hidden" data-notif-count>0</span></button>
      <div class="notif-drawer hidden" role="region" aria-label="Live notifications">
        <div class="notif-drawer-head"><strong>Live notifications</strong>
          <button type="button" class="demo-fill-btn" data-notif-read-all>Mark all read</button></div>
        <div class="notif-items" data-notif-items><div class="empty">Loading notifications…</div></div>
      </div>`;
    const mini = host.querySelector('.profile-mini');
    if (mini) mini.before(widget);
    else host.appendChild(widget);

    const bell = widget.querySelector('.notif-bell');
    const drawer = widget.querySelector('.notif-drawer');
    const badge = widget.querySelector('[data-notif-count]');
    const listNode = widget.querySelector('[data-notif-items]');
    let items = [];

    const renderList = () => {
      const unread = items.filter(n => !n.read).length;
      badge.textContent = unread > 99 ? '99+' : String(unread);
      badge.classList.toggle('hidden', unread === 0);
      listNode.innerHTML = items.length ? items.slice(0, 15).map(n => `
        <button type="button" class="notif-item ${n.read ? '' : 'unread'}" data-notif-id="${n.id}">
          <span>${this.escape(n.message)}</span>
          <small>${new Date(n.createdAt).toLocaleString()}</small>
        </button>`).join('') : '<div class="empty">No notifications yet.</div>';
    };

    const load = async () => {
      try {
        items = await this.request('/notifications');
        renderList();
      } catch (err) { /* ignore transient error */ }
    };

    bell.addEventListener('click', () => {
      const open = drawer.classList.toggle('hidden');
      bell.setAttribute('aria-expanded', String(!open));
    });
    document.addEventListener('click', event => {
      if (!widget.contains(event.target)) {
        drawer.classList.add('hidden');
        bell.setAttribute('aria-expanded', 'false');
      }
    });
    widget.querySelector('[data-notif-read-all]').addEventListener('click', async () => {
      try {
        await this.request('/notifications/read-all', { method: 'POST' });
        items = items.map(n => ({ ...n, read: true }));
        renderList();
      } catch (err) { this.toast(err.message); }
    });
    listNode.addEventListener('click', async event => {
      const row = event.target.closest('[data-notif-id]');
      if (!row) return;
      const id = Number(row.dataset.notifId);
      try {
        await this.request(`/notifications/${id}/read`, { method: 'PATCH' });
        items = items.map(n => n.id === id ? { ...n, read: true } : n);
        renderList();
      } catch (err) { /* ignore */ }
    });

    await load();
    this.connectNotificationStream(item => {
      if (!items.some(existing => existing.id === item.id)) {
        items.unshift(item);
        renderList();
        this.toast(`🔔 ${item.message}`);
      }
    }, load);
  },
  async connectNotificationStream(onNotification, fallbackRefresh) {
    try {
      const response = await fetch(`${API_BASE}/notifications/stream`, {
        headers: { Authorization: `Bearer ${this.token()}` }
      });
      if (!response.ok || !response.body) throw new Error('Stream unavailable');
      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let buffer = '';
      while (true) {
        const { value, done } = await reader.read();
        if (done) break;
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split('\n\n');
        buffer = events.pop() || '';
        for (const raw of events) {
          const lines = raw.split('\n');
          let eventName = 'message';
          let dataLine = '';
          for (const line of lines) {
            if (line.startsWith('event:')) eventName = line.slice(6).trim();
            else if (line.startsWith('data:')) dataLine += line.slice(5).trim();
          }
          if (eventName === 'notification' && dataLine) {
            try { onNotification(JSON.parse(dataLine)); } catch (_) {}
          }
        }
      }
    } catch (_) {
      setTimeout(() => { if (this.token()) fallbackRefresh(); }, 15000);
    }
  }
};
document.addEventListener('click', event => {
  if (event.target.closest('[data-logout]')) Portal.logout();
  if (event.target.closest('[data-menu]')) document.querySelector('.sidebar')?.classList.toggle('open');
});
document.addEventListener('DOMContentLoaded', () => {
  if (!Portal.token()) return;
  const miniDot = document.querySelector('.profile-mini .profile-dot');
  const user = Portal.user();
  if (miniDot && user) {
    const src = Portal.aiAvatar(Portal.role(), user.displayName || user.email || Portal.role());
    miniDot.innerHTML = `<img src="${Portal.escape(src)}" alt="AI profile photo" class="profile-dot-img">`;
  }
  Portal.initNotifications();
  document.querySelectorAll('.side-links, .nav-links').forEach(nav => {
    if (nav.querySelector('[data-directory-link]')) return;
    const link = document.createElement('a');
    link.href = 'directories.html';
    link.textContent = nav.classList.contains('side-links') ? '▦  Directories' : 'Directories';
    link.dataset.directoryLink = 'true';
    nav.appendChild(link);
  });
});
