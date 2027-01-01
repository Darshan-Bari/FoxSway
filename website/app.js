const $ = selector => document.querySelector(selector);
const gallery = $('.gallery');
const stage = $('.stage');
const phones = [...document.querySelectorAll('.phone')];
const dots = [...document.querySelectorAll('.dots button')];
const preview = $('#preview');
const updates = $('#updates');
const reduce = matchMedia('(prefers-reduced-motion: reduce)');
const wrap = index => ((index % phones.length) + phones.length) % phones.length;

let position = 0;
let target = 0;
let timer;
let frame;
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
    phone.style.zIndex = Math.round(100 * (1 + depth));
    phone.style.setProperty('--shade', (1 - depth) * 0.22);
    phone.toggleAttribute('data-front', depth > .83);
  });
}

function select(next, announce = true) {
  cancelAnimationFrame(frame);
  target = next;
  const current = wrap(target);
  dots.forEach((dot, index) => dot.setAttribute('aria-current', String(index === current)));
  phones.forEach((phone, index) => { phone.tabIndex = index === current ? 0 : -1; });
  if (announce) $('#announce').textContent = phones[current].dataset.name;
  if (preview.open) showScreen(current);
  const start = performance.now();
  const initial = position;
  function turn(now) {
    const t = reduce.matches || preview.open ? 1 : Math.min(1, (now - start) / 820);
    position = initial + (target - initial) * t * t * (3 - 2 * t);
    draw();
    if (t < 1) frame = requestAnimationFrame(turn);
  }
  if (initial === target || reduce.matches || preview.open) turn(start + 820);
  else frame = requestAnimationFrame(turn);
}

function schedule() {
  clearTimeout(timer);
  const active = playing && !drag && visible && !document.hidden && !preview.open && !updates.open;
  gallery.classList.toggle('stopped', !active);
  if (active) {
    timer = setTimeout(() => {
      select(target + 1, false);
      schedule();
    }, 6200);
  }
}

function play(on) {
  playing = on;
  $('.motion').setAttribute('aria-label', on ? 'Pause rotation' : 'Start rotation');
  $('.motion use').setAttribute('href', on ? '#i-pause' : '#i-play');
  schedule();
}

function go(to) {
  play(false);
  select(to);
}

function nearest(index) {
  return index + Math.round((position - index) / phones.length) * phones.length;
}

function showScreen(index) {
  const image = phones[index].querySelector('img');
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
    cancelAnimationFrame(frame);
  }
  position = drag.start - delta / drag.step;
  draw();
});

function endDrag(event) {
  if (event.pointerId !== drag?.id) return;
  if (moved) {
    const distance = position - drag.start;
    const extra = Math.abs(distance) > .18 ? Math.sign(distance) * .3 : 0;
    select(Math.round(position + extra));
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
select(0, false);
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
