"""Private cross-build name comparison and direct PowerPC branch evidence."""
from collections import Counter
import json
from pathlib import Path
import sqlite3
import struct
import sys


def target(pc, word):
    if word & 0xfc000003 != 0x48000001:
        return None
    delta = word & 0x03fffffc
    return pc + (delta ^ 0x02000000) - 0x02000000


def compare(db, folder, branch, table, binary):
    original = Counter(name for name, in db.execute(
        "SELECT raw FROM symbols WHERE member LIKE ? AND kind='T'", ("%/" + table + ".gz",)))
    rows = []
    for line in (folder / (branch + table)).read_bytes().splitlines():
        addr, kind, name = line.split()
        if kind == b"T":
            rows.append((int(addr, 16), name.decode()))
    names = Counter(name for _, name in rows)
    common = {n for n in names if names[n] == original[n] == 1}
    image = (folder / binary).read_bytes()
    base = min(addr for addr, _ in rows)
    labels = {a: n for a, n in rows if a % 4 == 0 and base <= a < base + len(image)}
    calls = {}
    references = {}
    starts = sorted(labels)
    for start, end in zip(starts, starts[1:]):
        if end - start > 65536:
            continue
        high = {}
        for pc in range(start, end, 4):
            word = struct.unpack_from(">I", image, pc - base)[0]
            dst = target(pc, word)
            if word & 0xfc1f0000 == 0x3c000000:
                high[word >> 21 & 31] = (pc, (word & 65535) << 16)
            reg = word >> 16 & 31
            if word >> 26 == 14 and reg in high:
                pos, upper = high[reg]
                ref = upper + ((word & 65535) ^ 32768) - 32768
                if pc - pos <= 96 and ref in labels:
                    references.setdefault(labels[start], []).append(labels[ref])
            if dst in labels:
                calls.setdefault(labels[start], []).append(labels[dst])
    report = {"candidate_base": base, "unique_shared": sorted(common), "calls": calls, "possible_refs": references}
    (folder / (branch + table + ".json")).write_text(json.dumps(report))
    return len(rows), len(common), len(labels), len(calls)


if __name__ == "__main__":
    folder = Path(sys.argv[1]).resolve()
    root = Path(__file__).resolve().parents[1] / "private"
    if folder.parent != root:
        raise ValueError("use a private reference directory")
    db = sqlite3.connect((root / "symbols.sqlite").as_uri() + "?mode=ro", uri=True)
    for branch in ("AUDIO_BT", "AUDIO_BT_256", "NAV"):
        for table, binary in (("abs_symbols_base.txt", branch + "0"),
                              ("abs_symbols.txt", branch + "1"),
                              ("symbols_bsp.txt", "BSP256" if branch.endswith("256") else "BSP512")):
            print(branch, table, compare(db, folder, branch, table, binary))
