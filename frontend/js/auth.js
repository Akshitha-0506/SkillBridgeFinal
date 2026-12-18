document.addEventListener('DOMContentLoaded', () => {
  const form = document.querySelector('[data-auth-form]');
  if (!form) return;

  const roleConfig = {
    student: {
      eyebrow: 'Student workspace',
      asideTitle: 'Know your strengths. Find your next step.',
      asideCopy: 'Build your skills profile, analyze your resume, take coding assessments, and discover matched opportunities.',
      profileTitle: 'Student Talent Profile',
      profileNote: 'AI skill recommendations, ATS resume scoring & readiness index',
      avatar: 'assets/avatars/student-1.jpg',
      formTitle: 'Student sign in',
      formSubtitle: 'Continue building your career journey.',
      emailLabel: 'Email',
      submitLabel: 'Sign in to Student',
      registerText: 'Create a student account',
      registerHref: 'student-register.html'
    },
    college: {
      eyebrow: 'College workspace',
      asideTitle: 'Turn student potential into career readiness.',
      asideCopy: 'Monitor department readiness, track live assessments, and unlock advanced placement analytics.',
      profileTitle: 'Institution Placement Profile',
      profileNote: 'Department analytics, skill-gap heatmaps & live placement outcomes',
      avatar: 'assets/avatars/college-1.jpg',
      formTitle: 'College sign in',
      formSubtitle: 'Access your institution dashboard.',
      emailLabel: 'Institution email',
      submitLabel: 'Sign in to College',
      registerText: 'Create a college account',
      registerHref: 'college-register.html'
    },
    company: {
      eyebrow: 'Company workspace',
      asideTitle: 'Meet emerging talent with the skills you need.',
      asideCopy: 'Post jobs and internships, benchmark verified skills, and connect with campus talent in real time.',
      profileTitle: 'Employer Hiring Profile',
      profileNote: 'Skill matching, assessment leaderboards & hiring funnel analytics',
      avatar: 'assets/avatars/company-1.jpg',
      formTitle: 'Company sign in',
      formSubtitle: 'Access your talent workspace.',
      emailLabel: 'Company email',
      submitLabel: 'Sign in to Company',
      registerText: 'Create a company account',
      registerHref: 'company-register.html'
    },
    admin: {
      eyebrow: 'Platform administration',
      asideTitle: 'Govern the entire academic–industry ecosystem.',
      asideCopy: 'Audit user accounts, oversee colleges and employers, verify student profiles, monitor virtual classes, and broadcast portal announcements.',
      profileTitle: 'Central Portal Governance',
      profileNote: 'Platform analytics, account oversight, verification audit & broadcast controls',
      avatar: 'assets/avatars/college-1.jpg',
      formTitle: 'Admin sign in',
      formSubtitle: 'Access central SkillBridge administration.',
      emailLabel: 'Admin email',
      submitLabel: 'Sign in to Admin',
      registerText: '',
      registerHref: ''
    }
  };

  let pickerTab = (form.dataset.role || 'student').toLowerCase();
  let accountsCache = null;

  const applyRole = roleKey => {
    const key = roleConfig[roleKey] ? roleKey : 'student';
    const cfg = roleConfig[key];
    form.dataset.role = key;
    document.querySelectorAll('[data-role-tab]').forEach(tab => {
      const active = tab.dataset.roleTab === key;
      tab.classList.toggle('active', active);
      tab.setAttribute('aria-selected', String(active));
    });
    const setText = (sel, text) => { const el = document.querySelector(sel); if (el) el.textContent = text; };
    setText('[data-aside-eyebrow]', cfg.eyebrow);
    setText('[data-aside-title]', cfg.asideTitle);
    setText('[data-aside-copy]', cfg.asideCopy);
    setText('[data-aside-profile-title]', cfg.profileTitle);
    setText('[data-aside-profile-note]', cfg.profileNote);
    setText('[data-form-title]', cfg.formTitle);
    setText('[data-form-subtitle]', cfg.formSubtitle);
    setText('[data-email-label]', cfg.emailLabel);
    setText('[data-submit-label]', cfg.submitLabel);
    const regLink = document.querySelector('[data-register-link]');
    if (regLink) {
      const regWrap = regLink.closest('p');
      if (cfg.registerHref) {
        if (regWrap) regWrap.classList.remove('hidden');
        regLink.href = cfg.registerHref;
        regLink.textContent = cfg.registerText;
      } else if (regWrap) {
        regWrap.classList.add('hidden');
      }
    }
    document.querySelectorAll('[data-aside-avatar],[data-card-avatar]').forEach(img => {
      img.src = cfg.avatar;
    });
    const msg = form.querySelector('[data-message]');
    if (msg) { msg.textContent = ''; msg.className = 'notice hidden'; }
  };

  if (form.dataset.mode !== 'register') {
    const requestedRole = new URLSearchParams(window.location.search).get('role');
    if (requestedRole && roleConfig[requestedRole.toLowerCase()]) {
      applyRole(requestedRole.toLowerCase());
    } else if (document.querySelector('[data-role-tab]')) {
      applyRole((form.dataset.role || 'student').toLowerCase());
    }
    pickerTab = (form.dataset.role || 'student').toLowerCase();

    document.querySelectorAll('[data-role-tab]').forEach(tab => {
      tab.addEventListener('click', () => {
        applyRole(tab.dataset.roleTab);
        pickerTab = tab.dataset.roleTab;
        if (accountsCache) renderPicker();
      });
    });

    const demoBar = document.querySelector('.demo-fill-bar');
    const demoBtn = document.querySelector('[data-demo-fill]');
    let picker = null;

    const renderPicker = () => {
      if (!picker || !accountsCache) return;
      const groups = {
        student: (accountsCache.students || []).filter(item => item.demoData),
        college: (accountsCache.colleges || []).filter(item => item.demoData),
        company: (accountsCache.companies || []).filter(item => item.demoData),
        admin: (accountsCache.admins || []).filter(item => item.demoData)
      };
      picker.querySelectorAll('[data-picker-tab]').forEach(btn => {
        const key = btn.dataset.pickerTab;
        const label = key === 'student' ? 'Students' : key === 'college' ? 'Colleges' : key === 'company' ? 'Companies' : 'Admins';
        btn.textContent = `${label} (${groups[key].length})`;
        btn.classList.toggle('active', key === pickerTab);
      });
      const query = (picker.querySelector('.demo-picker-search')?.value || '').trim().toLowerCase();
      const rows = (groups[pickerTab] || []).filter(item =>
        `${item.name} ${item.email} ${item.meta}`.toLowerCase().includes(query)
      );
      const listNode = picker.querySelector('.demo-picker-list');
      listNode.innerHTML = rows.length ? rows.map(item => `
        <button type="button" class="demo-account-item"
          data-pick-role="${Portal.escape(item.role.toLowerCase())}"
          data-pick-email="${Portal.escape(item.email)}"
          data-pick-name="${Portal.escape(item.name)}">
          <div>
            <strong>${Portal.escape(item.name)}</strong>
            <span class="demo-account-email">${Portal.escape(item.email)}</span>
            <small>${Portal.escape(item.meta || '')}</small>
          </div>
          <span class="badge">Demo</span>
        </button>`).join('') : '<div class="muted" style="padding:10px;text-align:center;font-size:.82rem">No matching accounts found.</div>';
    };

    const togglePicker = async () => {
      if (!demoBar) return;
      if (!picker) {
        picker = document.createElement('div');
        picker.className = 'demo-picker';
        picker.innerHTML = `
          <div class="demo-picker-tabs">
            <button type="button" class="demo-picker-tab active" data-picker-tab="student">Students</button>
            <button type="button" class="demo-picker-tab" data-picker-tab="college">Colleges</button>
            <button type="button" class="demo-picker-tab" data-picker-tab="company">Companies</button>
            <button type="button" class="demo-picker-tab" data-picker-tab="admin">Admins</button>
          </div>
          <input type="search" class="demo-picker-search" placeholder="Search demo accounts…">
          <div class="demo-picker-list"><div class="muted" style="padding:10px;text-align:center;font-size:.82rem">Loading demo accounts…</div></div>`;
        demoBar.after(picker);

        picker.querySelectorAll('[data-picker-tab]').forEach(btn => {
          btn.addEventListener('click', () => {
            pickerTab = btn.dataset.pickerTab;
            renderPicker();
          });
        });
        picker.querySelector('.demo-picker-search').addEventListener('input', renderPicker);
        picker.querySelector('.demo-picker-list').addEventListener('click', event => {
          const item = event.target.closest('.demo-account-item');
          if (!item) return;
          const selectedRole = item.dataset.pickRole;
          const email = item.dataset.pickEmail;
          const name = item.dataset.pickName;

          applyRole(selectedRole);
          const emailInput = form.querySelector('input[name="email"]');
          const passwordInput = form.querySelector('input[name="password"]');
          if (emailInput) emailInput.value = email;
          if (passwordInput) passwordInput.value = 'Demo@Portal2026';
          const msg = form.querySelector('[data-message]');
          if (msg) {
            msg.textContent = `Selected demo account: ${name} (${email}). Click Sign in to continue.`;
            msg.className = 'notice success';
          }
        });
      } else {
        picker.classList.toggle('hidden');
      }

      if (!accountsCache && !picker.classList.contains('hidden')) {
        try {
          accountsCache = await Portal.request('/auth/accounts');
          renderPicker();
        } catch (err) {
          picker.querySelector('.demo-picker-list').innerHTML =
            `<div class="notice error" style="margin:0">${Portal.escape(err.message)}</div>`;
        }
      }
    };

    if (demoBtn) {
      demoBtn.textContent = 'View all demo accounts';
      demoBtn.addEventListener('click', togglePicker);
    }

    const options = document.createElement('div');
    options.className = 'login-options';
    options.innerHTML = '<label><input type="checkbox" name="rememberMe"> Remember me</label><button class="text-link" type="button" data-forgot-password>Forgot password?</button>';
    form.querySelector('[data-message]')?.before(options);
    form.querySelector('[data-forgot-password]')?.addEventListener('click', () => {
      const message = form.querySelector('[data-message]');
      message.textContent = 'Password recovery is not configured because no verified email service is connected. Contact your portal administrator; no reset was sent.';
      message.className = 'notice error';
    });
  }

  form.addEventListener('submit', async event => {
    event.preventDefault();
    const role = form.dataset.role.toUpperCase();
    const endpoint = form.dataset.mode === 'register'
      ? `/auth/${role.toLowerCase()}/register` : '/auth/login';
    const formData = Portal.formData(form);
    const remember = formData.rememberMe === 'on';
    delete formData.rememberMe;
    if (form.dataset.mode !== 'register') formData.role = role;
    const result = await Portal.handleForm(form, endpoint, form.dataset.mode === 'register' ? 'Account created. Signing you in…' : 'Signed in successfully…', formData);
    if (result) Portal.saveAuth(result, form.dataset.mode === 'register' || remember);
  });
});
