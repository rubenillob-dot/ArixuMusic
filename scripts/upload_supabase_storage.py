#!/usr/bin/env python3
"""
Sube los archivos generados en `local-media/` (audio, portadas y opcionalmente catalogo.json)
a un bucket público de Supabase Storage usando únicamente la biblioteca estándar de Python.

Credenciales (en orden de prioridad):
  1. Argumentos CLI: --url, --key, --bucket
  2. Variables de entorno: SUPABASE_URL, SUPABASE_SECRET_KEY (o SUPABASE_SERVICE_ROLE_KEY), SUPABASE_BUCKET
  3. Archivo `.env.local` o `.env` en la raíz del proyecto (ignorados en Git)

Uso típico:
  python scripts/upload_supabase_storage.py
  python scripts/upload_supabase_storage.py --bucket arixumusic-media --include-catalog
"""

from __future__ import annotations

import argparse
import concurrent.futures
import mimetypes
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass
from pathlib import Path

MIME_OVERRIDES: dict[str, str] = {
    ".mp3": "audio/mpeg",
    ".m4a": "audio/mp4",
    ".aac": "audio/aac",
    ".ogg": "audio/ogg",
    ".opus": "audio/opus",
    ".wav": "audio/wav",
    ".flac": "audio/flac",
    ".webp": "image/webp",
    ".jpg": "image/jpeg",
    ".jpeg": "image/jpeg",
    ".png": "image/png",
    ".json": "application/json; charset=utf-8",
}

DEFAULT_BUCKET = "arixumusic-media"
MEDIA_CACHE_CONTROL = "max-age=31536000"  # 1 año (audio y portadas inmutables)
CATALOG_CACHE_CONTROL = "max-age=300"     # 5 minutos (catalogo.json)


@dataclass
class UploadItem:
    local_path: Path
    object_path: str
    content_type: str
    cache_control: str
    size_bytes: int


def load_dotenv_files(project_root: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for filename in (".env", ".env.local"):
        env_path = project_root / filename
        if not env_path.is_file():
            continue
        for raw_line in env_path.read_text(encoding="utf-8").splitlines():
            line = raw_line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, val = line.split("=", 1)
            key = key.strip()
            val = val.strip().strip('"').strip("'")
            if key:
                values[key] = val
    return values


def resolve_config(args: argparse.Namespace, project_root: Path) -> tuple[str, str, str]:
    dotenv = load_dotenv_files(project_root)

    def get_value(cli_val: str | None, *env_names: str, default: str = "") -> str:
        if cli_val:
            return cli_val.strip()
        for name in env_names:
            val = os.environ.get(name) or dotenv.get(name)
            if val and val.strip():
                return val.strip()
        return default

    url = get_value(args.url, "SUPABASE_URL").rstrip("/")
    key = get_value(args.key, "SUPABASE_SECRET_KEY", "SUPABASE_SERVICE_ROLE_KEY")
    bucket = get_value(args.bucket, "SUPABASE_BUCKET", default=DEFAULT_BUCKET)

    if not url:
        raise SystemExit(
            "Error: falta SUPABASE_URL. Defínelo en .env.local, variable de entorno o con --url."
        )
    if not key:
        raise SystemExit(
            "Error: falta SUPABASE_SECRET_KEY (o SUPABASE_SERVICE_ROLE_KEY). "
            "Defínelo en .env.local, variable de entorno o con --key."
        )
    if not url.lower().startswith("https://"):
        raise ValueError("SUPABASE_URL debe utilizar exclusivamente el protocolo HTTPS.")
    return url, key, bucket


def guess_content_type(path: Path) -> str:
    ext = path.suffix.lower()
    if ext in MIME_OVERRIDES:
        return MIME_OVERRIDES[ext]
    guessed, _ = mimetypes.guess_type(str(path))
    return guessed or "application/octet-stream"


def _ensure_safe_object_path(base_dir: Path, path: Path) -> str:
    resolved_base = base_dir.resolve()
    resolved_path = path.resolve()
    rel = resolved_path.relative_to(resolved_base).as_posix()
    if rel.startswith("/") or "\\" in rel or ".." in rel.split("/"):
        raise ValueError(f"Ruta de objeto insegura bloqueada: {rel}")
    return rel


def collect_items(
    project_root: Path,
    local_media_dir: Path,
    include_audio: bool,
    include_covers: bool,
    include_catalog: bool,
) -> list[UploadItem]:
    items: list[UploadItem] = []

    if include_audio:
        audio_dir = local_media_dir / "audio"
        if audio_dir.is_dir():
            for path in sorted(audio_dir.rglob("*")):
                if path.is_file() and not path.is_symlink():
                    rel = _ensure_safe_object_path(local_media_dir, path)
                    items.append(
                        UploadItem(
                            local_path=path,
                            object_path=rel,
                            content_type=guess_content_type(path),
                            cache_control=MEDIA_CACHE_CONTROL,
                            size_bytes=path.stat().st_size,
                        )
                    )

    if include_covers:
        covers_dir = local_media_dir / "covers"
        if covers_dir.is_dir():
            for path in sorted(covers_dir.rglob("*")):
                if path.is_file() and not path.is_symlink():
                    rel = _ensure_safe_object_path(local_media_dir, path)
                    items.append(
                        UploadItem(
                            local_path=path,
                            object_path=rel,
                            content_type=guess_content_type(path),
                            cache_control=MEDIA_CACHE_CONTROL,
                            size_bytes=path.stat().st_size,
                        )
                    )

    if include_catalog:
        catalog_path = project_root / "catalog-template" / "catalogo.json"
        if catalog_path.is_file():
            items.append(
                UploadItem(
                    local_path=catalog_path,
                    object_path="catalogo.json",
                    content_type=MIME_OVERRIDES[".json"],
                    cache_control=CATALOG_CACHE_CONTROL,
                    size_bytes=catalog_path.stat().st_size,
                )
            )

    return items


def build_auth_headers(api_key: str) -> dict[str, str]:
    headers = {
        "apikey": api_key,
        "User-Agent": "ArixuMusic-Uploader/1.0",
    }
    # Las claves modernas sb_secret_... son opacas y no deben enviarse como Bearer JWT;
    # las claves legacy service_role (JWT que empiezan por eyJ) sí se envían en Authorization.
    if not api_key.startswith("sb_secret_"):
        headers["Authorization"] = f"Bearer {api_key}"
    return headers


def upload_one(
    base_url: str,
    bucket: str,
    api_key: str,
    item: UploadItem,
    max_retries: int = 3,
    timeout: int = 120,
) -> tuple[UploadItem, bool, str]:
    encoded_path = urllib.parse.quote(item.object_path, safe="/")
    endpoint = f"{base_url}/storage/v1/object/{urllib.parse.quote(bucket, safe='')}/{encoded_path}"
    payload = item.local_path.read_bytes()

    headers = build_auth_headers(api_key)
    headers.update(
        {
            "Content-Type": item.content_type,
            "x-upsert": "true",
            "cache-control": item.cache_control,
        }
    )

    last_error = ""
    for attempt in range(1, max_retries + 1):
        req = urllib.request.Request(endpoint, data=payload, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                status = resp.getcode()
                if 200 <= status < 300:
                    return item, True, f"HTTP {status}"
                last_error = f"HTTP {status}"
        except urllib.error.HTTPError as exc:
            body = exc.read().decode("utf-8", errors="replace")[:300]
            last_error = f"HTTP {exc.code}: {body}"
            # Reintentar solo errores transitorios
            if exc.code not in (408, 429, 500, 502, 503, 504):
                break
        except Exception as exc:  # noqa: BLE001
            last_error = str(exc)

        if attempt < max_retries:
            time.sleep(1.5 * attempt)

    return item, False, last_error


def verify_public_url(url: str, test_range: bool = False) -> tuple[bool, str]:
    headers = {"User-Agent": "ArixuMusic-Verifier/1.0"}
    if test_range:
        headers["Range"] = "bytes=0-1023"
    req = urllib.request.Request(url, headers=headers, method="GET" if test_range else "HEAD")
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            status = resp.getcode()
            ctype = resp.headers.get("Content-Type", "")
            accept_ranges = resp.headers.get("Accept-Ranges", "")
            content_range = resp.headers.get("Content-Range", "")
            detail = f"HTTP {status} | Content-Type={ctype}"
            if accept_ranges:
                detail += f" | Accept-Ranges={accept_ranges}"
            if content_range:
                detail += f" | Content-Range={content_range}"
            return (200 <= status < 300), detail
    except Exception as exc:  # noqa: BLE001
        return False, str(exc)


def build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Sube local-media/ (audio y portadas) a Supabase Storage."
    )
    parser.add_argument("--url", default=None, help="Supabase Project URL (https://xxx.supabase.co).")
    parser.add_argument("--key", default=None, help="Supabase secret key (sb_secret_... o service_role).")
    parser.add_argument("--bucket", default=None, help=f"Nombre del bucket (por defecto: {DEFAULT_BUCKET}).")
    parser.add_argument("--no-audio", action="store_true", help="Omitir carpeta audio/.")
    parser.add_argument("--no-covers", action="store_true", help="Omitir carpeta covers/.")
    parser.add_argument(
        "--include-catalog",
        action="store_true",
        help="Subir también local-media/catalogo.json a la raíz del bucket.",
    )
    parser.add_argument("--workers", type=int, default=4, help="Subidas en paralelo (por defecto: 4).")
    parser.add_argument("--dry-run", action="store_true", help="Mostrar archivos a subir sin subirlos.")
    return parser


def main() -> int:
    args = build_arg_parser().parse_args()
    project_root = Path(__file__).resolve().parent.parent
    local_media_dir = project_root / "local-media"

    if not local_media_dir.is_dir():
        print(f"Error: no existe {local_media_dir}. Ejecuta primero scripts/sync_musica_arixu.py.", file=sys.stderr)
        return 1

    items = collect_items(
        project_root=project_root,
        local_media_dir=local_media_dir,
        include_audio=not args.no_audio,
        include_covers=not args.no_covers,
        include_catalog=args.include_catalog,
    )
    if not items:
        print("No se encontraron archivos para subir.", file=sys.stderr)
        return 1

    total_mb = sum(i.size_bytes for i in items) / (1024 * 1024)
    print(f"Archivos preparados: {len(items)} ({total_mb:.2f} MB)")

    if args.dry_run:
        for item in items:
            print(f"  [DRY-RUN] {item.object_path} ({item.content_type}, {item.size_bytes} B)")
        return 0

    base_url, api_key, bucket = resolve_config(args, project_root)
    public_base = f"{base_url}/storage/v1/object/public/{bucket}"
    print(f"Destino: {public_base}")

    ok_count = 0
    failed: list[tuple[UploadItem, str]] = []
    start = time.time()

    with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, args.workers)) as pool:
        futures = [
            pool.submit(upload_one, base_url, bucket, api_key, item)
            for item in items
        ]
        for idx, future in enumerate(concurrent.futures.as_completed(futures), start=1):
            item, ok, info = future.result()
            size_mb = item.size_bytes / (1024 * 1024)
            if ok:
                ok_count += 1
                print(f"  [{idx}/{len(items)}] OK   {item.object_path} ({size_mb:.2f} MB)")
            else:
                failed.append((item, info))
                print(f"  [{idx}/{len(items)}] FAIL {item.object_path} -> {info}", file=sys.stderr)

    elapsed = time.time() - start
    print(f"\nResultado: {ok_count}/{len(items)} subidos en {elapsed:.1f}s (fallidos: {len(failed)})")

    if failed:
        print("\nArchivos con error:", file=sys.stderr)
        for item, info in failed:
            print(f"  - {item.object_path}: {info}", file=sys.stderr)
        return 1

    # Verificación rápida de un audio (con Range) y una portada
    sample_audio = next((i for i in items if i.object_path.startswith("audio/")), None)
    sample_cover = next((i for i in items if i.object_path.startswith("covers/")), None)
    print("\nVerificación pública:")
    if sample_audio:
        url = f"{public_base}/{urllib.parse.quote(sample_audio.object_path, safe='/')}"
        ok, detail = verify_public_url(url, test_range=True)
        print(f"  Audio ({'OK' if ok else 'ERROR'}): {url}\n    {detail}")
    if sample_cover:
        url = f"{public_base}/{urllib.parse.quote(sample_cover.object_path, safe='/')}"
        ok, detail = verify_public_url(url, test_range=False)
        print(f"  Cover ({'OK' if ok else 'ERROR'}): {url}\n    {detail}")

    return 0


if __name__ == "__main__":
    sys.exit(main())
