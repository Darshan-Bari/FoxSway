// Opt-in emulator test only. No blocking permission. Send categories, never URLs or headers.
const filter = { urls: browser.runtime.getManifest().permissions.filter(p => p.startsWith("https:")) };
const tabs = new Map();
function send(site, event, kind) {
    browser.runtime.sendNativeMessage("foxqa", { site, event, kind }).catch(() => {});
}
function observe(event, details) {
    const { hostname, pathname } = new URL(details.url);
    if (details.type === "main_frame" && event === "start" && hostname.endsWith(".youtube.com")) {
        tabs.set(details.tabId, hostname === "music.youtube.com" ? "music" : "video");
    }
    const site = tabs.get(details.tabId);
    if (!site) return;
    let kind;
    if (pathname === "/ads/banners/foxsway-probe.gif") kind = "fixture";
    else if (pathname === "/foxsway-probe.gif") kind = "control";
    else if (details.type === "main_frame") kind = "document";
    else if (/(^|\.)(doubleclick\.net|googlesyndication\.com|googleadservices\.com|googleads\.com)$/.test(hostname)) {
        kind = "adDomain";
    } else if (/^\/(pagead|api\/stats\/ads|ptracking|youtubei\/v1\/player\/ad_break)(\/|$)/.test(pathname)) {
        kind = pathname === "/ptracking" ? "tracking" : "adEndpoint";
    } else if (/^\/(youtubei\/v1\/log_event|api\/stats)\b/.test(pathname)) kind = "telemetry";
    else return;
    send(site, event, kind);
}
browser.webRequest.onBeforeRequest.addListener(d => observe("start", d), filter);
browser.webRequest.onHeadersReceived.addListener(d => observe("headers", d), filter);
browser.webRequest.onBeforeRedirect.addListener(d => {
    observe(/^(moz-extension|data):/.test(d.redirectUrl) ? "localRedirect" : "redirect", d);
}, filter);
browser.webRequest.onCompleted.addListener(d => observe("complete", d), filter);
browser.webRequest.onErrorOccurred.addListener(d => {
    const event = /^NS_[A-Z_]+$/.test(d.error) ? d.error : "error";
    observe(event, d);
}, filter);
browser.runtime.onMessage.addListener((message, sender) => {
    if (sender.id !== browser.runtime.id || !sender.tab) return;
    const site = tabs.get(sender.tab.id);
    if (site && ["ready", "sample", "visibleAd"].includes(message)) send(site, message, "page");
});
