#!/usr/bin/env python3
"""Read-only local ZIP inspection; no extraction, symbol text, or log contents emitted."""
import argparse
import gzip
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import zipfile

KNOWN = {"abs_symbols.txt.gz", "abs_symbols_base.txt.gz",
         "abs_symbols_light.txt.gz", "symbols_bsp.txt.gz"}
MAX_COMPRESSED = 16 * 1024 * 1024
MAX_DECOMPRESSED = 64 * 1024 * 1024

def inspect(path, on_table=None):
    digest = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    result = {"sha256": digest.hexdigest(), "symbol_files": [],
              "diagnostic_tars": 0, "log_files": 0, "traces_files": 0}
    folders = 0
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            parts = PurePosixPath(info.filename).parts
            if len(parts) < 3 or parts[0] != "SPY" or ".." in parts or info.is_dir():
                continue
            folders += 1
            base = parts[-1]
            if base in KNOWN:
                if info.file_size > MAX_COMPRESSED:
                    raise ValueError(f"{base}: compressed input limit exceeded")
                with archive.open(info) as raw:
                    content = raw.read(MAX_COMPRESSED + 1)
                if len(content) > MAX_COMPRESSED:
                    raise ValueError(f"{base}: input limit exceeded")
                with gzip.GzipFile(fileobj=io.BytesIO(content)) as gz:
                    data = gz.read(MAX_DECOMPRESSED + 1)
                if len(data) > MAX_DECOMPRESSED:
                    raise ValueError(f"{base}: decompression limit exceeded")
                if on_table is not None:
                    on_table(info.filename, data)
                result["symbol_files"].append({"name": base, "lines": len(data.splitlines()),
                                                "uncompressed_bytes": len(data)})
            elif base.endswith(".tar.gz"):
                result["diagnostic_tars"] += 1
            elif base in {"reboot.txt", "log_error.txt"}:
                result["log_files"] += 1
            elif base == "traces.bin":
                result["traces_files"] += 1
    result["spy_files"] = folders
    result["symbol_lines"] = sum(x["lines"] for x in result["symbol_files"])
    result["complete_backup"] = False
    return result

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    args = parser.parse_args()
    print(json.dumps(inspect(args.archive), indent=2))

if __name__ == "__main__":
    main()
