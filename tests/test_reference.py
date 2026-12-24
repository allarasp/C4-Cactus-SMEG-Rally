import json
from pathlib import Path
import tempfile
import unittest
import zipfile
import zlib

from tools.compare_maps import target
from tools.reference import inventory, streams
from tools.verify_backup import snapshot, verify


class ReferenceTests(unittest.TestCase):
    def test_streams(self):
        blob = bytes(2049) + zlib.compress(b"one") + b"pad" + zlib.compress(b"two")
        self.assertEqual(list(streams(blob)), [b"one", b"two"])
        with self.assertRaises(ValueError):
            list(streams(blob[:-1]))

    def test_inventory(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "sample.zip"
            with zipfile.ZipFile(path, "w") as z:
                z.writestr("SMEG_PLUS_UPG/upgrade.out", b"fixture")
                z.writestr("SMEG_PLUS_UPG/upgrade.out.inf", b"HEADER_CRC32: 9\nCRC32: 1")
                z.writestr("SMEG_PLUS_UPG/../unsafe", b"ignored")
            dest = path.parent / "result"
            inventory(path, dest)
            self.assertEqual((dest / "upgrade.out").read_bytes(), b"fixture")
            checks = json.loads((dest / "report.json").read_text())["crc32_checks"]
            self.assertEqual(checks, {"upgrade.out.inf": False})
            self.assertFalse((path.parent / "unsafe").exists())

    def test_relative_branch(self):
        self.assertEqual(target(16, 0x4bfffffd), 12)
        self.assertEqual(target(16, 0x48000009), 24)
        self.assertIsNone(target(16, 0x4800000b))

    def test_capture_changes(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp) / "capture"
            folder.mkdir()
            manifest = Path(tmp) / "baseline"
            with self.assertRaises(ValueError):
                snapshot(folder)
            for name in ("a", "b"):
                (folder / name).write_bytes(b"fixture")
            manifest.write_text(json.dumps(snapshot(folder)))
            self.assertFalse(any(verify(folder, manifest).values()))
            (folder / "a").write_bytes(b"changed")
            (folder / "b").rename(folder / "c")
            self.assertEqual(verify(folder, manifest), {"missing": 1, "extra": 1, "changed": 1})
            (folder / "link").symlink_to(manifest)
            with self.assertRaises(ValueError):
                snapshot(folder)
