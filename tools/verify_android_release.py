"""Inspect packaged ELF alignment, ZIP alignment and 64-bit ABI counterparts."""
from __future__ import annotations

import argparse
import json
import struct
import zipfile
from pathlib import Path


def audit(path: Path) -> dict:
    result = {"file": str(path.resolve()), "native_libraries": [], "errors": []}
    with zipfile.ZipFile(path) as archive, path.open("rb") as raw:
        names = set(archive.namelist())
        for entry in archive.infolist():
            if not entry.filename.endswith(".so") or "/lib/" not in "/" + entry.filename:
                continue
            data = archive.read(entry)
            if data[:4] != b"\x7fELF":
                result["errors"].append(f"Not an ELF: {entry.filename}")
                continue
            is64 = data[4] == 2
            endian = "<" if data[5] == 1 else ">"
            phoff = struct.unpack_from(endian + ("Q" if is64 else "I"), data, 32 if is64 else 28)[0]
            phsize, phcount = struct.unpack_from(endian + "HH", data, 54 if is64 else 42)
            alignments = []
            for index in range(phcount):
                segment = struct.unpack_from(endian + ("IIQQQQQQ" if is64 else "IIIIIIII"), data, phoff + index * phsize)
                if segment[0] == 1:
                    alignments.append(segment[-1])
            elf_ok = bool(alignments) and (not is64 or min(alignments) >= 16384)
            raw.seek(entry.header_offset + 26)
            name_size, extra_size = struct.unpack("<HH", raw.read(4))
            offset = entry.header_offset + 30 + name_size + extra_size
            zip_ok = path.suffix != ".apk" or entry.compress_type != zipfile.ZIP_STORED or offset % 16384 == 0
            result["native_libraries"].append({
                "name": entry.filename, "bits": 64 if is64 else 32,
                "load_segment_alignments": alignments, "elf_16k_ok": elf_ok,
                "zip_16k_ok": zip_ok, "zip_data_offset": offset,
            })
            if not elf_ok or not zip_ok:
                result["errors"].append(f"Alignment failure: {entry.filename}")
            for source, target in (("/armeabi-v7a/", "/arm64-v8a/"), ("/x86/", "/x86_64/")):
                normalized = "/" + entry.filename
                if source in normalized and normalized.replace(source, target).lstrip("/") not in names:
                    result["errors"].append(f"Missing 64-bit counterpart: {entry.filename}")
    result["ok"] = not result["errors"]
    return result


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("files", nargs="+", type=Path)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    results = [audit(path) for path in args.files]
    text = json.dumps(results, ensure_ascii=False, indent=2)
    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(text + "\n", encoding="utf-8")
    for result in results:
        print(f"{result['file']}: {len(result['native_libraries'])} libraries, ok={result['ok']}")
        for error in result["errors"]:
            print(error)
    return 0 if all(result["ok"] for result in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
