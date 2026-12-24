"""Build a private SQLite index. Only aggregate counts go to stdout."""
import collections
import json
import os
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile

from tools.inspect_spystore import inspect

PATTERNS = {
    "ui": r"OSDisplay::|panel|qwidget|qpainter",
    "can": r"(?:^|_)[Cc][Aa][Nn](?:_|[A-Z]|$)|CanBus|CanFrame",
    "dbus": r"d_?bus",
    "diagnostics": r"diag|spy|hwinfo|sysmon",
    "filesystem": r"fs_storage|filesystem|nand|\busb|_usb|xcopy",
    "telemetry": r"speed|coolant|rpm|fluids|consumption|voltage|engine_?speed",
}
RULES = {k: re.compile(v, 0 if k == "can" else re.I) for k, v in PATTERNS.items()}


def demangle(names):
    for start in range(0, len(names), 1000):
        batch = names[start:start + 1000]
        result = subprocess.run(["c++filt", "-n"], check=True, timeout=30,
                                input="\n".join(batch) + "\n", text=True,
                                stdout=subprocess.PIPE)
        yield from result.stdout.splitlines()


def build(path, output):
    counts = collections.Counter()
    seen = set()
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        db = Path(tmp) / "index"
        con = sqlite3.connect(db)
        try:
            con.execute("CREATE TABLE symbols(member TEXT, address INTEGER, kind TEXT, raw TEXT, display TEXT, tags TEXT)")
            con.execute("CREATE TABLE source(sha256 TEXT)")

            def ingest(member, data):
                if member in seen:
                    raise ValueError("duplicate table path")
                seen.add(member)
                rows = []
                for i, line in enumerate(data.splitlines(), 1):
                    match = re.fullmatch(rb"([\da-fA-F]{8})\s+([A-Za-z?])\s+([!-~]{1,4096})", line)
                    if not match:
                        raise ValueError(f"unsupported symbol row {i}")
                    addr, kind, name = match.groups()
                    rows.append((member, int(addr, 16), kind.decode(), name.decode()))
                for row, display in zip(rows, demangle([r[-1] for r in rows]), strict=True):
                    tags = [k for k, regex in RULES.items() if regex.search(display)]
                    con.execute("INSERT INTO symbols VALUES(?,?,?,?,?,?)", (*row, display, " ".join(tags)))
                    if row[2] in "TtWw":
                        counts.update(tags)
                    counts["changed"] += display != row[-1]

            report = inspect(path, ingest)
            if not seen:
                raise ValueError("no SPYSTORE tables")
            con.execute("INSERT INTO source VALUES(?)", (report["sha256"],))
            con.commit()
        finally:
            con.close()
        db.chmod(0o600)
        os.replace(db, output)
    return {"tables": len(seen), "rows": report["symbol_lines"], "counts": dict(counts)}


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[1] / "private"
    print(json.dumps(build(root / "autorun.zip", root / "symbols.sqlite"), indent=2))
