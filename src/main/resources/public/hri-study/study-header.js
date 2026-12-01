(() => {
  const themeKey = 'coordination-study.theme';
  const root = document.documentElement;
  try {
    if (localStorage.getItem(themeKey) === 'light') root.dataset.theme = 'light';
  } catch {
    // The controls also work when the browser blocks storage.
  }

  function addThemeControl(nav) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'utility theme-toggle';
    button.innerHTML = '<svg aria-hidden="true" viewBox="0 0 24 24">' +
      '<use class="sun" href="study-icons.svg#sun"></use>' +
      '<use class="moon" href="study-icons.svg#moon"></use></svg>';
    function label() {
      const dark = root.dataset.theme === 'dark';
      button.title = dark ? 'Use light mode' : 'Use dark mode';
      button.setAttribute('aria-label', button.title);
    }
    button.addEventListener('click', () => {
      root.dataset.theme = root.dataset.theme === 'dark' ? 'light' : 'dark';
      label();
      try { localStorage.setItem(themeKey, root.dataset.theme); } catch { /* Page-only preference. */ }
    });
    label();
    nav.prepend(button);
  }

  function addPrivacyDialog(link) {
    const dialog = document.createElement('dialog');
    dialog.className = 'privacy-dialog';
    dialog.setAttribute('aria-labelledby', 'privacy-heading');
    dialog.innerHTML = '<header><h2 id="privacy-heading">Privacy statement</h2></header>' +
      '<div class="privacy-body" role="region" tabindex="0" aria-label="Privacy information"></div>' +
      '<form method="dialog"><button class="secondary" autofocus>Close</button></form>';
    const body = dialog.querySelector('.privacy-body');
    document.body.append(dialog);
    link.setAttribute('aria-haspopup', 'dialog');
    let loaded = false;
    let loading = false;
    link.addEventListener('click', async event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      dialog.showModal();
      body.scrollTop = 0;
      if (loaded || loading) return;
      loading = true;
      body.textContent = 'Loading privacy information…';
      try {
        const response = await fetch(link.href);
        if (!response.ok) throw Error('Privacy notice unavailable');
        const page = new DOMParser().parseFromString(await response.text(), 'text/html');
        const notice = page.getElementById('privacy-notice');
        if (!notice) throw Error('Privacy notice missing');
        body.replaceChildren(...notice.querySelectorAll(':scope > :not(h1)'));
        loaded = true;
      } catch {
        const fallback = link.cloneNode(false);
        fallback.removeAttribute('aria-haspopup');
        fallback.textContent = 'Open the privacy statement in a new tab';
        body.replaceChildren(fallback);
      } finally {
        loading = false;
      }
    });
  }

  document.addEventListener('DOMContentLoaded', () => {
    addThemeControl(document.querySelector('.header-actions'));
    const privacy = document.querySelector('.privacy-link');
    if (privacy && typeof HTMLDialogElement !== 'undefined') addPrivacyDialog(privacy);
  }, { once: true });
})();
