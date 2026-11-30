#!/usr/bin/env python3
"""
T.A.R.M.S. Asset Inventory Generator
Scans all drawable*, mipmap*, layout*, anim*, font*, values*, xml* resource folders
plus root /assets branding assets, extracts metadata (dimensions, format, byte size,
DPI qualifier, XML resource type, and usage references across app/src/), and writes
docs/ui-redesign/ASSET-INVENTORY.md.
"""

from __future__ import annotations

import os
import re
import struct
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path
from typing import Optional

ROOT = Path(__file__).resolve().parent.parent
RES_DIR = ROOT / "app" / "src" / "main" / "res"
ASSETS_DIR = ROOT / "assets"
SRC_SCAN_DIR = ROOT / "app" / "src"
OUTPUT_MD = ROOT / "docs" / "ui-redesign" / "ASSET-INVENTORY.md"


def parse_png_dimensions(path: Path) -> Optional[str]:
    try:
        with path.open("rb") as f:
            header = f.read(24)
        if header[:8] == b"\x89PNG\r\n\x1a\n" and header[12:16] == b"IHDR":
            w, h = struct.unpack(">II", header[16:24])
            return f"{w}x{h} px"
    except OSError:
        return None
    return None


def parse_webp_dimensions(path: Path) -> Optional[str]:
    try:
        with path.open("rb") as f:
            data = f.read(30)
        if data[:4] != b"RIFF" or data[8:12] != b"WEBP":
            return None
        chunk = data[12:16]
        if chunk == b"VP8X" and len(data) >= 30:
            w = 1 + int.from_bytes(data[24:27], "little")
            h = 1 + int.from_bytes(data[27:30], "little")
            return f"{w}x{h} px"
        if chunk == b"VP8 " and len(data) >= 30:
            w = int.from_bytes(data[26:28], "little") & 0x3FFF
            h = int.from_bytes(data[28:30], "little") & 0x3FFF
            return f"{w}x{h} px"
        if chunk == b"VP8L" and len(data) >= 25:
            b0, b1, b2, b3 = data[21], data[22], data[23], data[24]
            w = 1 + (b0 | ((b1 & 0x3F) << 8))
            h = 1 + (((b1 >> 6) | (b2 << 2) | ((b3 & 0x0F) << 10)))
            return f"{w}x{h} px"
    except OSError:
        return None
    return None


def parse_xml_metadata(path: Path) -> tuple[str, str]:
    try:
        tree = ET.parse(path)
        root = tree.getroot()
        tag = root.tag.split("}")[-1]
        android_ns = "{http://schemas.android.com/apk/res/android}"
        if tag == "vector":
            w = root.attrib.get(f"{android_ns}width", "?")
            h = root.attrib.get(f"{android_ns}height", "?")
            vw = root.attrib.get(f"{android_ns}viewportWidth", "?")
            vh = root.attrib.get(f"{android_ns}viewportHeight", "?")
            return "VectorDrawable XML", f"{w} x {h} (vp {vw}x{vh})"
        if tag == "adaptive-icon":
            return "Adaptive Icon XML", "108x108dp adaptive"
        if tag == "set":
            return "View Animation XML", "Tween/Scale set"
        return f"Android {tag} XML", "N/A"
    except Exception:
        return "XML", "Unparsed"


def parse_svg_dimensions(path: Path) -> str:
    try:
        text = path.read_text(encoding="utf-8", errors="ignore")[:2048]
        w_m = re.search(r'\bwidth=["\']([^"\']+)["\']', text)
        h_m = re.search(r'\bheight=["\']([^"\']+)["\']', text)
        if w_m and h_m:
            return f"{w_m.group(1)}x{h_m.group(1)}"
        vb_m = re.search(r'\bviewBox=["\']([^"\']+)["\']', text)
        if vb_m:
            return f"viewBox({vb_m.group(1)})"
    except OSError:
        pass
    return "Vector SVG"


def load_source_corpus() -> str:
    chunks: list[str] = []
    for ext in ("*.kt", "*.java", "*.xml"):
        for p in SRC_SCAN_DIR.rglob(ext):
            try:
                chunks.append(p.read_text(encoding="utf-8", errors="ignore"))
            except OSError:
                pass
    return "\n".join(chunks)


def infer_usage(category: str, file_path: Path, corpus: str) -> str:
    stem = file_path.stem
    if category.startswith("mipmap"):
        res_ref = f"@mipmap/{stem}"
        r_ref = f"R.mipmap.{stem}"
    elif category.startswith("drawable"):
        res_ref = f"@drawable/{stem}"
        r_ref = f"R.drawable.{stem}"
    elif category.startswith("anim"):
        res_ref = f"@anim/{stem}"
        r_ref = f"R.anim.{stem}"
    elif category.startswith("font"):
        res_ref = f"@font/{stem}"
        r_ref = f"R.font.{stem}"
    elif category.startswith("layout"):
        res_ref = f"@layout/{stem}"
        r_ref = f"R.layout.{stem}"
    elif category.startswith("xml"):
        res_ref = f"@xml/{stem}"
        r_ref = f"R.xml.{stem}"
    elif category.startswith("values"):
        return "Active Android resource values"
    else:
        return "Repository branding / README source asset"

    refs = corpus.count(res_ref) + corpus.count(r_ref)
    if refs > 0:
        return f"Active ({refs} references)"
    return "Unused / Review"


def format_size(num_bytes: int) -> str:
    if num_bytes >= 1024 * 1024:
        return f"{num_bytes:,} B ({num_bytes / (1024 * 1024):.2f} MiB)"
    if num_bytes >= 1024:
        return f"{num_bytes:,} B ({num_bytes / 1024:.1f} KiB)"
    return f"{num_bytes:,} B"


def inspect_file(path: Path, folder_name: str, corpus: str) -> dict[str, str]:
    size = path.stat().st_size
    ext = path.suffix.lower()
    if ext == ".png":
        fmt = "PNG"
        dims = parse_png_dimensions(path) or "Unknown"
    elif ext == ".webp":
        fmt = "WebP"
        dims = parse_webp_dimensions(path) or "Unknown"
    elif ext == ".svg":
        fmt = "SVG"
        dims = parse_svg_dimensions(path)
    elif ext == ".ttf":
        fmt = "TrueType Font"
        dims = "Scalable TTF"
    elif ext == ".ico":
        fmt = "ICO"
        dims = "Multi-icon"
    elif ext == ".xml":
        fmt, dims = parse_xml_metadata(path)
    else:
        fmt = ext.lstrip(".").upper() or "FILE"
        dims = "N/A"

    qualifier = folder_name.split("-", 1)[1] if "-" in folder_name else "default"
    rel = path.relative_to(ROOT).as_posix()
    usage = infer_usage(folder_name, path, corpus)
    return {
        "path": rel,
        "folder": folder_name,
        "qualifier": qualifier,
        "format": fmt,
        "dimensions": dims,
        "size": format_size(size),
        "bytes": str(size),
        "usage": usage,
    }


def main() -> None:
    corpus = load_source_corpus()

    target_prefixes = ("drawable", "mipmap", "layout", "anim", "font", "xml", "values")
    res_entries: list[dict[str, str]] = []
    layout_folders_found: list[str] = []

    if RES_DIR.exists():
        for subdir in sorted(p for p in RES_DIR.iterdir() if p.is_dir()):
            name = subdir.name
            if name.startswith("layout"):
                layout_folders_found.append(name)
            if name.startswith(target_prefixes):
                for file_path in sorted(p for p in subdir.rglob("*") if p.is_file()):
                    res_entries.append(inspect_file(file_path, name, corpus))

    asset_entries: list[dict[str, str]] = []
    if ASSETS_DIR.exists():
        for file_path in sorted(p for p in ASSETS_DIR.rglob("*") if p.is_file()):
            asset_entries.append(inspect_file(file_path, "assets", corpus))

    total_res_bytes = sum(int(e["bytes"]) for e in res_entries)
    drawable_count = sum(1 for e in res_entries if e["folder"].startswith("drawable"))
    mipmap_count = sum(1 for e in res_entries if e["folder"].startswith("mipmap"))
    layout_count = sum(1 for e in res_entries if e["folder"].startswith("layout"))
    anim_count = sum(1 for e in res_entries if e["folder"].startswith("anim"))

    lines: list[str] = [
        "# T.A.R.M.S. Automated Asset Inventory",
        "",
        f"**Generated by:** `scripts/generate_asset_inventory.py`  ",
        f"**Generated At (UTC):** {datetime.now(timezone.utc).strftime('%Y-%m-%d %H:%M:%S UTC')}  ",
        "**Package:** `com.tarms.app` | **Founder & Builder:** Shajeduzzaman Enan",
        "",
        "## 1. Scan Summary",
        "",
        f"- **Android `res/` Drawable Files Scanned:** {drawable_count}",
        f"- **Android `res/` Mipmap Files Scanned:** {mipmap_count}",
        f"- **Android `res/` Layout Folders / Files Scanned:** {len(layout_folders_found)} folders, {layout_count} XML layouts (100% Jetpack Compose UI)",
        f"- **Android `res/` Animation XML Files Scanned:** {anim_count}",
        f"- **Total Scanned Android `res/` Files:** {len(res_entries)} ({format_size(total_res_bytes)})",
        f"- **Repository `/assets/` Files Scanned:** {len(asset_entries)}",
        "",
        "## 2. Android `app/src/main/res/` Baseline (`drawable*`, `mipmap*`, `layout*`, `anim*`, `font*`, `xml*`, `values*`)",
        "",
        "| Exact File Path | Folder | Qualifier | Format | Dimensions / Viewport | Size | Usage Status |",
        "| :--- | :--- | :--- | :--- | :--- | :--- | :--- |",
    ]

    for e in res_entries:
        lines.append(
            f"| `{e['path']}` | `{e['folder']}` | `{e['qualifier']}` | {e['format']} | {e['dimensions']} | {e['size']} | {e['usage']} |"
        )

    lines.extend([
        "",
        "## 3. Repository Branding Source Assets (`/assets/`)",
        "",
        "| Exact File Path | Format | Dimensions | Size | Notes |",
        "| :--- | :--- | :--- | :--- | :--- |",
    ])

    for e in asset_entries:
        lines.append(
            f"| `{e['path']}` | {e['format']} | {e['dimensions']} | {e['size']} | {e['usage']} |"
        )

    OUTPUT_MD.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_MD.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Wrote {OUTPUT_MD.relative_to(ROOT)} ({len(res_entries)} res files, {len(asset_entries)} repo assets)")


if __name__ == "__main__":
    main()
