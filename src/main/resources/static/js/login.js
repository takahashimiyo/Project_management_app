const toggle = document.querySelector('.show');
const password = document.querySelector('#password');
toggle.addEventListener('click', () => {
  const show = password.type === 'password';
  password.type = show ? 'text' : 'password';
  toggle.setAttribute('aria-pressed', String(show));
  toggle.setAttribute('aria-label', show ? 'パスワードを隠す' : 'パスワードを表示');
  toggle.textContent = show ? '非表示' : '表示';
});
