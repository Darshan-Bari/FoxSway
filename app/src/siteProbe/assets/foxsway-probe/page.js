// Two deliberately nonexistent image paths. Only the first matches EasyList's
// /ads/banners/*$image rule. Neither request goes to a real ad network.
browser.runtime.sendMessage("ready");
for (const path of ["/ads/banners/foxsway-probe.gif", "/foxsway-probe.gif"]) {
    const test = document.createElement("img");
    test.hidden = true;
    test.referrerPolicy = "no-referrer";
    test.src = path + "?qa=" + Date.now();
    test.onload = test.onerror = () => test.remove();
    document.documentElement.append(test);
}
// Count one observation per document. An empty sample cannot prove that ads were removed.
setTimeout(() => {
    const selectors = [
        "ytm-promoted-sparkles-web-renderer", "ytm-ad-slot-renderer",
        "ytd-ad-slot-renderer", "ytd-promoted-sparkles-web-renderer",
        ".html5-video-player.ad-showing"
    ];
    const visible = Array.from(document.querySelectorAll(selectors.join(","))).some(node =>
        node.getClientRects().length && getComputedStyle(node).visibility === "visible"
    );
    browser.runtime.sendMessage(visible ? "visibleAd" : "sample");
}, 8000);
