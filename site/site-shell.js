(() => {
  const header = document.querySelector('.site-header');
  const button = header?.querySelector('.site-menu-button');
  const nav = header?.querySelector('.site-nav');
  if (header && button && nav) {
    const close = () => {
      header.classList.remove('menu-open');
      button.setAttribute('aria-expanded', 'false');
    };
    button.addEventListener('click', () => {
      const open = button.getAttribute('aria-expanded') !== 'true';
      header.classList.toggle('menu-open', open);
      button.setAttribute('aria-expanded', String(open));
    });
    nav.addEventListener('click', event => {
      if (event.target instanceof HTMLAnchorElement) close();
    });
    document.addEventListener('keydown', event => {
      if (event.key === 'Escape') close();
    });
  }
  document.querySelectorAll('a[data-lang]').forEach(link => {
    link.addEventListener('click', () => {
      try { localStorage.setItem('castbay-lang', link.dataset.lang); } catch (_) {}
    });
  });
})();
