document.querySelectorAll('[data-list-filter]').forEach(form => {
  form.addEventListener('submit', event => {
    event.preventDefault();
    const url = new URL(form.action, window.location.href);
    const status = form.elements.filterStatus.value;
    if (status === 'incomplete') url.searchParams.set('completion', 'incomplete');
    else if (status) url.searchParams.set('status', status);
    for (const name of ['assignee', 'due']) {
      const control = form.elements[name];
      if (control && control.value) url.searchParams.set(name, control.value);
    }
    window.location.assign(url.toString());
  });
});
