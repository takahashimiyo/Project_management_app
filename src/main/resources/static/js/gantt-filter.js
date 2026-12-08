document.querySelectorAll('[data-gantt-filter]').forEach(form => {
  const select = form.elements.assigneeId;
  const label = form.querySelector('[data-gantt-label]');
  const update = () => { label.textContent = select.value ? select.selectedOptions[0].textContent : ''; };
  select.addEventListener('change', update);
  update();
  form.addEventListener('submit', event => {
    event.preventDefault();
    const url = new URL(form.action, window.location.href);
    url.searchParams.set('tab', 'gantt');
    if (select.value) url.searchParams.set('assigneeId', select.value);
    window.location.assign(url.toString());
  });
});
