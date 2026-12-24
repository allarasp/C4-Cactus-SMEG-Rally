"""Compare a private capture directory against an independently retained inventory."""
import argparse
import hashlib
import json
from pathlib import Path


def snapshot(folder):
    if not folder.is_dir() or folder.is_symlink():
        raise ValueError("expected a directory")
    records = {}
    for path in sorted(folder.rglob("*")):
        if path.is_symlink():
            raise ValueError("links are unsupported")
        if path.is_dir():
            continue
        if not path.is_file():
            raise ValueError("special file")
        with path.open("rb") as stream:
            digest = hashlib.file_digest(stream, "sha256").hexdigest()
        records[path.relative_to(folder).as_posix()] = [path.stat().st_size, digest]
    if not records or not any(size for size, _ in records.values()):
        raise ValueError("empty capture")
    return records


def verify(folder, manifest):
    expected = json.loads(manifest.read_text())
    actual = snapshot(folder)
    return {"missing": len(expected.keys() - actual.keys()),
            "extra": len(actual.keys() - expected.keys()),
            "changed": sum(expected[k] != actual[k] for k in actual.keys() & expected.keys())}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("folder", type=Path)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--record", action="store_true")
    args = parser.parse_args()
    if args.record:
        root = Path(__file__).resolve().parents[1] / "private"
        if args.manifest.resolve().parent != root or args.manifest.resolve().is_relative_to(args.folder.resolve()):
            parser.error("keep inventory directly under private/ outside capture")
        records = snapshot(args.folder)
        with args.manifest.open("x") as f:
            json.dump(records, f, indent=2)
    else:
        result = verify(args.folder, args.manifest)
        print(result)
        raise SystemExit(int(any(result.values())))
