document.querySelectorAll('[data-list-filter]').forEach(form => {
  form.querySelectorAll('[data-show-selection]').forEach(select => {
    const description = select.parentElement.querySelector('[data-selection]');
    const update = () => { description.textContent = select.value ? select.selectedOptions[0].textContent : ''; };
    select.addEventListener('change', update);
    update();
  });
  form.addEventListener('submit', event => {
    event.preventDefault();
    const url = new URL(form.action, window.location.href);
    const status = form.elements.filterStatus.value;
    if (status === 'incomplete') url.searchParams.set('completion', 'incomplete');
    else if (status) url.searchParams.set('status', status);
    for (const name of ['assignee', 'due', 'client', 'manager']) {
      const control = form.elements[name];
      if (control && control.value) url.searchParams.set(name, control.value);
    }
    window.location.assign(url.toString());
  });
});
