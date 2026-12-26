// Installed only after a user presses Sign in. The website submits its own
// form, including all of Moodle's fields. Never read credentials from the page.
(function () {
  'use strict';
  const origin = 'https://pegas.bsuedu.ru';
  function loginForm() {
    if (window !== window.top || location.origin !== origin || location.pathname !== '/login/index.php') return null;
    const form = document.getElementById('login');
    if (!(form instanceof HTMLFormElement) || form.method.toLowerCase() !== 'post' ||
        form.action !== origin + '/login/index.php' || (form.target && form.target !== '_self')) return null;
    const user = form.querySelector('input#username[name="username"]');
    const pass = form.querySelector('input#password[name="password"][type="password"]');
    const submit = form.querySelector('button#loginbtn[type="submit"]');
    if (!user || !pass || !submit || user.form !== form || pass.form !== form || submit.form !== form ||
        submit.hasAttribute('formaction') || submit.hasAttribute('formtarget') ||
        submit.hasAttribute('formmethod') || submit.disabled ||
        form.querySelector('[data-sitekey], .g-recaptcha, .h-captcha, input[name="captcha"]')) return null;
    return {user, pass, submit};
  }
  if (!loginForm()) return false;
  function receive(event) {
    if (typeof event.data !== 'string' || event.data.indexOf('belgu-pegas-login:') !== 0) return;
    window.removeEventListener('message', receive);
    const controls = loginForm();
    if (!controls) return;
    const pair = JSON.parse(event.data.substring('belgu-pegas-login:'.length));
    if (!Array.isArray(pair) || pair.length !== 2 || !pair[0] || !pair[1]) return;
    controls.user.value = pair[0];
    controls.pass.value = pair[1];
    controls.submit.click();
  }
  window.addEventListener('message', receive);
  window.setTimeout(function () { window.removeEventListener('message', receive); }, 10000);
  return true;
})()
