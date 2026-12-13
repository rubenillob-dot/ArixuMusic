(function () {
    "use strict";

    var observer = null;
    var hidden = false;

    function hideSplash() {
        if (hidden) return;
        hidden = true;
        if (observer) {
            observer.disconnect();
            observer = null;
        }
        var splash = document.getElementById("arixu-splash");
        if (splash) {
            splash.classList.add("hidden");
            setTimeout(function () {
                if (splash.parentNode) {
                    splash.parentNode.removeChild(splash);
                }
            }, 400);
        }
    }

    // Oculta el splash inmediatamente si Compose ya montó el canvas o en cuanto aparezca
    if (document.querySelector("canvas")) {
        setTimeout(hideSplash, 80);
    } else {
        observer = new MutationObserver(function () {
            if (document.querySelector("canvas")) {
                setTimeout(hideSplash, 120);
            }
        });
        observer.observe(document.body, { childList: true, subtree: true });
        setTimeout(hideSplash, 8000);
    }

    if ("serviceWorker" in navigator) {
        window.addEventListener("load", function () {
            navigator.serviceWorker
                .register("./sw.js", { scope: "./", updateViaCache: "none" })
                .catch(function () {});
        });
    }
})();
