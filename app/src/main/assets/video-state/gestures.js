// YouTube watch pages only. Keep coordinates, media and UI in the content process.
// In particular, never seek the decoder or call Android on every touch sample.
(() => {
  const player = "#player-container-id, #player-control-overlay, ytm-player, .html5-video-player, " +
    ".player-controls-background, ytm-player-control-overlay-renderer, video.html5-main-video";
  const control = "button, a, input, textarea, select, [contenteditable], [role=slider], " +
    "[role=dialog], [role=menu], .ytp-progress-bar-container, .player-controls-progress-bar, " +
    "ytm-progress-bar, .ytp-chrome-controls, .ytp-ce-element, .ytp-ad-player-overlay";
  const watch = () => /^\/(watch|live)(\/|$)/.test(location.pathname);
  const clamp = (v, min, max) => Math.max(min, Math.min(v, max));
  const distance = (a, b) => Math.hypot(a.clientX - b.clientX, a.clientY - b.clientY);
  const root = () => document.documentElement;
  let active, mini, zoom, hint, pendingFrame, hold, suppressClick = false;

  function overlay(id) {
    const el = document.createElement("div");
    el.id = id;
    el.setAttribute("popover", "manual");
    root().append(el);
    el.showPopover();
    return el;
  }

  function position(el, x, y, scale = 1) {
    el.style.setProperty("--fs-x", x + "px");
    el.style.setProperty("--fs-y", y + "px");
    el.style.setProperty("--fs-scale", scale);
  }

  function size(el, width, height) {
    el.style.setProperty("--fs-width", width + "px");
    el.style.setProperty("--fs-height", height + "px");
  }

  function clearPosition(video) {
    for (const key of ["x", "y", "scale", "width", "height"]) {
      video.style.removeProperty("--fs-" + key);
    }
  }

  function label(g, text) {
    if (!hint) {
      hint = overlay("foxsway-hint");
      position(hint, g.box.left + g.box.width / 2, g.box.top + g.box.height * 0.36);
    }
    if (hint.textContent !== text) hint.textContent = text;
  }

  function clock(seconds) {
    const n = Math.floor(seconds);
    const pad = v => String(v).padStart(2, "0");
    return (n >= 3600 ? Math.floor(n / 3600) + ":" + pad(Math.floor(n / 60) % 60) :
      Math.floor(n / 60)) + ":" + pad(n % 60);
  }

  function resetZoom() {
    if (!zoom) return;
    zoom.video.removeAttribute("data-foxsway-zoom");
    clearPosition(zoom.video);
    zoom = null;
  }

  function restore() {
    if (!mini) return;
    const {video, grip, update} = mini;
    mini = null;
    root().removeAttribute("data-foxsway-mini");
    root().style.removeProperty("--fs-player-gap");
    grip.remove();
    video.removeEventListener("play", update);
    video.removeEventListener("pause", update);
    if (video.matches(":popover-open")) video.hidePopover();
    video.removeAttribute("popover");
    video.removeAttribute("data-foxsway-float");
    video.removeAttribute("data-foxsway-snap");
    clearPosition(video);
  }

  function float(g) {
    const {video, box} = g;
    if (video.hasAttribute("popover") || !video.isConnected) return false;
    video.setAttribute("popover", "manual");
    video.setAttribute("data-foxsway-float", "");
    size(video, box.width, box.height);
    position(video, box.x, box.y);
    try {
      video.showPopover();
    } catch {
      video.removeAttribute("popover");
      video.removeAttribute("data-foxsway-float");
      clearPosition(video);
      return false;
    }
    root().style.setProperty("--fs-player-gap", box.height + "px");
    root().setAttribute("data-foxsway-mini", "");
    const grip = overlay("foxsway-grip");
    const play = document.createElement("button");
    const close = document.createElement("button");
    close.textContent = "×";
    close.setAttribute("aria-label", "Close miniplayer");
    const update = () => {
      play.textContent = video.paused ? "▶" : "Ⅱ";
      play.setAttribute("aria-label", video.paused ? "Play" : "Pause");
    };
    play.addEventListener("click", () => {
      if (video.paused) video.play().catch(() => {});
      else video.pause();
    });
    close.addEventListener("click", () => { video.pause(); restore(); });
    grip.setAttribute("aria-label", "Expand video");
    grip.setAttribute("role", "group");
    grip.tabIndex = 0;
    grip.addEventListener("keydown", e => {
      if (e.target === grip && (e.key === "Enter" || e.key === " ")) restore();
    });
    grip.addEventListener("click", e => { if (e.target === grip) restore(); });
    grip.append(play, close);
    update();
    video.addEventListener("play", update);
    video.addEventListener("pause", update);
    mini = {video, grip, update, box, x: box.x, y: box.y, scale: 1};
    return true;
  }

  function moveMini(x, y, scale, snap = false) {
    const {video, grip, box} = mini;
    const width = box.width * scale, height = box.height * scale;
    mini.x = clamp(x, 0, innerWidth - width);
    mini.y = clamp(y, 0, innerHeight - height);
    const resized = mini.scale !== scale || !grip.style.getPropertyValue("--fs-width");
    mini.scale = scale;
    video.toggleAttribute("data-foxsway-snap", snap);
    grip.toggleAttribute("data-foxsway-snap", snap);
    position(video, mini.x, mini.y, scale);
    position(grip, mini.x, mini.y);
    if (resized) size(grip, width, height);
  }

  function dock(first) {
    const {box, scale, x, y} = mini;
    const s = first ? Math.min(1, innerWidth * 0.52 / box.width, innerHeight * 0.36 / box.height) : scale;
    const right = first || x + box.width * scale / 2 >= innerWidth / 2;
    const bottom = first || y + box.height * scale / 2 >= innerHeight / 2;
    moveMini(right ? innerWidth - box.width * s - 10 : 10,
      bottom ? innerHeight - box.height * s - 12 : 12, s, true);
  }

  function fullscreen(g) {
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
      return;
    }
    const container = g.video.closest("#player-container-id, ytm-player, #movie_player") || g.video;
    const button = container.querySelector(".ytp-fullscreen-button, button.fullscreen-icon, button[aria-label='Full screen']");
    if (button && button.getClientRects().length) button.click();
    else container.requestFullscreen().catch(() => {});
  }

  function paint() {
    pendingFrame = 0;
    const g = active;
    if (!g) return;
    const {box, dx, dy, video} = g;
    switch (g.mode) {
      case "seek":
        label(g, (g.fine ? "Fine seeking\n" : "") + clock(g.seek) + "  /  " + clock(g.duration));
        break;
      case "vertical":
        if (!g.full && dy > 0 && (mini || float(g))) {
          const s = 1 - 0.48 * clamp(dy / (innerHeight * 0.4), 0, 1);
          moveMini(box.x + dx + (1 - s) * (g.x - box.x), box.y + dy + (1 - s) * (g.y - box.y), s);
        } else if (mini) {
          restore();
        } else if (g.full ? dy > 0 : dy < 0) {
          label(g, g.full ? "Exit fullscreen" : "Fullscreen");
        }
        break;
      case "move":
        moveMini(g.left + dx, g.top + dy, mini.scale);
        break;
      case "resize": {
        const max = Math.min((innerWidth - 20) / box.width, (innerHeight - 24) / box.height);
        const s = clamp(g.ratio * g.scale, Math.min(max, 144 / box.width), max);
        moveMini(g.cx - box.width * s / 2, g.cy - box.height * s / 2, s);
        break;
      }
      case "zoom":
      case "pan": {
        const scale = clamp(g.scale * g.ratio, 1, 4);
        const w = box.width * (scale - 1) / 2, h = box.height * (scale - 1) / 2;
        const x = clamp(g.left + dx, -w, w), y = clamp(g.top + dy, -h, h);
        zoom = {video, box, x, y, scale};
        video.setAttribute("data-foxsway-zoom", "");
        position(video, x, y, scale);
        if (g.mode === "zoom") label(g, scale.toFixed(1) + "×");
        break;
      }
    }
  }

  function finish(commit) {
    clearTimeout(hold);
    const g = active;
    if (!g) return;
    const {video, mode, dy, box} = g;
    if (pendingFrame) {
      cancelAnimationFrame(pendingFrame);
      pendingFrame = 0;
      if (commit && mode !== "seek") paint();
    }
    active = null;
    window.removeEventListener("touchmove", move, true);
    hint?.remove();
    hint = null;
    if (!mode) return;
    suppressClick = true;
    if (mode === "hold" && video.playbackRate === 2) video.playbackRate = g.rate;
    if (mode === "seek" && commit && Number.isFinite(video.duration)) {
      video.currentTime = clamp(g.seek, 0, video.duration);
    }
    if (mode === "vertical") {
      const far = commit && Math.abs(dy) >= clamp(box.height * 0.22, 36, 84);
      if (mini) {
        if (far && dy > 0) dock(true);
        else restore();
      } else if (far && (g.full ? dy > 0 : dy < 0)) {
        fullscreen(g);
      }
    }
    if ((mode === "resize" || mode === "move") && mini) dock(false);
    if (zoom && zoom.scale <= 1.03) resetZoom();
  }

  function start(e) {
    const t = e.touches[0];
    if (e.touches.length > 1) {
      clearTimeout(hold);
      const g = active;
      if (!g || e.touches.length !== 2 || g.mode || !(g.full || g.floating)) {
        finish(false);
        return;
      }
      const b = e.touches[1];
      g.mode = g.floating ? "resize" : "zoom";
      g.span = Math.max(1, distance(t, b));
      g.x = (t.clientX + b.clientX) / 2;
      g.y = (t.clientY + b.clientY) / 2;
      return;
    }

    suppressClick = false;
    if (!watch() || !t || active || !e.target.closest || e.target.closest(control)) return;
    const floating = mini && e.target === mini.grip;
    if (mini && !floating) return;
    const surface = floating || e.target.closest(player);
    if (!surface) return;
    const video = floating ? mini.video : document.querySelector("video.html5-main-video") ||
      surface.querySelector("video");
    if (!video || !video.videoWidth || video.ended || video.closest(".ad-showing, .ad-interrupting")) return;
    if (zoom && zoom.video !== video) resetZoom();
    const state = floating ? mini : zoom;
    const box = state?.box || video.getBoundingClientRect();
    const x = t.clientX, y = t.clientY;
    if (!floating && (box.width < 150 || box.height < 90 || x < box.left || x > box.right ||
        y < box.top || y > box.bottom)) return;
    const full = !!document.fullscreenElement;
    const g = active = {
      video, box, x, y, full, floating, dx: 0, dy: 0, ratio: 1,
      left: state?.x || 0, top: state?.y || 0, scale: state?.scale || 1,
      duration: video.duration, seek: video.currentTime, previous: x
    };
    // The feed and Shorts never run JS on their stream of move events.
    window.addEventListener("touchmove", move, passive);
    g.canHold = !floating && !video.paused && !zoom && video.playbackRate < 2;
    if (g.canHold) {
      hold = setTimeout(() => {
        // Let the site's own hold gesture win whenever it is available.
        if (active !== g || g.mode || video.paused || video.playbackRate >= 2) return;
        g.mode = "hold";
        g.rate = video.playbackRate;
        video.playbackRate = 2;
        label(g, "2×  ▶▶");
      }, 550);
    }
  }

  function move(e) {
    const g = active;
    if (!g) return;
    const a = e.touches[0], b = e.touches[1];
    const x = b ? (a.clientX + b.clientX) / 2 : a.clientX;
    const y = b ? (a.clientY + b.clientY) / 2 : a.clientY;
    g.dx = x - g.x;
    g.dy = y - g.y;
    if (!g.mode) {
      if (Math.max(Math.abs(g.dx), Math.abs(g.dy)) < 10) return;
      clearTimeout(hold);
      if (g.floating) g.mode = "move";
      else if (zoom) g.mode = "pan";
      else if (Math.abs(g.dy) > Math.abs(g.dx)) g.mode = "vertical";
      else if (Number.isFinite(g.duration) && g.duration > 0) g.mode = "seek";
      else { finish(false); return; }
    }
    // YouTube also starts a long-press timer on touchstart. It needs the
    // matching motion and release to cancel that timer after a drag.
    if (g.mode === "hold") return;
    if (b) {
      g.ratio = distance(a, b) / g.span;
      g.cx = x;
      g.cy = y;
    } else if (g.mode === "seek") {
      // Lifting the finger up slows subsequent adjustments without a time jump.
      g.fine = g.dy < -Math.min(48, g.box.height * 0.2);
      const span = Math.min(180, g.duration);
      g.seek = clamp(g.seek + (x - g.previous) * span / g.box.width * (g.fine ? 0.15 : 1), 0, g.duration);
      g.previous = x;
    }
    if (!pendingFrame) pendingFrame = requestAnimationFrame(paint);
  }

  function cleanup() {
    finish(false);
    resetZoom();
    restore();
    suppressClick = false;
  }

  function sync() {
    if (!root()) return;
    root().toggleAttribute("data-foxsway-watch", watch());
    if (!watch() || (mini && !mini.video.isConnected)) cleanup();
  }

  const passive = {capture: true, passive: true};
  window.addEventListener("touchstart", start, passive);
  window.addEventListener("touchend", () => {
    if (active) finish(watch());
  }, passive);
  window.addEventListener("touchcancel", () => finish(false), passive);
  window.addEventListener("contextmenu", e => {
    // Gecko can request its menu before the site's own 2× timer fires.
    if (active?.canHold && (!active.mode || active.mode === "hold")) {
      e.stopPropagation();
      e.preventDefault();
    }
  }, true);
  window.addEventListener("click", e => {
    if (suppressClick && e.isTrusted && e.detail && (e.target.closest?.(player) || e.target === mini?.grip)) {
      suppressClick = false;
      e.preventDefault();
      e.stopPropagation();
    }
  }, true);
  for (const event of ["DOMContentLoaded", "pageshow", "yt-navigate-finish", "loadedmetadata", "playing"]) {
    window.addEventListener(event, sync, true);
  }
  for (const event of ["pagehide", "yt-navigate-start", "popstate", "fullscreenchange", "resize"]) {
    window.addEventListener(event, cleanup, true);
  }
  window.addEventListener("emptied", e => {
    if ([active?.video, mini?.video, zoom?.video].includes(e.target)) cleanup();
  }, true);
  document.addEventListener("visibilitychange", () => { if (document.hidden) cleanup(); });
  sync();
})();
