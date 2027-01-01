const $ = selector => document.querySelector(selector);
const gallery = $('.gallery');
const stage = $('.stage');
const device = $('.device');
const vinyl = $('.vinyl');
const images = [...device.querySelectorAll('img')];
const preview = $('#preview');
const updates = $('#updates');
const reduce = matchMedia('(prefers-reduced-motion: reduce)');
const slideInterval = 1500;
const wrap = index => ((index % images.length) + images.length) % images.length;

// Two passes through the gallery make one turn of the record.
const turnDuration = slideInterval * images.length * 2;
const turn = $('.record-label').animate(
  [{ transform: 'rotate(0turn)' }, { transform: 'rotate(1turn)' }],
  { duration: turnDuration, iterations: Infinity }
);
turn.pause();

let position = 0;
let current = 0;
let drag;
let moved = false;
let visible = false;
let timer;
let frame;

// Slide the next page over the previous one, like switching Android apps.
// Reuse the same five images and wrap each one outside the visible screen.
function draw(value) {
  position = value;
  images.forEach((image, index) => {
    const distance = index - position;
    const offset = distance - images.length * Math.round(distance / images.length);
    const hidden = Math.abs(offset) >= 1;
    if (image.hidden !== hidden) image.hidden = hidden;
    if (hidden) return;
    const depth = Math.max(0, -offset);
    const x = offset < 0 ? offset * 32 : offset * 101;
    image.style.zIndex = offset < 0 ? 0 : 1;
    image.style.transform = 'translateX(' + x + '%) scale(' + (1 - depth * .1) + ')';
    image.style.opacity = 1 - depth * .55;
  });
}

function schedule() {
  clearTimeout(timer);
  const active = visible && !document.hidden && !drag && !device.matches(':focus-visible') &&
    !preview.open && !updates.open;
  if (active && !reduce.matches) turn.play();
  else turn.pause();
  if (active) timer = setTimeout(() => show(current + 1, true), slideInterval);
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
    const duration = automatic ? 560 : 340;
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
  cancelAnimationFrame(frame);
  moved = false;
  drag = { id: event.pointerId, x: event.clientX, start: position, width: device.clientWidth };
  schedule();
  if (vinyl.contains(event.target)) {
    const bounds = vinyl.getBoundingClientRect();
    const cx = bounds.left + bounds.width / 2;
    const cy = bounds.top + bounds.height / 2;
    // Swiping across the spindle is a straight swipe, not half a revolution.
    const angle = e => {
      const x = e.clientX - cx;
      const y = e.clientY - cy;
      return Math.hypot(x, y) < bounds.width * .08 ? null : Math.atan2(y, x);
    };
    const last = angle(event);
    if (last !== null) drag.record = { angle, last, radians: 0, time: turn.currentTime };
  }
});
stage.addEventListener('pointermove', event => {
  if (event.pointerId !== drag?.id) return;
  let pages = (drag.x - event.clientX) / drag.width;
  const record = drag.record;
  if (record) {
    const angle = record.angle(event);
    // Unwrap the angle and ignore jumps across the spindle.
    if (angle !== null && record.last !== null) {
      const delta = angle - record.last;
      record.radians += Math.atan2(Math.sin(delta), Math.cos(delta));
    }
    record.last = angle;
    pages = record.radians * images.length / (2 * Math.PI);
  }
  if (!moved && Math.abs(pages) * drag.width < 7) return;
  if (!moved) {
    moved = true;
    stage.setPointerCapture(event.pointerId);
    stage.classList.add('dragging');
  }
  if (record) {
    const time = record.time + record.radians / (2 * Math.PI) * turnDuration;
    turn.currentTime = ((time % turnDuration) + turnDuration) % turnDuration;
    draw(drag.start + pages);
  } else {
    draw(drag.start + Math.max(-1, Math.min(1, pages)));
  }
});

function endDrag(event) {
  if (event.pointerId !== drag?.id) return;
  const distance = position - drag.start;
  const start = Math.round(drag.start);
  drag = null;
  stage.classList.remove('dragging');
  if (moved && event.type === 'pointerup' && Math.abs(distance) > .16) {
    show(start + (Math.round(distance) || Math.sign(distance)));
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
document.addEventListener('visibilitychange', schedule);
reduce.addEventListener('change', () => {
  if (reduce.matches) turn.currentTime = 0;
  show(current);
});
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
  function dismiss(event) {
    dialog.close();
    // A pointer dismissal can restore the keyboard focus ring after an arrow
    // key was used in the preview. Only keyboard dismissal should keep it.
    if (dialog === preview && event.detail) device.blur();
  }
  dialog.querySelector('.close').onclick = dismiss;
  dialog.addEventListener('click', event => {
    if (event.target !== dialog) return;
    const rect = dialog.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right ||
        event.clientY < rect.top || event.clientY > rect.bottom) dismiss(event);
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
