const $ = selector => document.querySelector(selector);
const gallery = $('.gallery');
const stage = $('.stage');
const phones = [...stage.querySelectorAll('.phone')];
const images = phones.map(phone => phone.querySelector('img'));
const preview = $('#preview');
const updates = $('#updates');
const reduce = matchMedia('(prefers-reduced-motion: reduce)');
const slideInterval = 5000;
const circle = 2 * Math.PI;
const wrap = index => ((index % phones.length) + phones.length) % phones.length;

let position = 0;
let phase = 0;
let current;
let snap;
let drag;
let moved = false;
let visible = false;
let rotating = false;
let frame;
let lastFrame;
let timer;

function select(index) {
  current = index;
  const front = wrap(index);
  phones.forEach((phone, i) => {
    phone.tabIndex = i === front ? 0 : -1;
    phone.toggleAttribute('data-front', i === front);
  });
}

// Only the centers travel around the ellipse. Each screen faces the viewer.
function draw() {
  phones.forEach((phone, index) => {
    const angle = (index - position) * circle / phones.length;
    const depth = (1 + Math.cos(angle)) / 2;
    const x = 85 * Math.sin(angle);
    const y = -42 * (1 - depth);
    const scale = .52 + .48 * depth;
    phone.style.transform = 'translate(-50%, -50%) translate(' + x + '%, ' + y + '%) scale(' + scale + ')';
    phone.style.zIndex = Math.round(depth * 100);
    images[index].style.opacity = .56 + .44 * depth;
  });
}

function tick(now) {
  const elapsed = Math.min(now - (lastFrame ?? now), 64);
  lastFrame = now;
  if (snap) {
    snap.elapsed += elapsed;
    const progress = Math.min(1, snap.elapsed / 420);
    position = snap.from + (current - snap.from) * (1 - (1 - progress) ** 3);
    if (progress === 1) snap = null;
  } else {
    // Ease past each front position without stopping between screens.
    phase += elapsed / slideInterval;
    position = phase - .78 * Math.sin(phase * circle) / circle;
    const nearest = Math.round(position);
    if (nearest !== current) select(nearest);
  }
  draw();
  if (rotating || snap) frame = requestAnimationFrame(tick);
}

function schedule() {
  cancelAnimationFrame(frame);
  clearTimeout(timer);
  lastFrame = null;
  const ready = visible && !document.hidden && !drag && !preview.open && !updates.open;
  const automatic = ready && !gallery.querySelector(':focus-visible');
  rotating = automatic && !reduce.matches;
  if (rotating || (ready && snap)) frame = requestAnimationFrame(tick);
  if (automatic && reduce.matches) timer = setTimeout(() => show(current + 1, true), slideInterval);
}

function show(index, automatic = false) {
  select(index);
  phase = index;
  const image = images[wrap(index)];
  if (preview.open) {
    $('#preview img').src = image.src;
    $('#preview img').alt = image.alt;
    $('#screen-title').textContent = image.dataset.name;
  } else if (!automatic) {
    $('#announce').textContent = image.dataset.name;
  }
  if (reduce.matches || preview.open || position === index) {
    snap = null;
    position = index;
    draw();
  } else {
    snap = { from: position, elapsed: 0 };
  }
  schedule();
}

phones.forEach((phone, index) => {
  phone.addEventListener('click', event => {
    if (event.detail && moved) return;
    preview.showModal();
    show(index);
  });
});
preview.querySelector('.back').onclick = () => show(current - 1);
preview.querySelector('.forward').onclick = () => show(current + 1);
for (const section of [gallery, preview]) {
  section.addEventListener('keydown', event => {
    if (!['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    event.preventDefault();
    show(current + (event.key === 'ArrowRight' ? 1 : -1));
    if (section === gallery) phones[wrap(current)].focus({ preventScroll: true });
  });
}

stage.addEventListener('pointerdown', event => {
  if (event.button !== 0 || !event.isPrimary) return;
  moved = false;
  drag = { id: event.pointerId, x: event.clientX, start: position, width: phones[0].offsetWidth };
  schedule();
});
stage.addEventListener('pointermove', event => {
  if (event.pointerId !== drag?.id) return;
  const delta = drag.x - event.clientX;
  if (!moved && Math.abs(delta) < 7) return;
  if (!moved) {
    moved = true;
    stage.setPointerCapture(event.pointerId);
    stage.classList.add('dragging');
    snap = null;
  }
  position = drag.start + delta / drag.width;
  draw();
});

function endDrag(event) {
  if (event.pointerId !== drag?.id) return;
  const distance = position - drag.start;
  const start = Math.round(drag.start);
  drag = null;
  stage.classList.remove('dragging');
  if (!moved) {
    schedule();
    return;
  }
  const advance = event.type === 'pointerup' && Math.abs(distance) > .16;
  show(advance ? start + (Math.round(distance) || Math.sign(distance)) : start);
}
window.addEventListener('pointerup', endDrag);
window.addEventListener('pointercancel', endDrag);
gallery.addEventListener('focusin', schedule);
gallery.addEventListener('focusout', schedule);
document.addEventListener('visibilitychange', schedule);
reduce.addEventListener('change', () => show(current, true));
new IntersectionObserver(([entry]) => {
  visible = entry.isIntersecting;
  schedule();
}).observe(gallery);
select(0);
draw();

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
    if (dialog === preview && event.detail) gallery.querySelector(':focus')?.blur();
  }
  dialog.querySelector('.close').onclick = dismiss;
  dialog.addEventListener('click', event => {
    if (event.target !== dialog) return;
    const rect = dialog.getBoundingClientRect();
    if (event.clientX < rect.left || event.clientX > rect.right ||
        event.clientY < rect.top || event.clientY > rect.bottom) dismiss(event);
  });
  dialog.addEventListener('close', () => {
    if (dialog === preview && gallery.querySelector(':focus-visible')) {
      phones[wrap(current)].focus({ preventScroll: true });
    }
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
    if (!/^\d+$/.test(data?.message)) return;
    const total = Number(data.message);
    if (total < Number($('#downloads').textContent.replaceAll(',', ''))) return;
    document.querySelectorAll('[data-apk-downloads]').forEach(counter => {
      counter.textContent = total.toLocaleString('en-US');
    });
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
