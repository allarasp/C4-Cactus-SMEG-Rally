import gzip
from pathlib import Path
import tempfile
import unittest
import zipfile
from tools.inspect_spystore import inspect

class InspectTests(unittest.TestCase):
    def test_synthetic_archive(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "sample.zip"
            with zipfile.ZipFile(path, "w") as archive:
                archive.writestr("SPY/capture/abs_symbols_base.txt.gz", gzip.compress(b"1000 T a\n2000 T b\n"))
                archive.writestr("SPY/capture/log_error.txt", "private text")
                archive.writestr("SPY/capture/TAR/test.tar.gz", b"fixture")
                archive.writestr("SPY/capture/traces.bin", b"fixture")
            result = inspect(path)
            self.assertEqual(result["symbol_lines"], 2)
            self.assertEqual(result["log_files"], 1)
            self.assertEqual(result["diagnostic_tars"], 1)
            self.assertEqual(result["traces_files"], 1)
            self.assertFalse(result["complete_backup"])
            self.assertNotIn("private text", str(result))
    def test_non_spy_archive(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "sample.zip"
            with zipfile.ZipFile(path, "w") as archive:
                archive.writestr("EFI/boot", b"fixture")
            self.assertEqual(inspect(path)["spy_files"], 0)

if __name__ == "__main__":
    unittest.main()
