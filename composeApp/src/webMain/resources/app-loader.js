(function () {
    "use strict";

    var PRIMARY_SRC = "./arixumusicApp.js";
    var FALLBACK_SRC = "./js-fallback/arixumusicApp.js";
    var fallbackTriggered = false;

    function supportsWasmGCAndEH() {
        try {
            if (typeof WebAssembly !== "object" || typeof WebAssembly.validate !== "function") {
                return false;
            }
            // WasmGC struct type (requerido por Kotlin/Wasm)
            var gcModule = new Uint8Array([
                0x00, 0x61, 0x73, 0x6d, 0x01, 0x00, 0x00, 0x00,
                0x01, 0x05, 0x01, 0x5f, 0x01, 0x78, 0x00
            ]);
            if (!WebAssembly.validate(gcModule)) {
                return false;
            }
            // Wasm Exception Handling (propuesta legacy o estándar try_table)
            var legacyEh = new Uint8Array([
                0x00, 0x61, 0x73, 0x6d, 0x01, 0x00, 0x00, 0x00,
                0x01, 0x04, 0x01, 0x60, 0x00, 0x00,
                0x03, 0x02, 0x01, 0x00,
                0x0a, 0x08, 0x01, 0x06, 0x00, 0x06, 0x40, 0x19, 0x0b, 0x0b
            ]);
            var modernEh = new Uint8Array([
                0x00, 0x61, 0x73, 0x6d, 0x01, 0x00, 0x00, 0x00,
                0x01, 0x04, 0x01, 0x60, 0x00, 0x00,
                0x03, 0x02, 0x01, 0x00,
                0x0a, 0x08, 0x01, 0x06, 0x00, 0x1f, 0x40, 0x00, 0x0b, 0x0b
            ]);
            return WebAssembly.validate(legacyEh) || WebAssembly.validate(modernEh);
        } catch (_e) {
            return false;
        }
    }

    function loadScript(src, onError) {
        var script = document.createElement("script");
        script.type = "application/javascript";
        script.src = src;
        script.async = false;
        if (typeof onError === "function") {
            script.onerror = onError;
        }
        document.body.appendChild(script);
    }

    function triggerFallback() {
        if (fallbackTriggered || document.querySelector("canvas")) {
            return;
        }
        fallbackTriggered = true;
        loadScript(FALLBACK_SRC);
    }

    if (supportsWasmGCAndEH()) {
        // Si la instanciación Wasm falla en algún navegador antes de montar el canvas, cae al bundle JS
        window.addEventListener("unhandledrejection", function (event) {
            var reason = event && event.reason ? String(event.reason) : "";
            if (
                !document.querySelector("canvas") &&
                /wasm|WebAssembly|compile|instantiate|LinkError|CompileError/i.test(reason)
            ) {
                triggerFallback();
            }
        });
        loadScript(PRIMARY_SRC, triggerFallback);
    } else {
        // Navegadores sin WasmGC (p. ej. Safari antiguo): carga el bundle JS; en dev local cae al primario
        loadScript(FALLBACK_SRC, function () {
            loadScript(PRIMARY_SRC);
        });
    }
})();
