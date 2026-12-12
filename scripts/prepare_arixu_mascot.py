#!/usr/bin/env python3
"""
Procesa de forma no destructiva la imagen original del personaje Arixu
para generar un único recurso multiplataforma limpio con fondo transparente en:
  composeApp/src/commonMain/composeResources/drawable/arixu_mascot.png
"""

from __future__ import annotations

import os
import platform
import sys
from collections import deque
from pathlib import Path
from PIL import Image

PROJECT_ROOT = Path(__file__).resolve().parent.parent
OUTPUT_DRAWABLE = (
    PROJECT_ROOT
    / "composeApp"
    / "src"
    / "commonMain"
    / "composeResources"
    / "drawable"
    / "arixu_mascot.png"
)
BRANDING_COPY = PROJECT_ROOT / "assets" / "branding" / "arixu-mascot-cutout.png"


def find_source_image() -> Path:
    home = Path.home()
    candidates_dirs: list[Path] = [
        home / "Pictures",
        home / "Imágenes",
        home / "Music",
        home / "Música",
    ]
    if platform.system().lower() == "windows":
        try:
            import winreg  # type: ignore

            with winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Explorer\User Shell Folders",
            ) as key:
                for val_name in ("My Pictures", "My Music"):
                    try:
                        raw, _ = winreg.QueryValueEx(key, val_name)
                        candidates_dirs.insert(0, Path(os.path.expandvars(str(raw))))
                    except OSError:
                        pass
        except Exception:
            pass

    names = ("Arixu.png", "arixu.png", "Arixu.webp", "arixu.webp", "Arixu.jpg", "arixu.jpg")
    seen: set[Path] = set()
    for directory in candidates_dirs:
        if directory in seen or not directory.is_dir():
            continue
        seen.add(directory)
        for name in names:
            candidate = directory / name
            if candidate.is_file():
                return candidate

    raise FileNotFoundError(
        "No se encontró Arixu.png/.webp/.jpg en las carpetas estándar de Imágenes o Música."
    )


def remove_outer_black_background(img: Image.Image, threshold: int = 24) -> Image.Image:
    """
    Si existiera fondo negro opaco conectado a los bordes exteriores, lo elimina mediante
    flood-fill sin tocar las líneas negras internas del dibujo (pelo, ojos, contornos).
    """
    rgba = img.convert("RGBA")
    w, h = rgba.size
    px = rgba.load()

    visited = [[False] * w for _ in range(h)]
    queue: deque[tuple[int, int]] = deque()

    def is_bg_pixel(r: int, g: int, b: int, a: int) -> bool:
        return a <= 12 or (max(r, g, b) <= threshold and a > 12)

    for x in range(w):
        for y in (0, h - 1):
            r, g, b, a = px[x, y]
            if is_bg_pixel(r, g, b, a) and not visited[y][x]:
                visited[y][x] = True
                queue.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            r, g, b, a = px[x, y]
            if is_bg_pixel(r, g, b, a) and not visited[y][x]:
                visited[y][x] = True
                queue.append((x, y))

    # Solo eliminamos píxeles oscuros opacos si realmente hay fondo negro pegado a los bordes
    opaque_black_border = sum(
        1 for (x, y) in queue if px[x, y][3] > 12 and max(px[x, y][:3]) <= threshold
    )

    if opaque_black_border > 0:
        while queue:
            cx, cy = queue.popleft()
            px[cx, cy] = (0, 0, 0, 0)
            for nx, ny in ((cx - 1, cy), (cx + 1, cy), (cx, cy - 1), (cx, cy + 1)):
                if 0 <= nx < w and 0 <= ny < h and not visited[ny][nx]:
                    r, g, b, a = px[nx, ny]
                    if is_bg_pixel(r, g, b, a):
                        visited[ny][nx] = True
                        queue.append((nx, ny))
    else:
        # Ya tiene canal alfa transparente: limpia únicamente polvo residual alfa <= 10
        for y in range(h):
            for x in range(w):
                r, g, b, a = px[x, y]
                if a <= 10:
                    px[x, y] = (0, 0, 0, 0)

    return rgba


def crop_and_center_square(img: Image.Image, target_size: int = 256, pad_ratio: float = 0.05) -> Image.Image:
    bbox = img.getbbox()
    cropped = img.crop(bbox) if bbox else img
    cw, ch = cropped.size
    inner_max = round(target_size * (1.0 - pad_ratio * 2.0))
    scale = min(inner_max / cw, inner_max / ch)
    nw = max(1, round(cw * scale))
    nh = max(1, round(ch * scale))
    resized = cropped.resize((nw, nh), Image.Resampling.LANCZOS)

    canvas = Image.new("RGBA", (target_size, target_size), (0, 0, 0, 0))
    ox = (target_size - nw) // 2
    oy = (target_size - nh) // 2
    canvas.paste(resized, (ox, oy), resized)
    return canvas


def main() -> int:
    source = find_source_image()
    print(f"Origen detectado (solo lectura): {source}")

    with Image.open(source) as raw:
        cleaned = remove_outer_black_background(raw)
        final_img = crop_and_center_square(cleaned, target_size=256, pad_ratio=0.04)

    OUTPUT_DRAWABLE.parent.mkdir(parents=True, exist_ok=True)
    BRANDING_COPY.parent.mkdir(parents=True, exist_ok=True)

    final_img.save(OUTPUT_DRAWABLE, "PNG", optimize=True)
    final_img.save(BRANDING_COPY, "PNG", optimize=True)

    print(
        f"Recurso generado: {OUTPUT_DRAWABLE} "
        f"({final_img.size[0]}x{final_img.size[1]} RGBA, {OUTPUT_DRAWABLE.stat().st_size} B)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
