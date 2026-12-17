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
            }, 260);
        }
    }

    function hideAfterFirstPaint() {
        if (typeof window.requestAnimationFrame === "function") {
            window.requestAnimationFrame(function () {
                window.requestAnimationFrame(hideSplash);
            });
        } else {
            setTimeout(hideSplash, 40);
        }
    }

    // Oculta el splash tras el primer frame pintado en el canvas de Compose
    if (document.querySelector("canvas")) {
        hideAfterFirstPaint();
    } else {
        observer = new MutationObserver(function () {
            if (document.querySelector("canvas")) {
                hideAfterFirstPaint();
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
