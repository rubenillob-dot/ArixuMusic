(function () {
    "use strict";

    function hideSplash() {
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

    // Oculta el splash en cuanto Compose monta su canvas
    var observer = new MutationObserver(function () {
        if (document.querySelector("canvas")) {
            observer.disconnect();
            setTimeout(hideSplash, 120);
        }
    });
    observer.observe(document.body, { childList: true, subtree: true });
    setTimeout(hideSplash, 8000);

    if ("serviceWorker" in navigator) {
        window.addEventListener("load", function () {
            navigator.serviceWorker.register("./sw.js").catch(function () {});
        });
    }
})();
