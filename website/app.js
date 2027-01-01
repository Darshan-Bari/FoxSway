const $ = selector => document.querySelector(selector);
const gallery = $('.gallery');
const stage = $('.stage');
const device = $('.device');
const images = [...device.querySelectorAll('img')];
const preview = $('#preview');
const updates = $('#updates');
const reduce = matchMedia('(prefers-reduced-motion: reduce)');
const wrap = index => ((index % images.length) + images.length) % images.length;

let position = 0;
let current = 0;
let drag;
let moved = false;
let visible = false;
let hovering = false;
let timer;
let frame;

// Keep the phone stationary. Each screenshot takes the closest slot in a
// horizontal strip, wrapping to the other side only when completely hidden.
function draw(value) {
  position = value;
  images.forEach((image, index) => {
    const distance = index - position;
    const offset = distance - images.length * Math.round(distance / images.length);
    image.style.transform = 'translateX(' + offset * 100 + '%)';
  });
}

function schedule() {
  clearTimeout(timer);
  if (!visible || document.hidden || reduce.matches || drag || hovering ||
      device.matches(':focus-visible') || preview.open || updates.open) return;
  timer = setTimeout(() => show(current + 1, true), 6200);
}

function show(index, automatic = false) {
  cancelAnimationFrame(frame);
  current = index;
  const image = images[wrap(index)];
  const name = image.dataset.name;
  device.setAttribute('aria-label', 'Enlarge ' + name + ' screenshot');
  if (preview.open) {
    $('#preview img').src = image.src;
    $('#preview img').alt = image.alt;
    $('#screen-title').textContent = name;
  } else if (!automatic) {
    $('#announce').textContent = name;
  }

  if (reduce.matches || preview.open || position === index) {
    draw(index);
  } else {
    const start = position;
    const startTime = performance.now();
    const duration = automatic ? 680 : 340;
    function slide(now) {
      const t = Math.min(1, Math.max(0, now - startTime) / duration);
      const progress = automatic ? t * t * (3 - 2 * t) : 1 - (1 - t) ** 3;
      draw(start + (index - start) * progress);
      if (t < 1) frame = requestAnimationFrame(slide);
    }
    frame = requestAnimationFrame(slide);
  }
  schedule();
}

device.addEventListener('click', event => {
  if (event.detail && moved) return;
  preview.showModal();
  show(Math.round(position));
});
preview.querySelector('.back').onclick = () => show(current - 1);
preview.querySelector('.forward').onclick = () => show(current + 1);
for (const section of [gallery, preview]) {
  section.addEventListener('keydown', event => {
    if (!['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    event.preventDefault();
    show(current + (event.key === 'ArrowRight' ? 1 : -1));
  });
}

stage.addEventListener('pointerdown', event => {
  if (event.button !== 0 || !event.isPrimary) return;
  clearTimeout(timer);
  cancelAnimationFrame(frame);
  moved = false;
  drag = { id: event.pointerId, x: event.clientX, start: position, width: device.clientWidth };
});
stage.addEventListener('pointermove', event => {
  if (event.pointerId !== drag?.id) return;
  const delta = drag.x - event.clientX;
  if (!moved && Math.abs(delta) < 7) return;
  if (!moved) {
    moved = true;
    stage.setPointerCapture(event.pointerId);
    stage.classList.add('dragging');
  }
  draw(drag.start + Math.max(-1, Math.min(1, delta / drag.width)));
});

function endDrag(event) {
  if (event.pointerId !== drag?.id) return;
  const distance = position - drag.start;
  const start = Math.round(drag.start);
  drag = null;
  stage.classList.remove('dragging');
  if (moved && event.type === 'pointerup' && Math.abs(distance) > .16) {
    show(start + Math.sign(distance));
  } else if (position !== start || current !== start) {
    show(start);
  } else {
    schedule();
  }
}
window.addEventListener('pointerup', endDrag);
window.addEventListener('pointercancel', endDrag);
device.addEventListener('focus', schedule);
device.addEventListener('blur', schedule);
stage.addEventListener('pointerenter', event => {
  hovering = event.pointerType === 'mouse';
  schedule();
});
stage.addEventListener('pointerleave', () => {
  hovering = false;
  schedule();
});
document.addEventListener('visibilitychange', schedule);
reduce.addEventListener('change', () => show(current));
new IntersectionObserver(([entry]) => {
  visible = entry.isIntersecting;
  schedule();
}).observe(gallery);
draw(0);

// The hash is also the desktop QR destination and the README install link.
function route() {
  if (location.hash === '#obtainium') {
    if (!updates.open) updates.showModal();
  } else if (updates.open) {
    updates.close();
  }
  schedule();
}

for (const dialog of [updates, preview]) {
  dialog.querySelector('.close').onclick = () => dialog.close();
  dialog.addEventListener('click', event => {
    if (event.target !== dialog) return;
    const rect = dialog.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right ||
        event.clientY < rect.top || event.clientY > rect.bottom) dialog.close();
  });
  dialog.addEventListener('close', () => {
    if (dialog === updates && location.hash === '#obtainium') {
      history.replaceState(null, '', location.pathname + location.search);
    }
    $('.status').textContent = '';
    schedule();
  });
}
window.addEventListener('hashchange', route);
route();

$('.copy-url').onclick = async () => {
  const input = $('.source input');
  try {
    await navigator.clipboard.writeText(input.value);
    $('.status').textContent = 'Copied to clipboard';
  } catch {
    input.focus();
    input.select();
    $('.status').textContent = 'Link selected. Use Copy to save it.';
  }
};

function menu(open) {
  $('#nav').classList.toggle('open', open);
  $('.menu').setAttribute('aria-expanded', String(open));
  $('.menu use').setAttribute('href', open ? '#i-close' : '#i-menu');
}
$('.menu').onclick = event => {
  const open = !$('#nav').classList.contains('open');
  menu(open);
  if (open && !event.detail) $('#nav a').focus();
};
document.addEventListener('focusin', event => {
  if ($('#nav').classList.contains('open') && !event.target.closest('#nav, .menu')) menu(false);
});
document.addEventListener('click', event => {
  if (!event.target.closest('.menu')) menu(false);
});
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && $('#nav').classList.contains('open')) {
    menu(false);
    $('.menu').focus();
  }
});

// Keep the release-time total if GitHub is unavailable.
fetch('https://raw.githubusercontent.com/Darshan-Bari/FoxSway/badges/apk-downloads.json',
  { credentials: 'omit', referrerPolicy: 'no-referrer' })
  .then(response => response.ok ? response.json() : null)
  .then(data => {
    if (/^\d+$/.test(data?.message) && Number(data.message) >= Number($('#downloads').textContent.replaceAll(',', ''))) {
      $('#downloads').textContent = Number(data.message).toLocaleString('en-US');
    }
  })
  .catch(() => {});

fetch('https://api.github.com/repos/Darshan-Bari/FoxSway',
  { credentials: 'omit', referrerPolicy: 'no-referrer' })
  .then(response => response.ok ? response.json() : null)
  .then(data => {
    if (Number.isInteger(data?.stargazers_count)) {
      $('#stars').textContent = data.stargazers_count.toLocaleString('en-US');
    }
  })
  .catch(() => {});
