const $ = selector => document.querySelector(selector);
const gallery = $('.gallery');
const stage = $('.stage');
const phones = [...document.querySelectorAll('.phone')];
const images = phones.map(phone => phone.querySelector('img'));
const dots = [...document.querySelectorAll('.dots button')];
const preview = $('#preview');
const updates = $('#updates');
const reduce = matchMedia('(prefers-reduced-motion: reduce)');
const wrap = index => ((index % phones.length) + phones.length) % phones.length;

const msPerScreen = 6000;
let position = 0;
let target = 0;
let frame;
let lastFrame;
let snap;
let drag;
let playing = !reduce.matches;
let visible = true;

// Project the five upright screens around a tilted ellipse. Depth controls
// scale, occlusion and lighting. One unit of rotation advances one screen.
function draw() {
  phones.forEach((phone, index) => {
    const angle = (index - position) * 2 * Math.PI / phones.length;
    const side = Math.sin(angle);
    const depth = Math.cos(angle);
    const scale = 0.795 + depth * 0.205;
    const x = side * 94;
    const y = (depth - 1) * 19;
    phone.style.transform = 'translate(-50%, -50%) translate(' + x + '%, ' + y +
      '%) perspective(1200px) rotateZ(' + (side * 8) + 'deg) rotateY(' +
      (-29 * side) + 'deg) scale(' + scale + ')';
    phone.style.zIndex = Math.round(4 * (1 + depth));
    images[index].style.opacity = 1 - (1 - depth) * 0.22;
  });
}

function markCurrent(next) {
  target = next;
  const current = wrap(next);
  dots.forEach((dot, index) => dot.setAttribute('aria-current', String(index === current)));
  phones.forEach((phone, index) => {
    phone.tabIndex = index === current ? 0 : -1;
    phone.toggleAttribute('data-front', index === current);
  });
}

// One clock drives both the continuous orbit and the short glide after input.
// Clamp long frames so a stalled browser never jumps across several screens.
function tick(now) {
  const elapsed = Math.min(now - (lastFrame ?? now), 64);
  lastFrame = now;
  if (snap) {
    snap.elapsed += elapsed;
    const t = Math.min(1, snap.elapsed / 480);
    position = snap.from + (target - snap.from) * (1 - (1 - t) ** 3);
    if (t === 1) snap = null;
  } else {
    position += elapsed / msPerScreen;
    const next = Math.round(position);
    if (next !== target) markCurrent(next);
  }
  draw();
  if (playing || snap) frame = requestAnimationFrame(tick);
}

function schedule() {
  cancelAnimationFrame(frame);
  lastFrame = null;
  const visibleNow = visible && !drag && !document.hidden && !preview.open && !updates.open;
  gallery.classList.toggle('stopped', !visibleNow || !playing);
  if (visibleNow && (playing || snap)) frame = requestAnimationFrame(tick);
}

function play(on) {
  playing = on;
  if (on) snap = null;
  $('.motion').setAttribute('aria-label', on ? 'Pause rotation' : 'Start rotation');
  $('.motion use').setAttribute('href', on ? '#i-pause' : '#i-play');
  schedule();
}

function go(next) {
  markCurrent(next);
  const current = wrap(next);
  $('#announce').textContent = phones[current].dataset.name;
  if (preview.open) showScreen(current);
  if (reduce.matches || preview.open || position === next) {
    snap = null;
    position = next;
    draw();
  } else {
    snap = { from: position, elapsed: 0 };
  }
  play(false);
}

function nearest(index) {
  return index + Math.round((position - index) / phones.length) * phones.length;
}

function showScreen(index) {
  const image = images[index];
  $('#preview img').src = image.src;
  $('#preview img').alt = image.alt;
  $('#screen-title').textContent = phones[index].dataset.name;
}

function enlarge(index) {
  showScreen(index);
  preview.showModal();
  go(nearest(index));
}

dots.forEach((dot, index) => {
  dot.addEventListener('click', () => go(nearest(index)));
});
phones.forEach((phone, index) => {
  phone.addEventListener('click', event => {
    if (!event.detail || !moved) enlarge(index);
  });
});

for (const section of [gallery, preview]) {
  section.querySelector('.back').onclick = () => go(target - 1);
  section.querySelector('.forward').onclick = () => go(target + 1);
  section.addEventListener('keydown', event => {
    if (!['ArrowLeft', 'ArrowRight'].includes(event.key)) return;
    event.preventDefault();
    go(target + (event.key === 'ArrowRight' ? 1 : -1));
    if (phones.includes(event.target)) phones[wrap(target)].focus({ preventScroll: true });
  });
}
$('.motion').onclick = () => play(!playing);
gallery.addEventListener('focusin', event => {
  if (event.target !== $('.motion') && event.target.matches(':focus-visible')) play(false);
});

let moved = false;
stage.addEventListener('pointerdown', event => {
  if (event.button !== 0 || !event.isPrimary) return;
  moved = false;
  drag = { id: event.pointerId, x: event.clientX, start: position, step: stage.clientWidth * .33 };
  schedule();
});
stage.addEventListener('pointermove', event => {
  if (event.pointerId !== drag?.id) return;
  const delta = event.clientX - drag.x;
  if (!moved && Math.abs(delta) < 7) return;
  if (!moved) {
    moved = true;
    play(false);
    stage.setPointerCapture(event.pointerId);
    stage.classList.add('dragging');
    snap = null;
  }
  position = drag.start - delta / drag.step;
  draw();
});

function endDrag(event) {
  if (event.pointerId !== drag?.id) return;
  if (moved) {
    const distance = position - drag.start;
    const extra = Math.abs(distance) > .18 ? Math.sign(distance) * .3 : 0;
    go(Math.round(position + extra));
  }
  drag = null;
  stage.classList.remove('dragging');
  schedule();
}
window.addEventListener('pointerup', endDrag);
window.addEventListener('pointercancel', endDrag);
document.addEventListener('visibilitychange', schedule);
reduce.addEventListener('change', () => play(!reduce.matches));
new IntersectionObserver(([entry]) => {
  visible = entry.isIntersecting;
  schedule();
}).observe(gallery);
markCurrent(0);
draw();
play(playing);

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
$('.menu').onclick = () => menu(!$('#nav').classList.contains('open'));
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
