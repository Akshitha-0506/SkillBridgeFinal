document.addEventListener('DOMContentLoaded', () => {
  const data = window.RAMA_DEMO_DATA;
  document.querySelector('#home-college-count').textContent = data.colleges.length;
  document.querySelector('#home-student-count').textContent = data.students.length;
  document.querySelector('#home-company-count').textContent = data.companies.length;
});
