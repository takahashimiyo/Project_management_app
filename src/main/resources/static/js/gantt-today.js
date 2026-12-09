(() => {
  // Let the browser restore its own scroll position on history traversal.
  const navigation = performance.getEntriesByType?.('navigation')[0];
  if (navigation?.type === 'back_forward') return;

  const scroll = document.querySelector('.gantt-scroll');
  if (!scroll) return;
  const max = Math.max(0, scroll.scrollWidth - scroll.clientWidth);
  const position = scroll.dataset.todayPosition;
  if (position === 'before') {
    scroll.scrollLeft = 0;
  } else if (position === 'after') {
    scroll.scrollLeft = max;
  } else if (position === 'within') {
    const day = scroll.querySelector('.gantt-day.today');
    const fixed = scroll.querySelector('.gantt-heading');
    if (!day || !fixed) return;
    const box = scroll.getBoundingClientRect();
    const dayBox = day.getBoundingClientRect();
    const fixedWidth = Math.min(scroll.clientWidth, fixed.getBoundingClientRect().width);
    const center = box.left + scroll.clientLeft + fixedWidth + (scroll.clientWidth - fixedWidth) / 2;
    const target = scroll.scrollLeft + dayBox.left + dayBox.width / 2 - center;
    scroll.scrollLeft = Math.max(0, Math.min(max, target));
  }
})();
