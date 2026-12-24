#!/usr/bin/env python3
"""
Sincronizador de recursos locales reales de `Musica Arixu` para ArixuMusic (KMP).

Características principales:
- Detecta automáticamente `Musica Arixu` dentro de la carpeta estándar de Música del SO
  (Windows, macOS o Linux) o acepta `--source <ruta>`.
- NUNCA modifica ni elimina los archivos originales dentro de `Musica Arixu`.
- Empareja automáticamente audio (`.mp3`, `.m4a`, `.ogg`, `.wav`, `.flac`, `.aac`, `.opus`),
  portadas (`.webp`, `.jpg`, `.jpeg`, `.png`) y letras (`.txt`, `.lrc`, `.md`), tanto en
  estructura de subcarpeta por canción como en archivos sueltos por nombre.
- Calcula la duración real (`durationSec`) de `.mp3`, `.m4a` y `.wav` en Python puro.
- Optimiza copias de portadas a WebP 512x512 si Pillow está disponible (fallback: copia directa).
- Preserva metadatos comunitarios personalizados en `catalog-template/metadata-overrides.json`.
- Genera:
  1. `local-media/` (copia limpia de audios, portadas, `catalogo.json` y `sync-report.json`
     lista para pruebas locales y futura subida a Cloudflare R2 / GitHub Pages).
  2. `catalog-template/catalogo.json`, `catalog-template/covers/` y `catalog-template/sync-report.json`.
  3. `composeApp/src/commonMain/kotlin/com/imarixu/arixumusic/data/repository/GeneratedCommunityCatalog.kt`
     para que la app cargue directamente el catálogo real desde `commonMain`.
- Incluye servidor HTTP local con CORS + Range (`--serve`) para probar audios reales en Web/Android.
"""

from __future__ import annotations

import argparse
import datetime as dt
import functools
import http.server
import json
import mimetypes
import os
import platform
import re
import shutil
import socketserver
import struct
import sys
import unicodedata
import urllib.parse
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

try:
    from PIL import Image, ImageOps  # type: ignore

    HAS_PILLOW = True
except ImportError:
    HAS_PILLOW = False


AUDIO_EXTENSIONS = {".mp3", ".m4a", ".ogg", ".wav", ".flac", ".aac", ".opus"}
COVER_EXTENSIONS = {".webp", ".jpg", ".jpeg", ".png"}
LYRICS_EXTENSIONS = {".txt", ".lrc", ".md"}
IGNORED_FILES = {".ds_store", "thumbs.db", "desktop.ini"}

# Pistas retiradas permanentemente del catálogo (no se volverán a importar al resincronizar)
EXCLUDED_TRACK_IDS = {
    "trk-ot-el-brillo-de-la-calle",
}

DEFAULT_STORAGE_BASE_URL = (
    "https://xhlnplcdobwaqtfzcvxw.supabase.co/storage/v1/object/public/arixumusic-media"
)
DEFAULT_COVERS_BASE_URL = f"{DEFAULT_STORAGE_BASE_URL}/covers"
DEFAULT_AUDIO_BASE_URL = f"{DEFAULT_STORAGE_BASE_URL}/audio"
DEFAULT_COVER_MAX_SIZE = 512
DEFAULT_WEBP_QUALITY = 82

FALLBACK_ACCENT_PALETTE = [
    "#FF4D8D",
    "#7C4DFF",
    "#00E5FF",
    "#FF9100",
    "#00E676",
    "#FFEA00",
]

# Presets para las colecciones/eras conocidas de Musica Arixu
ERA_PRESETS: dict[str, dict[str, Any]] = {
    "canciones-operacion-temazo": {
        "order": 1,
        "id": "era-operacion-temazo",
        "short_code": "ot",
        "name": "Operación Temazo",
        "description": "Temazos originales creados por la comunidad de ImArixu para Operación Temazo.",
        "accent_hex": "#FF4D8D",
        "playlist_id": "pl-operacion-temazo",
        "playlist_title": "Operación Temazo",
        "playlist_subtitle": "Todos los temazos presentados por la comunidad de ImArixu",
        "default_style": "Operación Temazo",
        "featured_in": "Operación Temazo",
        "featured_count": 3,
    },
    "canciones-batalla-arixulitos": {
        "order": 2,
        "id": "era-batalla-arixulitos",
        "short_code": "ba",
        "name": "Batalla de Arixulitos",
        "description": "Tiraderas, barras y duelos musicales entre los arixulitos del canal.",
        "accent_hex": "#7C4DFF",
        "playlist_id": "pl-batalla-arixulitos",
        "playlist_title": "Batalla de Arixulitos",
        "playlist_subtitle": "Los enfrentamientos y tiraderas más míticos del chat",
        "default_style": "Batalla / Rap",
        "featured_in": "Batalla de Arixulitos",
        "featured_count": 2,
    },
    "canciones-cumpleanos": {
        "order": 3,
        "id": "era-cumpleanos-arixu",
        "short_code": "ca",
        "name": "Cumpleaños de Arixu",
        "description": "Canciones homenaje dedicadas a Ariadna (ImArixu) por su cumpleaños.",
        "accent_hex": "#00E5FF",
        "playlist_id": "pl-cumpleanos-arixu",
        "playlist_title": "Cumpleaños de Arixu",
        "playlist_subtitle": "Dedicatorias y regalos musicales de la comunidad para Ari",
        "default_style": "Homenaje / Cumpleaños",
        "featured_in": "Especial Cumpleaños de ImArixu",
        "featured_count": 2,
    },
    "canciones-operacion-temazo-navideno": {
        "order": 4,
        "id": "era-operacion-temazo-navideno",
        "short_code": "otn",
        "name": "Operación Temazo Navideño",
        "description": "Edición Navidad de Operación Temazo: villancicos y temazos festivos creados por la comunidad de ImArixu.",
        "accent_hex": "#00E676",
        "playlist_id": "pl-operacion-temazo-navideno",
        "playlist_title": "Operación Temazo Navideño",
        "playlist_subtitle": "Los 13 temazos de la gala navideña de la comunidad de ImArixu",
        "default_style": "Temazo Navideño",
        "featured_in": "Operación Temazo: Edición Navidad",
        "featured_count": 3,
    },
}


@dataclass
class EraSpec:
    id: str
    short_code: str
    name: str
    description: str
    accent_hex: str
    playlist_id: str
    playlist_title: str
    playlist_subtitle: str
    default_style: str
    featured_in: str
    order: int
    featured_count: int = 2
    source_folder_name: str = ""


@dataclass
class DiscoveredTrack:
    track_id: str
    slug: str
    era: EraSpec
    title: str
    lyricists: list[str]
    producers_or_tools: list[str]
    featured_in: str | None
    style: str
    duration_sec: int
    audio_source: Path
    audio_rel_path: str
    cover_source: Path | None
    cover_rel_path: str | None
    lyrics_source: Path | None
    lyrics: str | None
    lore_note: str | None
    release_date: str
    is_featured: bool
    warnings: list[str] = field(default_factory=list)


@dataclass
class UnmatchedItem:
    relative_path: str
    reason: str
    details: str
    files: list[str] = field(default_factory=list)


# ---------------------------------------------------------------------------
# Utilidades de texto, normalización y detección del directorio de Música
# ---------------------------------------------------------------------------


def strip_accents(value: str) -> str:
    decomposed = unicodedata.normalize("NFKD", value)
    return "".join(ch for ch in decomposed if not unicodedata.combining(ch))


def slugify(value: str) -> str:
    ascii_text = strip_accents(value).lower()
    # Quita prefijos numéricos de orden tipo "01 - "
    ascii_text = re.sub(r"^\s*\d+\s*[-._)]\s*", "", ascii_text)
    ascii_text = re.sub(r"[^a-z0-9]+", "-", ascii_text)
    ascii_text = re.sub(r"-{2,}", "-", ascii_text).strip("-")
    return ascii_text or "track"


def normalize_match_key(value: str) -> str:
    return slugify(value)


def _title_case_segment(segment: str) -> str:
    letters = [c for c in segment if c.isalpha()]
    if not letters:
        return segment
    upper_ratio = sum(1 for c in letters if c.isupper()) / len(letters)
    if upper_ratio < 0.85:
        return segment

    lower_words = {"de", "del", "la", "las", "el", "los", "y", "e", "o", "u", "en", "a", "al", "por", "para", "con"}
    tokens = segment.split(" ")
    result: list[str] = []
    for idx, token in enumerate(tokens):
        match = re.match(r"^([¡¿(\"'«]*)(.*?)([!?.,:;)\"'»]*)$", token)
        if not match:
            result.append(token.capitalize())
            continue
        prefix, core, suffix = match.groups()
        core_lower = core.lower()
        if idx > 0 and core_lower in lower_words and not prefix:
            formatted = core_lower
        elif core_lower:
            formatted = core_lower[0].upper() + core_lower[1:]
        else:
            formatted = core_lower
        result.append(f"{prefix}{formatted}{suffix}")
    return " ".join(result)


def smart_spanish_title(raw: str) -> str:
    """Convierte títulos escritos en MAYÚSCULAS a un formato legible en español."""
    cleaned = re.sub(r"\s+", " ", raw).strip()
    if not cleaned:
        return cleaned
    # Evalúa por separado el texto principal y las secciones entre paréntesis
    parts = re.split(r"(\([^)]*\))", cleaned)
    return "".join(
        part if part.startswith("(") else _title_case_segment(part)
        for part in parts
    )


def detect_music_directories() -> list[Path]:
    """Detecta las rutas estándar de Música en Windows, macOS y Linux."""
    candidates: list[Path] = []
    home = Path.home()
    system = platform.system().lower()

    if system == "windows":
        try:
            import winreg  # type: ignore

            with winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Explorer\User Shell Folders",
            ) as key:
                raw_path, _ = winreg.QueryValueEx(key, "My Music")
                expanded = os.path.expandvars(str(raw_path))
                candidates.append(Path(expanded))
        except Exception:
            pass
        candidates.extend([home / "Music", home / "Música"])
    elif system == "darwin":
        candidates.extend([home / "Music", home / "Música"])
    else:
        xdg_file = home / ".config" / "user-dirs.dirs"
        if xdg_file.is_file():
            try:
                content = xdg_file.read_text(encoding="utf-8", errors="replace")
                match = re.search(r'^XDG_MUSIC_DIR="?([^"\n]+)"?', content, re.MULTILINE)
                if match:
                    raw = match.group(1).replace("$HOME", str(home))
                    candidates.append(Path(os.path.expandvars(raw)))
            except Exception:
                pass
        candidates.extend([home / "Música", home / "Music"])

    unique: list[Path] = []
    seen: set[str] = set()
    for path in candidates:
        resolved = str(path.expanduser())
        if resolved.lower() not in seen:
            seen.add(resolved.lower())
            unique.append(path.expanduser())
    return unique


def resolve_musica_arixu_dir(explicit_source: str | None = None) -> Path:
    """Localiza `Musica Arixu` dentro de la carpeta estándar de Música del usuario."""
    if explicit_source:
        src = Path(explicit_source).expanduser().resolve()
        if not src.is_dir():
            raise FileNotFoundError(f"La carpeta indicada en --source no existe: {src}")
        return src

    env_source = os.environ.get("ARIXUMUSIC_SOURCE_DIR")
    if env_source:
        src = Path(env_source).expanduser().resolve()
        if src.is_dir():
            return src

    target_norm = normalize_match_key("Musica Arixu")
    searched: list[str] = []
    for music_dir in detect_music_directories():
        searched.append(str(music_dir))
        direct = music_dir / "Musica Arixu"
        if direct.is_dir():
            return direct.resolve()
        if music_dir.is_dir():
            for child in music_dir.iterdir():
                if child.is_dir() and normalize_match_key(child.name) == target_norm:
                    return child.resolve()

    raise FileNotFoundError(
        "No se encontró la carpeta 'Musica Arixu' en los directorios estándar de Música: "
        + ", ".join(searched)
        + ". Puedes especificarla manualmente con --source <ruta>."
    )


# ---------------------------------------------------------------------------
# Lectura pura de duración real de audio (MP3, M4A/MP4 y WAV) sin dependencias
# ---------------------------------------------------------------------------

MP3_BITRATES = {
    # (version_key, layer): [bitrate kbps por índice 0..15]
    ("v1", 3): [0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0],
    ("v2", 3): [0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0],
    ("v1", 2): [0, 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384, 0],
    ("v2", 2): [0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0],
    ("v1", 1): [0, 32, 64, 96, 128, 160, 192, 224, 256, 288, 320, 352, 384, 416, 448, 0],
    ("v2", 1): [0, 32, 48, 56, 64, 80, 96, 112, 128, 144, 160, 176, 192, 224, 256, 0],
}

MP3_SAMPLE_RATES = {
    3: [44100, 48000, 32000],  # MPEG 1
    2: [22050, 24000, 16000],  # MPEG 2
    0: [11025, 12000, 8000],   # MPEG 2.5
}


def _mp3_duration_seconds(path: Path) -> int | None:
    data = path.read_bytes()
    length = len(data)
    offset = 0

    # Saltar cabecera ID3v2 si existe
    if length >= 10 and data[:3] == b"ID3":
        tag_size = (
            ((data[6] & 0x7F) << 21)
            | ((data[7] & 0x7F) << 14)
            | ((data[8] & 0x7F) << 7)
            | (data[9] & 0x7F)
        )
        has_footer = bool(data[5] & 0x10)
        offset = 10 + tag_size + (10 if has_footer else 0)

    total_seconds = 0.0
    frames = 0
    while offset + 4 <= length:
        if data[offset] != 0xFF or (data[offset + 1] & 0xE0) != 0xE0:
            offset += 1
            continue

        b1 = data[offset + 1]
        b2 = data[offset + 2]
        version_bits = (b1 >> 3) & 0x03
        layer_bits = (b1 >> 1) & 0x03
        bitrate_idx = (b2 >> 4) & 0x0F
        sample_idx = (b2 >> 2) & 0x03
        padding = (b2 >> 1) & 0x01

        if version_bits == 1 or layer_bits == 0 or bitrate_idx in (0, 15) or sample_idx == 3:
            offset += 1
            continue

        layer = 4 - layer_bits  # 3=Layer III, 2=Layer II, 1=Layer I
        version_key = "v1" if version_bits == 3 else "v2"
        bitrate_kbps = MP3_BITRATES.get((version_key, layer), [0] * 16)[bitrate_idx]
        sample_rate = MP3_SAMPLE_RATES[version_bits][sample_idx]
        if bitrate_kbps <= 0 or sample_rate <= 0:
            offset += 1
            continue

        if layer == 1:
            samples_per_frame = 384
            frame_len = (12 * bitrate_kbps * 1000 // sample_rate + padding) * 4
        elif layer == 2:
            samples_per_frame = 1152
            frame_len = 144 * bitrate_kbps * 1000 // sample_rate + padding
        else:
            samples_per_frame = 1152 if version_bits == 3 else 576
            coeff = 144 if version_bits == 3 else 72
            frame_len = coeff * bitrate_kbps * 1000 // sample_rate + padding

        if frame_len < 4 or offset + frame_len > length:
            break

        # En el primer frame comprobamos si hay cabecera Xing/Info VBR
        if frames == 0:
            frame_slice = data[offset : offset + frame_len]
            xing_pos = frame_slice.find(b"Xing")
            if xing_pos < 0:
                xing_pos = frame_slice.find(b"Info")
            if xing_pos >= 0 and xing_pos + 12 <= len(frame_slice):
                flags = struct.unpack(">I", frame_slice[xing_pos + 4 : xing_pos + 8])[0]
                if flags & 0x01:
                    total_frames = struct.unpack(">I", frame_slice[xing_pos + 8 : xing_pos + 12])[0]
                    if total_frames > 0:
                        return max(1, round((total_frames * samples_per_frame) / sample_rate))

        total_seconds += samples_per_frame / sample_rate
        frames += 1
        offset += frame_len

    if frames > 0 and total_seconds > 0.5:
        return max(1, round(total_seconds))
    return None


def _mp4_duration_seconds(path: Path) -> int | None:
    data = path.read_bytes()

    def scan_boxes(start: int, end: int) -> int | None:
        pos = start
        while pos + 8 <= end:
            size, box_type = struct.unpack(">I4s", data[pos : pos + 8])
            header_size = 8
            if size == 1:
                if pos + 16 > end:
                    break
                size = struct.unpack(">Q", data[pos + 8 : pos + 16])[0]
                header_size = 16
            elif size == 0:
                size = end - pos
            if size < header_size or pos + size > end:
                break

            content_start = pos + header_size
            content_end = pos + size
            if box_type == b"moov":
                found = scan_boxes(content_start, content_end)
                if found is not None:
                    return found
            elif box_type == b"mvhd" and content_start + 20 <= content_end:
                version = data[content_start]
                if version == 0 and content_start + 20 <= content_end:
                    timescale, duration = struct.unpack(
                        ">II", data[content_start + 12 : content_start + 20]
                    )
                    if timescale > 0:
                        return max(1, round(duration / timescale))
                elif version == 1 and content_start + 32 <= content_end:
                    timescale, duration = struct.unpack(
                        ">IQ", data[content_start + 20 : content_start + 32]
                    )
                    if timescale > 0:
                        return max(1, round(duration / timescale))
            pos += size
        return None

    return scan_boxes(0, len(data))


def _wav_duration_seconds(path: Path) -> int | None:
    import wave

    try:
        with wave.open(str(path), "rb") as wf:
            rate = wf.getframerate()
            frames = wf.getnframes()
            if rate > 0:
                return max(1, round(frames / rate))
    except Exception:
        return None
    return None


def read_audio_duration_sec(path: Path) -> tuple[int, str | None]:
    ext = path.suffix.lower()
    try:
        if ext == ".mp3":
            dur = _mp3_duration_seconds(path)
            if dur:
                return dur, None
        elif ext in (".m4a", ".mp4", ".aac"):
            dur = _mp4_duration_seconds(path)
            if dur:
                return dur, None
        elif ext == ".wav":
            dur = _wav_duration_seconds(path)
            if dur:
                return dur, None
    except Exception:
        pass

    # Respaldo estimado por tamaño de archivo (~192 kbps = 24 KB/s)
    estimated = max(30, round(path.stat().st_size / 24_000))
    return estimated, f"Duración estimada ({estimated}s) al no poder leer cabeceras exactas de {path.name}"


# ---------------------------------------------------------------------------
# Parseo de archivos de letras y metadatos (.txt / .lrc / .md)
# ---------------------------------------------------------------------------


def split_authors(raw_author: str) -> tuple[list[str], str | None]:
    """Extrae lista limpia de autores y nota de rol opcional (ej. 'Rubenillo (Moderador)')."""
    cleaned = raw_author.strip()
    if not cleaned:
        return [], None

    role_note: str | None = None
    paren = re.search(r"\(([^)]+)\)", cleaned)
    if paren:
        role_note = paren.group(1).strip()
        cleaned = re.sub(r"\s*\([^)]+\)", "", cleaned).strip()

    parts = re.split(r"\s*(?:,|&|\bfeat\.?\b|\bft\.?\b|\bx\b)\s*", cleaned, flags=re.IGNORECASE)
    authors = [p.strip() for p in parts if p.strip()]
    return authors, role_note


def parse_lyrics_file(path: Path) -> dict[str, Any]:
    """Extrae título, autor, dedicatoria, estilo opcional y letra limpia de un archivo de texto."""
    raw = path.read_bytes()
    try:
        text = raw.decode("utf-8-sig")
    except UnicodeDecodeError:
        text = raw.decode("latin-1", errors="replace")

    lines = [line.rstrip() for line in text.splitlines()]
    title: str | None = None
    authors: list[str] = []
    role_note: str | None = None
    dedicated_to: str | None = None
    style: str | None = None

    lyrics_start_idx: int | None = None
    header_scan_limit = min(len(lines), 14)

    for idx in range(header_scan_limit):
        stripped = lines[idx].strip()
        if not stripped:
            continue

        if re.match(r"^-{2,}\s*letra\s*-{2,}$", stripped, re.IGNORECASE) or re.match(
            r"^(?:letra|lyrics)\s*:?\s*$", stripped, re.IGNORECASE
        ):
            lyrics_start_idx = idx + 1
            break

        m_title = re.match(r"^(?:t[ií]tulo|title)\s*:\s*(.+)$", stripped, re.IGNORECASE)
        if m_title:
            title = m_title.group(1).strip()
            continue

        m_author = re.match(r"^(?:autor(?:es)?|author|artista)\s*:\s*(.+)$", stripped, re.IGNORECASE)
        if m_author:
            authors, role_note = split_authors(m_author.group(1))
            if idx == 1 and title is None and lines[0].strip():
                title = smart_spanish_title(lines[0].strip())
            continue

        m_for = re.match(r"^(?:para|dedicad[ao]\s+a)\s*:\s*(.+)$", stripped, re.IGNORECASE)
        if m_for:
            dedicated_to = m_for.group(1).strip()
            continue

        m_style = re.match(r"^(?:estilo|style|g[eé]nero)\s*:\s*(.+)$", stripped, re.IGNORECASE)
        if m_style:
            style = m_style.group(1).strip()
            continue

    if lyrics_start_idx is None:
        # Formato sin marcador explícito "Letra:" (ej. canciones cumpleaños)
        last_header_idx = -1
        for idx in range(header_scan_limit):
            stripped = lines[idx].strip()
            if (
                re.match(r"^(?:t[ií]tulo|title|autor(?:es)?|author|artista|para|dedicad[ao]\s+a|estilo|style|g[eé]nero)\s*:", stripped, re.IGNORECASE)
                or (idx == 0 and title is not None)
            ):
                last_header_idx = idx
            elif stripped and last_header_idx >= 0:
                lyrics_start_idx = idx
                break
        if lyrics_start_idx is None:
            lyrics_start_idx = last_header_idx + 1 if last_header_idx >= 0 else 0

    body = "\n".join(lines[lyrics_start_idx:]).strip()
    is_placeholder = False
    if not body or re.fullmatch(r"letra\.{0,3}", body, re.IGNORECASE):
        body_or_none: str | None = None
        is_placeholder = True
    else:
        body_or_none = body

    lore_parts: list[str] = []
    if dedicated_to:
        lore_parts.append(f"Dedicada a {dedicated_to}.")
    if role_note:
        lore_parts.append(f"Crédito comunitario: {role_note}.")

    return {
        "title": title,
        "authors": authors,
        "style": style,
        "lyrics": body_or_none,
        "is_placeholder_lyrics": is_placeholder,
        "lore_hint": " ".join(lore_parts) if lore_parts else None,
    }


def parse_author_and_title_from_name(stem: str) -> tuple[list[str], str]:
    """Fallback para nombres tipo '01 - Autor - Título' o 'Autor - Título'."""
    cleaned = re.sub(r"^\s*\d+\s*[-._)]\s*", "", stem).strip()
    if " - " in cleaned:
        left, right = cleaned.split(" - ", 1)
        authors, _ = split_authors(left)
        return authors, right.strip()
    return [], cleaned


# ---------------------------------------------------------------------------
# Descubrimiento y emparejamiento en `Musica Arixu` (solo lectura)
# ---------------------------------------------------------------------------


def build_era_spec(folder_name: str, fallback_index: int) -> EraSpec:
    key = normalize_match_key(folder_name)
    preset = ERA_PRESETS.get(key)
    if preset:
        return EraSpec(
            id=preset["id"],
            short_code=preset["short_code"],
            name=preset["name"],
            description=preset["description"],
            accent_hex=preset["accent_hex"],
            playlist_id=preset["playlist_id"],
            playlist_title=preset["playlist_title"],
            playlist_subtitle=preset["playlist_subtitle"],
            default_style=preset["default_style"],
            featured_in=preset["featured_in"],
            order=preset["order"],
            featured_count=preset["featured_count"],
            source_folder_name=folder_name,
        )

    slug = slugify(folder_name)
    short_code = "".join(part[0] for part in slug.split("-") if part)[:3] or f"e{fallback_index}"
    display_name = smart_spanish_title(folder_name)
    accent = FALLBACK_ACCENT_PALETTE[fallback_index % len(FALLBACK_ACCENT_PALETTE)]
    return EraSpec(
        id=f"era-{slug}",
        short_code=short_code,
        name=display_name,
        description=f"Colección comunitaria importada desde '{folder_name}'.",
        accent_hex=accent,
        playlist_id=f"pl-{slug}",
        playlist_title=display_name,
        playlist_subtitle=f"Canciones sincronizadas desde {folder_name}",
        default_style="Temazo Comunitario",
        featured_in=display_name,
        order=100 + fallback_index,
        featured_count=1,
        source_folder_name=folder_name,
    )


def pick_best_file(files: list[Path], preferred_exts: tuple[str, ...]) -> Path | None:
    if not files:
        return None
    rank = {ext: idx for idx, ext in enumerate(preferred_exts)}
    return sorted(files, key=lambda f: (rank.get(f.suffix.lower(), 99), f.name.lower()))[0]


def discover_library(
    source_root: Path,
    overrides: dict[str, Any],
) -> tuple[list[EraSpec], list[DiscoveredTrack], list[UnmatchedItem]]:
    eras: list[EraSpec] = []
    tracks: list[DiscoveredTrack] = []
    unmatched: list[UnmatchedItem] = []

    top_dirs = sorted(
        [p for p in source_root.iterdir() if p.is_dir() and not p.name.startswith(".")],
        key=lambda p: (ERA_PRESETS.get(normalize_match_key(p.name), {}).get("order", 100), p.name.lower()),
    )

    # Archivos sueltos en la raíz de Musica Arixu (si algún día el usuario añade canciones ahí)
    root_files = [
        p for p in sorted(source_root.iterdir()) if p.is_file() and p.name.lower() not in IGNORED_FILES
    ]
    if root_files:
        root_era = build_era_spec("Comunidad ImArixu", fallback_index=len(top_dirs))
        root_tracks, root_unmatched = _scan_flat_files(
            source_root=source_root,
            container=source_root,
            files=root_files,
            era=root_era,
            overrides=overrides,
        )
        if root_tracks:
            eras.append(root_era)
            tracks.extend(root_tracks)
        unmatched.extend(root_unmatched)

    for era_idx, era_dir in enumerate(top_dirs):
        era = build_era_spec(era_dir.name, fallback_index=era_idx)
        era_tracks: list[DiscoveredTrack] = []

        sub_dirs = sorted(
            [p for p in era_dir.iterdir() if p.is_dir() and not p.name.startswith(".")],
            key=lambda p: p.name.lower(),
        )
        direct_files = [
            p for p in sorted(era_dir.iterdir()) if p.is_file() and p.name.lower() not in IGNORED_FILES
        ]

        # 1. Carpetas por canción dentro de cada colección
        for song_dir in sub_dirs:
            files_in_dir = [
                p
                for p in sorted(song_dir.iterdir())
                if p.is_file() and p.name.lower() not in IGNORED_FILES
            ]
            audio_files = [p for p in files_in_dir if p.suffix.lower() in AUDIO_EXTENSIONS]
            cover_files = [p for p in files_in_dir if p.suffix.lower() in COVER_EXTENSIONS]
            lyrics_files = [p for p in files_in_dir if p.suffix.lower() in LYRICS_EXTENSIONS]
            unknown_files = [
                p
                for p in files_in_dir
                if p.suffix.lower() not in (AUDIO_EXTENSIONS | COVER_EXTENSIONS | LYRICS_EXTENSIONS)
            ]

            for extra in unknown_files:
                unmatched.append(
                    UnmatchedItem(
                        relative_path=str(extra.relative_to(source_root)),
                        reason="unsupported_extension",
                        details=f"Extensión no reconocida ({extra.suffix or 'sin extensión'})",
                        files=[str(extra.relative_to(source_root))],
                    )
                )

            if not audio_files:
                details = "Carpeta sin archivo de audio (.mp3/.m4a/.ogg/.wav)"
                if lyrics_files:
                    parsed = parse_lyrics_file(lyrics_files[0])
                    if parsed["is_placeholder_lyrics"]:
                        details += " y con letra de marcador ('Letra...')"
                unmatched.append(
                    UnmatchedItem(
                        relative_path=str(song_dir.relative_to(source_root)),
                        reason="missing_audio",
                        details=details,
                        files=[str(f.relative_to(source_root)) for f in files_in_dir],
                    )
                )
                continue

            if len(audio_files) == 1:
                audio = audio_files[0]
                cover = pick_best_file(cover_files, (".webp", ".jpg", ".jpeg", ".png"))
                lyrics_file = pick_best_file(lyrics_files, (".txt", ".lrc", ".md"))
                discovered = _build_discovered_track(
                    source_root=source_root,
                    era=era,
                    audio_path=audio,
                    cover_path=cover,
                    lyrics_path=lyrics_file,
                    folder_hint=song_dir.name,
                    overrides=overrides,
                    extra_covers=len(cover_files) - (1 if cover else 0),
                )
                era_tracks.append(discovered)
            else:
                flat_tracks, flat_unmatched = _scan_flat_files(
                    source_root=source_root,
                    container=song_dir,
                    files=files_in_dir,
                    era=era,
                    overrides=overrides,
                )
                era_tracks.extend(flat_tracks)
                unmatched.extend(flat_unmatched)

        # 2. Archivos sueltos directamente dentro de la carpeta de la colección
        if direct_files:
            flat_tracks, flat_unmatched = _scan_flat_files(
                source_root=source_root,
                container=era_dir,
                files=direct_files,
                era=era,
                overrides=overrides,
            )
            era_tracks.extend(flat_tracks)
            unmatched.extend(flat_unmatched)

        era_tracks = [t for t in era_tracks if t.track_id not in EXCLUDED_TRACK_IDS]

        if era_tracks:
            # Marca las primeras N canciones de cada era como destacadas por defecto (si no hay override)
            track_overrides = overrides.get("tracks", {})
            for idx, track in enumerate(era_tracks):
                override_entry = track_overrides.get(track.track_id, {})
                if "isFeatured" not in override_entry:
                    track.is_featured = idx < era.featured_count
            eras.append(era)
            tracks.extend(era_tracks)

    # Garantizar IDs y slugs únicos aunque existieran colisiones futuras
    seen_ids: set[str] = set()
    for track in tracks:
        base_id = track.track_id
        counter = 2
        while track.track_id in seen_ids:
            track.track_id = f"{base_id}-{counter}"
            track.slug = f"{track.slug}-{counter}"
            counter += 1
        seen_ids.add(track.track_id)

    return eras, tracks, unmatched


def _scan_flat_files(
    source_root: Path,
    container: Path,
    files: list[Path],
    era: EraSpec,
    overrides: dict[str, Any],
) -> tuple[list[DiscoveredTrack], list[UnmatchedItem]]:
    audios = [p for p in files if p.suffix.lower() in AUDIO_EXTENSIONS]
    covers = [p for p in files if p.suffix.lower() in COVER_EXTENSIONS]
    lyrics_files = [p for p in files if p.suffix.lower() in LYRICS_EXTENSIONS]
    unknown = [
        p
        for p in files
        if p.suffix.lower() not in (AUDIO_EXTENSIONS | COVER_EXTENSIONS | LYRICS_EXTENSIONS)
    ]

    matched_covers: set[Path] = set()
    matched_lyrics: set[Path] = set()
    discovered: list[DiscoveredTrack] = []
    unmatched: list[UnmatchedItem] = []

    for extra in unknown:
        unmatched.append(
            UnmatchedItem(
                relative_path=str(extra.relative_to(source_root)),
                reason="unsupported_extension",
                details=f"Extensión no reconocida ({extra.suffix or 'sin extensión'})",
                files=[str(extra.relative_to(source_root))],
            )
        )

    cover_by_key = {normalize_match_key(c.stem): c for c in covers}
    lyrics_by_key = {normalize_match_key(l.stem): l for l in lyrics_files}

    for audio in audios:
        key = normalize_match_key(audio.stem)
        cover = cover_by_key.get(key)
        if cover:
            matched_covers.add(cover)
        lyrics_file = lyrics_by_key.get(key)
        if lyrics_file:
            matched_lyrics.add(lyrics_file)
        discovered.append(
            _build_discovered_track(
                source_root=source_root,
                era=era,
                audio_path=audio,
                cover_path=cover,
                lyrics_path=lyrics_file,
                folder_hint=audio.stem,
                overrides=overrides,
            )
        )

    for orphan_cover in covers:
        if orphan_cover not in matched_covers:
            unmatched.append(
                UnmatchedItem(
                    relative_path=str(orphan_cover.relative_to(source_root)),
                    reason="orphan_cover",
                    details="Portada suelta sin archivo de audio emparejado por nombre",
                    files=[str(orphan_cover.relative_to(source_root))],
                )
            )
    for orphan_lyrics in lyrics_files:
        if orphan_lyrics not in matched_lyrics:
            unmatched.append(
                UnmatchedItem(
                    relative_path=str(orphan_lyrics.relative_to(source_root)),
                    reason="orphan_lyrics",
                    details="Archivo de letra suelto sin archivo de audio emparejado por nombre",
                    files=[str(orphan_lyrics.relative_to(source_root))],
                )
            )

    return discovered, unmatched


def _build_discovered_track(
    source_root: Path,
    era: EraSpec,
    audio_path: Path,
    cover_path: Path | None,
    lyrics_path: Path | None,
    folder_hint: str,
    overrides: dict[str, Any],
    extra_covers: int = 0,
) -> DiscoveredTrack:
    warnings: list[str] = []
    parsed_lyrics: dict[str, Any] = {}
    if lyrics_path is not None:
        parsed_lyrics = parse_lyrics_file(lyrics_path)
        if parsed_lyrics.get("is_placeholder_lyrics"):
            warnings.append("placeholder_lyrics")
    else:
        warnings.append("missing_lyrics")

    if cover_path is None:
        warnings.append("missing_cover")
    if extra_covers > 0:
        warnings.append(f"multiple_covers_ignored:{extra_covers}")

    fallback_authors, fallback_title = parse_author_and_title_from_name(audio_path.stem)
    if not fallback_title:
        _, fallback_title = parse_author_and_title_from_name(folder_hint)

    title = parsed_lyrics.get("title") or fallback_title or audio_path.stem
    lyricists = parsed_lyrics.get("authors") or fallback_authors or ["Comunidad ImArixu"]
    style = parsed_lyrics.get("style") or era.default_style

    duration_sec, dur_warn = read_audio_duration_sec(audio_path)
    if dur_warn:
        warnings.append(dur_warn)

    base_slug = slugify(folder_hint if folder_hint else audio_path.stem)
    clean_slug = f"{era.short_code}-{base_slug}"
    track_id = f"trk-{clean_slug}"

    audio_ext = audio_path.suffix.lower()
    audio_rel_path = f"audio/{clean_slug}{audio_ext}"

    cover_rel_path: str | None = None
    if cover_path is not None:
        cover_ext = ".webp" if HAS_PILLOW else cover_path.suffix.lower()
        cover_rel_path = f"covers/tracks/{clean_slug}{cover_ext}"

    mtime = dt.datetime.fromtimestamp(audio_path.stat().st_mtime, tz=dt.timezone.utc)
    default_release_date = mtime.strftime("%Y-%m-%d")
    default_lore = parsed_lyrics.get("lore_hint") or (
        f"Temazo de la comunidad de ImArixu ({era.name})."
    )

    override = overrides.get("tracks", {}).get(track_id, {})
    return DiscoveredTrack(
        track_id=track_id,
        slug=clean_slug,
        era=era,
        title=override.get("title", title),
        lyricists=override.get("lyricists", lyricists),
        producers_or_tools=override.get("producersOrTools", ["Comunidad ImArixu"]),
        featured_in=override.get("featuredIn", era.featured_in),
        style=override.get("style", style),
        duration_sec=int(override.get("durationSec", duration_sec)),
        audio_source=audio_path,
        audio_rel_path=audio_rel_path,
        cover_source=cover_path,
        cover_rel_path=cover_rel_path,
        lyrics_source=lyrics_path,
        lyrics=override.get("lyrics", parsed_lyrics.get("lyrics")),
        lore_note=override.get("loreNote", default_lore),
        release_date=override.get("releaseDate", default_release_date),
        is_featured=bool(override.get("isFeatured", False)),
        warnings=warnings,
    )


# ---------------------------------------------------------------------------
# Exportación de assets optimizados, JSON y código Kotlin para commonMain
# ---------------------------------------------------------------------------


def export_cover_image(source: Path, dest: Path, max_size: int = DEFAULT_COVER_MAX_SIZE) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists() and dest.stat().st_mtime >= source.stat().st_mtime and dest.stat().st_size > 0:
        return
    if HAS_PILLOW and dest.suffix.lower() == ".webp":
        with Image.open(source) as img:
            img = ImageOps.exif_transpose(img)
            if img.mode not in ("RGB", "RGBA"):
                img = img.convert("RGB")
            img.thumbnail((max_size, max_size), Image.Resampling.LANCZOS)
            img.save(dest, format="WEBP", quality=DEFAULT_WEBP_QUALITY, method=6)
    else:
        shutil.copy2(source, dest)


def copy_if_changed(source: Path, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists():
        src_stat = source.stat()
        dst_stat = dest.stat()
        if src_stat.st_size == dst_stat.st_size and int(src_stat.st_mtime) == int(dst_stat.st_mtime):
            return
    shutil.copy2(source, dest)


def join_url(base: str, rel_path: str) -> str:
    return f"{base.rstrip('/')}/{rel_path.lstrip('/')}"


def build_catalog_dict(
    eras: list[EraSpec],
    tracks: list[DiscoveredTrack],
    audio_base_url: str,
    covers_base_url: str,
    updated_at: str,
    version: int = 2,
) -> dict[str, Any]:
    tracks_by_era: dict[str, list[DiscoveredTrack]] = {}
    for t in tracks:
        tracks_by_era.setdefault(t.era.id, []).append(t)

    featured_tracks = [t for t in tracks if t.is_featured]
    if not featured_tracks:
        featured_tracks = tracks[: min(6, len(tracks))]

    playlists: list[dict[str, Any]] = []

    # Playlist destacada principal que reúne selecciones de todas las eras
    primary_era = eras[0]
    featured_cover_rel = "covers/playlists/pl-esenciales-imarixu" + (
        ".webp" if HAS_PILLOW else (featured_tracks[0].cover_source.suffix.lower() if featured_tracks[0].cover_source else ".webp")
    )
    playlists.append(
        {
            "id": "pl-esenciales-imarixu",
            "title": "Esenciales de ArixuMusic",
            "subtitle": "Selección destacada de todas las eras de la comunidad de ImArixu",
            "coverUrl": join_url(covers_base_url, featured_cover_rel.removeprefix("covers/")),
            "eraId": primary_era.id,
            "trackIds": [t.track_id for t in featured_tracks],
        }
    )

    for era in eras:
        era_tracks = tracks_by_era.get(era.id, [])
        if not era_tracks:
            continue
        first_with_cover = next((t for t in era_tracks if t.cover_rel_path), None)
        ext = Path(first_with_cover.cover_rel_path).suffix if first_with_cover and first_with_cover.cover_rel_path else ".webp"
        pl_cover_rel = f"playlists/{era.playlist_id}{ext}"
        playlists.append(
            {
                "id": era.playlist_id,
                "title": era.playlist_title,
                "subtitle": era.playlist_subtitle,
                "coverUrl": join_url(covers_base_url, pl_cover_rel),
                "eraId": era.id,
                "trackIds": [t.track_id for t in era_tracks],
            }
        )

    catalog_tracks: list[dict[str, Any]] = []
    for t in tracks:
        audio_filename = t.audio_rel_path.removeprefix("audio/")
        cover_url = (
            join_url(covers_base_url, t.cover_rel_path.removeprefix("covers/"))
            if t.cover_rel_path
            else ""
        )
        catalog_tracks.append(
            {
                "id": t.track_id,
                "title": t.title,
                "credits": {
                    "lyricists": t.lyricists,
                    "producersOrTools": t.producers_or_tools,
                    "featuredIn": t.featured_in,
                },
                "style": t.style,
                "eraId": t.era.id,
                "durationSec": t.duration_sec,
                "audioUrl": join_url(audio_base_url, audio_filename),
                "coverUrl": cover_url,
                "lyrics": t.lyrics,
                "loreNote": t.lore_note,
                "releaseDate": t.release_date,
                "isFeatured": t.is_featured,
            }
        )

    return {
        "version": version,
        "updatedAt": updated_at,
        "featuredPlaylistId": "pl-esenciales-imarixu",
        "eras": [
            {
                "id": e.id,
                "name": e.name,
                "description": e.description,
                "accentHex": e.accent_hex,
            }
            for e in eras
        ],
        "playlists": playlists,
        "tracks": catalog_tracks,
    }


def kt_str(value: str) -> str:
    escaped = (
        value.replace("\\", "\\\\")
        .replace('"', '\\"')
        .replace("$", "\\u0024")
        .replace("\r", "")
        .replace("\n", "\\n")
    )
    return f'"{escaped}"'


def kt_nullable_str(value: str | None) -> str:
    return "null" if value is None else kt_str(value)


def kt_str_list(values: list[str], indent: str) -> str:
    if not values:
        return "emptyList()"
    if len(values) <= 3 and sum(len(v) for v in values) < 70:
        inner = ", ".join(kt_str(v) for v in values)
        return f"listOf({inner})"
    lines = ["listOf("]
    for v in values:
        lines.append(f"{indent}    {kt_str(v)},")
    lines.append(f"{indent})")
    return "\n".join(lines)


def generate_kotlin_catalog(catalog: dict[str, Any], output_kt: Path) -> None:
    """Genera `GeneratedCommunityCatalog.kt` en `commonMain` sin romper Android Studio ni Web."""
    output_kt.parent.mkdir(parents=True, exist_ok=True)
    lines: list[str] = [
        "package com.imarixu.arixumusic.data.repository",
        "",
        "import com.imarixu.arixumusic.domain.model.Catalog",
        "import com.imarixu.arixumusic.domain.model.Era",
        "import com.imarixu.arixumusic.domain.model.Playlist",
        "import com.imarixu.arixumusic.domain.model.Track",
        "import com.imarixu.arixumusic.domain.model.TrackCredits",
        "",
        "/**",
        " * Catálogo comunitario real generado automáticamente desde `Musica Arixu`",
        " * mediante `python scripts/sync_musica_arixu.py`.",
        " *",
        " * No edites este archivo a mano: personaliza metadatos en",
        " * `catalog-template/metadata-overrides.json` y vuelve a ejecutar el script.",
        " */",
        "internal object GeneratedCommunityCatalog {",
        "",
        "    val catalog: Catalog = Catalog(",
        f"        version = {catalog['version']},",
        f"        updatedAt = {kt_str(catalog['updatedAt'])},",
        f"        featuredPlaylistId = {kt_nullable_str(catalog.get('featuredPlaylistId'))},",
        "        eras = listOf(",
    ]

    for era in catalog["eras"]:
        lines.extend(
            [
                "            Era(",
                f"                id = {kt_str(era['id'])},",
                f"                name = {kt_str(era['name'])},",
                f"                description = {kt_str(era['description'])},",
                f"                accentHex = {kt_str(era['accentHex'])},",
                "            ),",
            ]
        )

    lines.extend(["        ),", "        playlists = listOf("])
    for pl in catalog["playlists"]:
        lines.extend(
            [
                "            Playlist(",
                f"                id = {kt_str(pl['id'])},",
                f"                title = {kt_str(pl['title'])},",
                f"                subtitle = {kt_str(pl['subtitle'])},",
                f"                coverUrl = {kt_str(pl['coverUrl'])},",
                f"                eraId = {kt_str(pl['eraId'])},",
                f"                trackIds = {kt_str_list(pl['trackIds'], '                ')},",
                "            ),",
            ]
        )

    lines.extend(["        ),", "        tracks = buildTracks(),", "    )", ""])

    # Separar pistas en bloques pequeños evita cualquier límite de tamaño de método en JVM/Wasm
    chunk_size = 10
    tracks = catalog["tracks"]
    chunk_names: list[str] = []
    for chunk_idx in range(0, len(tracks), chunk_size):
        fn_name = f"tracksPart{chunk_idx // chunk_size + 1}"
        chunk_names.append(fn_name)

    lines.append("    private fun buildTracks(): List<Track> = buildList {")
    for fn_name in chunk_names:
        lines.append(f"        addAll({fn_name}())")
    lines.append("    }")
    lines.append("")

    for chunk_idx in range(0, len(tracks), chunk_size):
        fn_name = f"tracksPart{chunk_idx // chunk_size + 1}"
        chunk = tracks[chunk_idx : chunk_idx + chunk_size]
        lines.append(f"    private fun {fn_name}(): List<Track> = listOf(")
        for t in chunk:
            credits = t["credits"]
            lines.extend(
                [
                    "        Track(",
                    f"            id = {kt_str(t['id'])},",
                    f"            title = {kt_str(t['title'])},",
                    "            credits = TrackCredits(",
                    f"                lyricists = {kt_str_list(credits['lyricists'], '                ')},",
                    f"                producersOrTools = {kt_str_list(credits['producersOrTools'], '                ')},",
                    f"                featuredIn = {kt_nullable_str(credits.get('featuredIn'))},",
                    "            ),",
                    f"            style = {kt_str(t['style'])},",
                    f"            eraId = {kt_str(t['eraId'])},",
                    f"            durationSec = {t['durationSec']},",
                    f"            audioUrl = {kt_str(t['audioUrl'])},",
                    f"            coverUrl = {kt_str(t['coverUrl'])},",
                    f"            lyrics = {kt_nullable_str(t.get('lyrics'))},",
                    f"            loreNote = {kt_nullable_str(t.get('loreNote'))},",
                    f"            releaseDate = {kt_str(t['releaseDate'])},",
                    f"            isFeatured = {'true' if t.get('isFeatured') else 'false'},",
                    "        ),",
                ]
            )
        lines.append("    )")
        lines.append("")

    lines.append("}")
    output_kt.write_text("\n".join(lines) + "\n", encoding="utf-8")


# ---------------------------------------------------------------------------
# Servidor HTTP local con CORS + soporte HTTP Range (para pruebas locales)
# ---------------------------------------------------------------------------


class CorsRangeRequestHandler(http.server.SimpleHTTPRequestHandler):
    def end_headers(self) -> None:
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Range, If-None-Match, If-Modified-Since")
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("X-Content-Type-Options", "nosniff")
        super().end_headers()

    def do_OPTIONS(self) -> None:
        self.send_response(204)
        self.end_headers()

    def _resolve_safe_path(self) -> Path | None:
        raw_path = urllib.parse.unquote(self.path.split("?", 1)[0].split("#", 1)[0])
        if "\x00" in raw_path or "\\" in raw_path or ".." in raw_path.split("/"):
            return None
        base_dir = Path(self.directory).resolve()
        translated = Path(self.translate_path(self.path)).resolve()
        try:
            translated.relative_to(base_dir)
        except ValueError:
            return None
        return translated

    def send_head(self):  # type: ignore[override]
        safe_path = self._resolve_safe_path()
        if safe_path is None:
            self.send_error(403, "Forbidden")
            return None

        range_header = self.headers.get("Range")
        if not range_header:
            return super().send_head()

        if not safe_path.is_file():
            return super().send_head()

        match = re.match(r"bytes=(\d*)-(\d*)", range_header)
        if not match:
            return super().send_head()

        file_size = safe_path.stat().st_size
        start = int(match.group(1)) if match.group(1) else 0
        end = int(match.group(2)) if match.group(2) else file_size - 1
        if start >= file_size or end < start:
            self.send_error(416, "Requested Range Not Satisfiable")
            return None
        end = min(end, file_size - 1)
        content_length = end - start + 1
        ctype = mimetypes.guess_type(str(safe_path))[0] or "application/octet-stream"

        try:
            f = safe_path.open("rb")
            f.seek(start)
        except OSError:
            self.send_error(404, "File not found")
            return None
        self.send_response(206)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Range", f"bytes {start}-{end}/{file_size}")
        self.send_header("Content-Length", str(content_length))
        self.end_headers()
        self._range_remaining = content_length
        return f

    def copyfile(self, source, outputfile) -> None:  # type: ignore[override]
        remaining = getattr(self, "_range_remaining", None)
        if remaining is None:
            super().copyfile(source, outputfile)
            return
        self._range_remaining = None
        chunk_size = 64 * 1024
        while remaining > 0:
            chunk = source.read(min(chunk_size, remaining))
            if not chunk:
                break
            outputfile.write(chunk)
            remaining -= len(chunk)


def serve_local_media(directory: Path, host: str, port: int) -> None:
    if not directory.is_dir():
        raise FileNotFoundError(
            f"No existe {directory}. Ejecuta primero `python scripts/sync_musica_arixu.py`."
        )
    handler = functools.partial(CorsRangeRequestHandler, directory=str(directory))
    with socketserver.TCPServer((host, port), handler) as httpd:
        print(f"Servidor local de ArixuMusic activo en http://{host}:{port}/")
        print(f"  Catálogo JSON: http://{host}:{port}/catalogo.json")
        print(f"  Emulador Android: http://10.0.2.2:{port}/catalogo.json")
        print("Pulsa Ctrl+C para detenerlo.")
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\nServidor detenido.")


# ---------------------------------------------------------------------------
# Flujo principal de sincronización
# ---------------------------------------------------------------------------


def load_overrides(overrides_path: Path) -> dict[str, Any]:
    if not overrides_path.is_file():
        return {
            "_comment": (
                "Edita este archivo para completar o personalizar metadatos comunitarios "
                "(style, producersOrTools, featuredIn, loreNote, releaseDate, isFeatured, title, lyricists) "
                "sin perderlos al volver a ejecutar `python scripts/sync_musica_arixu.py`."
            ),
            "tracks": {},
        }
    return json.loads(overrides_path.read_text(encoding="utf-8"))


def sync(args: argparse.Namespace) -> None:
    project_root = Path(__file__).resolve().parent.parent
    source_root = resolve_musica_arixu_dir(args.source)
    local_media_dir = project_root / "local-media"
    template_dir = project_root / "catalog-template"
    overrides_path = template_dir / "metadata-overrides.json"
    kotlin_output = (
        project_root
        / "composeApp"
        / "src"
        / "commonMain"
        / "kotlin"
        / "com"
        / "imarixu"
        / "arixumusic"
        / "data"
        / "repository"
        / "GeneratedCommunityCatalog.kt"
    )

    overrides = load_overrides(overrides_path)
    eras, tracks, unmatched = discover_library(source_root, overrides)
    if not tracks:
        raise RuntimeError(f"No se encontró ninguna pista de audio válida dentro de {source_root}")

    if args.base_url:
        base = args.base_url.rstrip("/")
        audio_base_url = f"{base}/audio"
        covers_base_url = f"{base}/covers"
    else:
        audio_base_url = args.audio_base_url.rstrip("/")
        covers_base_url = args.covers_base_url.rstrip("/")

    # 1. Copiar audios y exportar portadas limpias en `local-media/` (sin tocar `Musica Arixu`)
    local_media_dir.mkdir(parents=True, exist_ok=True)
    if not args.no_template_covers:
        (template_dir / "covers" / "tracks").mkdir(parents=True, exist_ok=True)
        (template_dir / "covers" / "playlists").mkdir(parents=True, exist_ok=True)

    for track in tracks:
        if not args.skip_audio_copy:
            copy_if_changed(track.audio_source, local_media_dir / track.audio_rel_path)

        if track.cover_source and track.cover_rel_path:
            local_cover_dest = local_media_dir / track.cover_rel_path
            export_cover_image(track.cover_source, local_cover_dest)
            if not args.no_template_covers:
                template_cover_dest = template_dir / track.cover_rel_path
                copy_if_changed(local_cover_dest, template_cover_dest)

    # Portadas representativas para cada playlist (usando la primera pista con portada de cada una)
    featured_tracks = [t for t in tracks if t.is_featured] or tracks
    first_featured_cover = next((t for t in featured_tracks if t.cover_source and t.cover_rel_path), None)
    if first_featured_cover and first_featured_cover.cover_rel_path:
        ext = Path(first_featured_cover.cover_rel_path).suffix
        src_cover = local_media_dir / first_featured_cover.cover_rel_path
        pl_dest = local_media_dir / "covers" / "playlists" / f"pl-esenciales-imarixu{ext}"
        copy_if_changed(src_cover, pl_dest)
        if not args.no_template_covers:
            copy_if_changed(src_cover, template_dir / "covers" / "playlists" / f"pl-esenciales-imarixu{ext}")

    for era in eras:
        first_era_cover = next((t for t in tracks if t.era.id == era.id and t.cover_rel_path), None)
        if first_era_cover and first_era_cover.cover_rel_path:
            ext = Path(first_era_cover.cover_rel_path).suffix
            src_cover = local_media_dir / first_era_cover.cover_rel_path
            pl_dest = local_media_dir / "covers" / "playlists" / f"{era.playlist_id}{ext}"
            copy_if_changed(src_cover, pl_dest)
            if not args.no_template_covers:
                copy_if_changed(src_cover, template_dir / "covers" / "playlists" / f"{era.playlist_id}{ext}")

    updated_at = dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")

    # 2. Generar manifiesto remoto (`catalog-template/catalogo.json`) y local (`local-media/catalogo.json`)
    catalog_remote = build_catalog_dict(
        eras=eras,
        tracks=tracks,
        audio_base_url=audio_base_url,
        covers_base_url=covers_base_url,
        updated_at=updated_at,
        version=args.catalog_version,
    )
    local_server_base = f"http://127.0.0.1:{args.port}"
    catalog_local = build_catalog_dict(
        eras=eras,
        tracks=tracks,
        audio_base_url=f"{local_server_base}/audio",
        covers_base_url=f"{local_server_base}/covers",
        updated_at=updated_at,
        version=args.catalog_version,
    )

    template_dir.mkdir(parents=True, exist_ok=True)
    (template_dir / "catalogo.json").write_text(
        json.dumps(catalog_remote, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    (local_media_dir / "catalogo.json").write_text(
        json.dumps(catalog_local, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )

    if not overrides_path.exists():
        overrides_path.write_text(
            json.dumps(overrides, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )

    # 3. Generar `GeneratedCommunityCatalog.kt` para `commonMain`
    generate_kotlin_catalog(catalog_remote, kotlin_output)

    # 4. Generar informe detallado de emparejamiento y archivos sueltos/incompletos
    report = {
        "syncedAt": updated_at,
        "sourceDir": source_root.name,
        "pillowCoverOptimization": HAS_PILLOW,
        "summary": {
            "eras": len(eras),
            "playlists": len(catalog_remote["playlists"]),
            "tracksMatched": len(tracks),
            "tracksWithCover": sum(1 for t in tracks if t.cover_source is not None),
            "tracksWithLyrics": sum(1 for t in tracks if t.lyrics is not None),
            "tracksWithWarnings": sum(1 for t in tracks if t.warnings),
            "unmatchedItems": len(unmatched),
        },
        "matchedTracks": [
            {
                "id": t.track_id,
                "eraId": t.era.id,
                "title": t.title,
                "lyricists": t.lyricists,
                "durationSec": t.duration_sec,
                "sourceAudio": str(t.audio_source.relative_to(source_root)),
                "sourceCover": str(t.cover_source.relative_to(source_root)) if t.cover_source else None,
                "sourceLyrics": str(t.lyrics_source.relative_to(source_root)) if t.lyrics_source else None,
                "cleanAudio": t.audio_rel_path,
                "cleanCover": t.cover_rel_path,
                "warnings": t.warnings,
            }
            for t in tracks
        ],
        "unmatchedItems": [
            {
                "relativePath": u.relative_path,
                "reason": u.reason,
                "details": u.details,
                "files": u.files,
            }
            for u in unmatched
        ],
    }

    report_json = json.dumps(report, ensure_ascii=False, indent=2) + "\n"
    (local_media_dir / "sync-report.json").write_text(report_json, encoding="utf-8")
    (template_dir / "sync-report.json").write_text(report_json, encoding="utf-8")

    # Resumen por consola
    print(f"Origen detectado (solo lectura): {source_root}")
    print(
        f"Sincronización completada: {len(tracks)} canciones, {len(eras)} eras, "
        f"{len(catalog_remote['playlists'])} playlists."
    )
    print(
        f"  Portadas emparejadas: {report['summary']['tracksWithCover']}/{len(tracks)} "
        f"(optimización WebP Pillow: {'sí' if HAS_PILLOW else 'no'})"
    )
    print(f"  Letras emparejadas:   {report['summary']['tracksWithLyrics']}/{len(tracks)}")
    print(f"  Elementos sin emparejar / incompletos: {len(unmatched)}")
    for item in unmatched:
        print(f"    - [{item.reason}] {item.relative_path}: {item.details}")
    print(f"Catálogo JSON actualizado:  {template_dir / 'catalogo.json'}")
    print(f"Assets locales preparados:  {local_media_dir}")
    print(f"Catálogo Kotlin generado:   {kotlin_output}")


def build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Sincroniza canciones, portadas y letras de 'Musica Arixu' con ArixuMusic (KMP)."
    )
    parser.add_argument(
        "--source",
        default=None,
        help="Ruta manual a la carpeta 'Musica Arixu' (si se omite, se detecta automáticamente).",
    )
    parser.add_argument(
        "--base-url",
        default=None,
        help="URL base única para audio y portadas (ej. https://cdn.tu-dominio.com o http://127.0.0.1:8080).",
    )
    parser.add_argument(
        "--audio-base-url",
        default=DEFAULT_AUDIO_BASE_URL,
        help=f"URL base para audios cuando no se usa --base-url (por defecto: {DEFAULT_AUDIO_BASE_URL}).",
    )
    parser.add_argument(
        "--covers-base-url",
        default=DEFAULT_COVERS_BASE_URL,
        help=f"URL base para portadas cuando no se usa --base-url (por defecto: {DEFAULT_COVERS_BASE_URL}).",
    )
    parser.add_argument(
        "--catalog-version",
        type=int,
        default=5,
        help="Número de versión entero del catálogo generado (por defecto: 5).",
    )
    parser.add_argument(
        "--skip-audio-copy",
        action="store_true",
        help="Omite la copia de archivos de audio a local-media/audio/ (útil para regenerar solo JSON/Kotlin).",
    )
    parser.add_argument(
        "--no-template-covers",
        action="store_true",
        help="No copia las portadas WebP optimizadas dentro de catalog-template/covers/.",
    )
    parser.add_argument(
        "--serve",
        action="store_true",
        help="Tras sincronizar (o con --serve-only), levanta un servidor HTTP local con CORS y Range en local-media/.",
    )
    parser.add_argument(
        "--serve-only",
        action="store_true",
        help="Levanta el servidor HTTP local de local-media/ sin re-ejecutar la sincronización.",
    )
    parser.add_argument("--host", default="127.0.0.1", help="Host del servidor local (por defecto: 127.0.0.1).")
    parser.add_argument("--port", type=int, default=8080, help="Puerto del servidor local (por defecto: 8080).")
    return parser


def main() -> int:
    parser = build_arg_parser()
    args = parser.parse_args()
    project_root = Path(__file__).resolve().parent.parent

    if not args.serve_only:
        sync(args)

    if args.serve or args.serve_only:
        serve_local_media(project_root / "local-media", host=args.host, port=args.port)

    return 0


if __name__ == "__main__":
    sys.exit(main())
