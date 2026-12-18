document.addEventListener('DOMContentLoaded', () => {
  const dashboard = document.querySelector('[data-dashboard]');
  if (!dashboard || !Portal.requireAuth(dashboard.dataset.dashboard)) return;

  const role = dashboard.dataset.dashboard;
  const labels = {
    STUDENT: {
      title: 'Student career assistant',
      intro: 'Ask about resumes, interviews, career paths, skills, or internship preparation.',
      suggestions: ['Review my resume summary', 'Help me prepare for an interview', 'What skills should I learn next?']
    },
    COMPANY: {
      title: 'Recruitment assistant',
      intro: 'Get help with role descriptions, skills-based recruitment, and candidate summaries you provide.',
      suggestions: ['Draft an internship description', 'Create a skills-based interview rubric', 'Summarize this candidate profile and identify strengths: [paste profile details]']
    },
    COLLEGE: {
      title: 'Placement assistant',
      intro: 'Get help with placement planning, aggregate insights, and skills-gap analysis from data you provide.',
      suggestions: ['Suggest a campus placement plan', 'Analyze these aggregate placement figures: [paste totals only]', 'Identify common skill gaps from these aggregate skills: [paste skills]']
    },
    ADMIN: {
      title: 'Platform governance assistant',
      intro: 'Review portal-wide statistics, governance workflows, and system oversight recommendations.',
      suggestions: ['Summarize portal governance checklist', 'How should I audit pending student verifications?', 'Give platform oversight recommendations']
    }
  }[role];
  if (!labels) return;

  const launcher = document.createElement('button');
  launcher.type = 'button';
  launcher.className = 'ai-launcher';
  launcher.setAttribute('aria-label', 'Open AI assistant');
  launcher.setAttribute('aria-haspopup', 'dialog');
  launcher.textContent = '✦';

  const panel = document.createElement('section');
  panel.className = 'ai-panel';
  panel.hidden = true;
  panel.setAttribute('role', 'dialog');
  panel.setAttribute('aria-modal', 'false');
  panel.id = 'ai-assistant';
  panel.setAttribute('aria-label', labels.title);
  panel.innerHTML = `<header class="ai-header"><div><span class="ai-kicker">SKILLBRIDGE AI</span><h2>${labels.title}</h2></div>
    <button class="ai-close" type="button" aria-label="Close assistant">×</button></header>
    <div class="ai-messages" aria-live="polite"><div class="ai-message ai-message-assistant">${labels.intro}</div>
    <div class="ai-suggestions">${labels.suggestions.map(text => `<button type="button" class="ai-suggestion">${Portal.escape(text)}</button>`).join('')}</div></div>
    <p class="ai-privacy">Powered by SkillBridge Profile AI (uses your live MySQL profile; upgrades to Azure OpenAI when configured). Don’t include passwords or tokens.</p>
    <form class="ai-form"><label class="sr-only" for="ai-question">Ask the assistant</label>
      <textarea id="ai-question" name="message" rows="2" maxlength="2000" placeholder="Ask a question…" required></textarea>
      <button class="btn btn-primary" type="submit">Send</button></form>`;
  document.body.append(launcher, panel);

  const messages = panel.querySelector('.ai-messages');
  const textarea = panel.querySelector('#ai-question');
  const submit = panel.querySelector('[type=submit]');
  const addMessage = (text, kind) => {
    const message = document.createElement('div');
    message.className = `ai-message ai-message-${kind}`;
    message.textContent = text;
    messages.appendChild(message);
    message.scrollIntoView({ block: 'nearest' });
    return message;
  };

  if (location.hash === '#ai-assistant') {
    panel.hidden = false;
    launcher.setAttribute('aria-expanded', 'true');
  }
  launcher.addEventListener('click', () => {
    panel.hidden = !panel.hidden;
    launcher.setAttribute('aria-expanded', String(!panel.hidden));
    if (!panel.hidden) textarea.focus();
  });
  window.addEventListener('hashchange', () => {
    if (location.hash === '#ai-assistant') {
      panel.hidden = false;
      launcher.setAttribute('aria-expanded', 'true');
    }
  });
  panel.querySelector('.ai-close').addEventListener('click', () => {
    panel.hidden = true;
    launcher.setAttribute('aria-expanded', 'false');
    launcher.focus();
  });
  panel.querySelectorAll('.ai-suggestion').forEach(button => button.addEventListener('click', () => {
    textarea.value = button.textContent;
    textarea.focus();
  }));
  panel.querySelector('.ai-form').addEventListener('submit', async event => {
    event.preventDefault();
    const question = textarea.value.trim();
    if (!question) return;
    addMessage(question, 'user');
    textarea.value = '';
    submit.disabled = true;
    submit.textContent = 'Thinking…';
    const pending = addMessage('Preparing a response…', 'assistant');
    try {
      const result = await Portal.request('/assistant/chat', {
        method: 'POST',
        body: JSON.stringify({ message: question })
      });
      pending.textContent = result.answer;
    } catch (error) {
      pending.textContent = `I couldn’t get a response: ${error.message}`;
      pending.classList.add('ai-message-error');
    } finally {
      submit.disabled = false;
      submit.textContent = 'Send';
      textarea.focus();
    }
  });
});
