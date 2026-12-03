(() => {
  const button = document.querySelector('.mobile-menu-toggle');
  const navigation = document.getElementById('main-navigation');
  if (!button || !navigation) return;
  const mobile = window.matchMedia('(max-width: 700px)');

  function setOpen(open) {
    navigation.hidden = mobile.matches && !open;
    button.setAttribute('aria-expanded', String(mobile.matches && open));
    button.setAttribute('aria-label', open ? 'メニューを閉じる' : 'メニューを開く');
    document.body.classList.toggle('menu-open', mobile.matches && open);
  }
  function updateLayout() {
    button.hidden = !mobile.matches;
    setOpen(false);
  }
  document.documentElement.classList.add('navigation-ready');
  button.addEventListener('click', () => setOpen(button.getAttribute('aria-expanded') !== 'true'));
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && mobile.matches && button.getAttribute('aria-expanded') === 'true') {
      setOpen(false);
      button.focus();
    }
  });
  mobile.addEventListener('change', updateLayout);
  updateLayout();
})();
