import gzip
from pathlib import Path
import sqlite3
import tempfile
import unittest
import zipfile

from tools.index_symbols import build


class IndexTests(unittest.TestCase):
    def test_import_and_failed_rebuild(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "fixture.zip"
            out = Path(tmp) / "test.sqlite"
            with zipfile.ZipFile(path, "w") as archive:
                for table in ("abs_symbols", "symbols_bsp"):
                    archive.writestr(f"SPY/test/{table}.txt.gz", gzip.compress(
                        b"00000010 T _Z3rpmv\r\n00000010 D rpm\n"))
                archive.writestr("SPY/../abs_symbols.txt.gz", b"ignored")
            summary = build(path, out)
            self.assertEqual(summary["rows"], 4)
            self.assertEqual(summary["counts"]["telemetry"], 2)
            self.assertNotIn("rpm", str(summary))
            with zipfile.ZipFile(path, "w") as archive:
                archive.writestr("SPY/test/abs_symbols.txt.gz", gzip.compress(b"bad"))
            with self.assertRaises(ValueError):
                build(path, out)
            con = sqlite3.connect(out)
            self.addCleanup(con.close)
            self.assertEqual(con.execute(
                "SELECT count(distinct member) FROM symbols WHERE display='rpm()' AND address=16"
            ).fetchone(), (2,))
