// Gecko may omit the Android media session for silent videos. Report only
// whether a watch page has a playing video. Ignore muted previews in feeds.
(() => {
  let last = false;
  function update() {
    const active = /^\/(watch|shorts|live)(\/|$)/.test(location.pathname) &&
      Array.from(document.querySelectorAll("video")).some(video =>
        !video.paused && !video.ended && video.videoWidth > 0);
    if (last === active) return;
    last = active;
    browser.runtime.sendNativeMessage("foxswayVideo", {active}).catch(() => {});
  }

  for (const type of ["playing", "pause", "ended", "emptied", "yt-navigate-finish", "pageshow"]) {
    window.addEventListener(type, update, true);
  }
})();
