#!/usr/bin/env python3
"""
Genera todos los iconos y recursos de branding de ArixuMusic para Android y Web/PWA
a partir del logo principal claro (`assets/branding/arixumusic-logo-claro.webp`).
"""

from __future__ import annotations

import shutil
import sys
from pathlib import Path
from PIL import Image, ImageDraw

PROJECT_ROOT = Path(__file__).resolve().parent.parent
BRANDING_DIR = PROJECT_ROOT / "assets" / "branding"
ANDROID_RES = PROJECT_ROOT / "composeApp" / "src" / "androidMain" / "res"
WEB_RES = PROJECT_ROOT / "composeApp" / "src" / "webMain" / "resources"

MIPMAP_SIZES: dict[str, int] = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def sample_corner_color(img: Image.Image) -> tuple[int, int, int]:
    rgb = img.convert("RGB")
    w, h = rgb.size
    points = [
        (4, 4),
        (w - 5, 4),
        (4, h - 5),
        (w - 5, h - 5),
        (w // 2, 4),
        (w // 2, h - 5),
    ]
    samples = [rgb.getpixel(p) for p in points]
    r = round(sum(c[0] for c in samples) / len(samples))
    g = round(sum(c[1] for c in samples) / len(samples))
    b = round(sum(c[2] for c in samples) / len(samples))
    return (r, g, b)


def make_square_resized(src: Image.Image, size: int) -> Image.Image:
    return src.convert("RGBA").resize((size, size), Image.Resampling.LANCZOS)


def make_round_icon(src: Image.Image, size: int) -> Image.Image:
    # Supersampling 4x para bordes circulares totalmente suaves
    hi = size * 4
    img = src.convert("RGBA").resize((hi, hi), Image.Resampling.LANCZOS)
    mask = Image.new("L", (hi, hi), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse((0, 0, hi - 1, hi - 1), fill=255)
    out = Image.new("RGBA", (hi, hi), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out.resize((size, size), Image.Resampling.LANCZOS)


def make_padded_icon(
    src: Image.Image,
    canvas_size: int,
    content_scale: float,
    bg_rgb: tuple[int, int, int],
) -> Image.Image:
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (*bg_rgb, 255))
    inner_size = round(canvas_size * content_scale)
    resized = src.convert("RGBA").resize((inner_size, inner_size), Image.Resampling.LANCZOS)
    offset = (canvas_size - inner_size) // 2
    canvas.paste(resized, (offset, offset), resized)
    return canvas


def main() -> int:
    # Si existen los originales en Imágenes\Logo, los sincroniza primero a assets/branding/
    pictures_logo = Path.home() / "Pictures" / "Logo"
    claro_src = pictures_logo / "ArixuMusic Claro.webp"
    oscuro_src = pictures_logo / "ArixuMusic Oscuro.webp"

    BRANDING_DIR.mkdir(parents=True, exist_ok=True)
    claro_dest = BRANDING_DIR / "arixumusic-logo-claro.webp"
    oscuro_dest = BRANDING_DIR / "arixumusic-logo-oscuro.webp"

    if claro_src.is_file():
        shutil.copy2(claro_src, claro_dest)
    if oscuro_src.is_file():
        shutil.copy2(oscuro_src, oscuro_dest)

    if not claro_dest.is_file():
        print(f"Error: no se encontró el logo principal en {claro_dest}", file=sys.stderr)
        return 1

    base_img = Image.open(claro_dest).convert("RGBA")
    bg_rgb = sample_corner_color(base_img)
    bg_hex = f"#{bg_rgb[0]:02X}{bg_rgb[1]:02X}{bg_rgb[2]:02X}"
    print(f"Logo principal: {claro_dest} ({base_img.size[0]}x{base_img.size[1]}), fondo muestreado: {bg_hex}")

    # 1. Android legacy mipmaps (square + round)
    for folder, size in MIPMAP_SIZES.items():
        out_dir = ANDROID_RES / folder
        out_dir.mkdir(parents=True, exist_ok=True)
        make_square_resized(base_img, size).save(out_dir / "ic_launcher.png", "PNG", optimize=True)
        make_round_icon(base_img, size).save(out_dir / "ic_launcher_round.png", "PNG", optimize=True)

    # 2. Android adaptive icon (API 26+)
    # Escala 0.78 sobre el canvas 432x432 para que la A + auriculares entren cómodos en la safe zone (66%)
    # aprovechando que el logo original ya trae margen interno limpio.
    drawable_nodpi = ANDROID_RES / "drawable-nodpi"
    drawable_nodpi.mkdir(parents=True, exist_ok=True)
    make_padded_icon(base_img, canvas_size=432, content_scale=0.78, bg_rgb=bg_rgb).save(
        drawable_nodpi / "ic_launcher_foreground.png",
        "PNG",
        optimize=True,
    )

    values_dir = ANDROID_RES / "values"
    values_dir.mkdir(parents=True, exist_ok=True)
    (values_dir / "ic_launcher_background.xml").write_text(
        f'<?xml version="1.0" encoding="utf-8"?>\n'
        f"<resources>\n"
        f'    <color name="ic_launcher_background">{bg_hex}</color>\n'
        f"</resources>\n",
        encoding="utf-8",
    )

    anydpi_dir = ANDROID_RES / "mipmap-anydpi-v26"
    anydpi_dir.mkdir(parents=True, exist_ok=True)
    adaptive_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        "</adaptive-icon>\n"
    )
    (anydpi_dir / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (anydpi_dir / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

    # 3. Web / PWA icons
    web_icons = WEB_RES / "icons"
    web_icons.mkdir(parents=True, exist_ok=True)

    make_square_resized(base_img, 16).save(web_icons / "favicon-16.png", "PNG", optimize=True)
    make_square_resized(base_img, 32).save(web_icons / "favicon-32.png", "PNG", optimize=True)
    make_square_resized(base_img, 180).save(web_icons / "apple-touch-icon.png", "PNG", optimize=True)
    make_square_resized(base_img, 192).save(web_icons / "icon-192.png", "PNG", optimize=True)
    make_square_resized(base_img, 512).save(web_icons / "icon-512.png", "PNG", optimize=True)

    # Maskable icon (safe zone 80% -> logo escalado 0.86 aprovecha el margen nativo)
    make_padded_icon(base_img, canvas_size=512, content_scale=0.86, bg_rgb=bg_rgb).save(
        web_icons / "icon-maskable-512.png",
        "PNG",
        optimize=True,
    )

    # WebP ligero para el loader/splash de index.html
    make_square_resized(base_img, 256).save(
        web_icons / "logo-claro.webp",
        "WEBP",
        quality=88,
        method=6,
    )

    # Multi-resolution favicon.ico y .ico de escritorio (hasta 256x256)
    base_img.convert("RGBA").save(
        WEB_RES / "favicon.ico",
        format="ICO",
        sizes=[(16, 16), (32, 32), (48, 48)],
    )
    base_img.convert("RGBA").save(
        BRANDING_DIR / "arixumusic-claro.ico",
        format="ICO",
        sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
    )

    print("Iconos Android y Web/PWA generados correctamente.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
