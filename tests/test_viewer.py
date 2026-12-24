import struct
import subprocess
import tempfile
import unittest
import zlib
from pathlib import Path
from unittest.mock import patch

from tools.viewer import build


class ResourceTests(unittest.TestCase):
    def test_compressed_qt_resource(self):
        value = b"synthetic"
        packed = struct.pack(">I", len(value)) + zlib.compress(value)
        name = b"\x00\x01" + bytes(4) + b"\x00x"
        tree = struct.pack(">IHII", 0, 2, 1, 1) + struct.pack(">IHII", 0, 1, 0, 0)
        data = struct.pack(">I", len(packed)) + packed
        blob = b"qres" + struct.pack(">4I", 1, 20, 48, 48 + len(data)) + tree + data + name
        self.assertEqual(list(build.guides(blob)), [("/x", value)])
        with self.assertRaises(ValueError):
            list(build.guides(b"bad!" + blob[4:]))

    def test_reflow_never_imports_scripts(self):
        page = build.Page("/en/topic.html", {"/icon.png": "local.png"})
        page.feed('<head><title>ignore</title></head><script>hidden</script><p>A &amp; B</p>'
                  '<img src="https://invalid.example/icon.png"><a href="other.html">'
                  '<img src="../icon.png" onerror="ignored"></a><div src="part.html"></div>')
        self.assertEqual(page.parts, ["A & B", ["local.png", "/en/other.html"]])
        self.assertEqual(page.children, ["/en/part.html"])

    def test_texture_and_png_crc(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root/"work").mkdir()
            subprocess.run(["gcc", "-shared", "-fPIC", "tools/viewer/texture.c",
                            "-o", str(root/"work/texture.so")], check=True)
            with patch.object(build, "ROOT", root):
                decoder = build.decoder()
            blob = b"30\x04\x01" + bytes(24) + struct.pack(">HH",4,4) + bytes(4) + b"\xfe\xff\xff\xff"
            png = build.texture_preview(blob, decoder)
            self.assertEqual(list(build.embedded_pngs(b"prefix"+png)), [png])
            self.assertEqual(list(build.embedded_pngs(png[:-1]+b"x")), [])
            self.assertEqual(zlib.decompress(png[41:]), (b"\x00"+b"\xff"*16)*4)
            with self.assertRaises(ValueError):
                build.texture_preview(blob[:-1],decoder)
