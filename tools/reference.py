"""Inventory trusted SMEG reference ZIPs in private storage without running payloads."""
import gzip
import hashlib
import io
import json
from pathlib import Path
import re
import sys
import tarfile
import zipfile
import zlib

ROOT = "SMEG_PLUS_UPG/"
LIMIT = 128 << 20


def streams(data):
    offset = 2049
    for _ in range(2):
        decoder = zlib.decompressobj()
        image = decoder.decompress(data[offset:], LIMIT)
        if not decoder.eof:
            raise ValueError("incomplete or oversized image")
        yield image
        offset = data.find(b"\x78\x9c", len(data) - len(decoder.unused_data))
        if offset < 0:
            break


def inventory(path, dest):
    with path.open("rb") as f:
        digest = hashlib.file_digest(f, "sha256").hexdigest()
    dest.mkdir(mode=0o700)
    report = {"sha256": digest, "files": {}, "images": {}, "metadata": {}}

    def save(name, value):
        with (dest / name).open("xb") as f:
            f.write(value)
        report["images"][name] = [len(value), hashlib.sha256(value).hexdigest()]

    report["crc32_checks"] = {}
    with zipfile.ZipFile(path) as z:
        if len(set(z.namelist())) != len(z.filelist) or z.testzip():
            raise ValueError("duplicate or damaged ZIP member")
        for a in z.filelist:
            n = a.filename.removeprefix(ROOT)
            report["files"][a.filename] = [a.file_size, a.CRC]
            if a.file_size > LIMIT or not a.filename.startswith(ROOT):
                continue
            if n.endswith(".inf") and a.filename[:-4] in z.NameToInfo:
                match = re.search(rb"(?m)^CRC32:[ \t]*(-?\d+)", z.read(a))
                if match:
                    expected = int(match[1]) & 0xffffffff
                    report["crc32_checks"][n] = expected == z.getinfo(a.filename[:-4]).CRC
            if n.endswith(("smeg.inf", "media.inf", "upgrade.out.inf")):
                report["metadata"][n] = z.read(a).decode("ascii")
            if n in ("upgrade.out", "upgrade_256.out", "upgrade_lib.out", "UpgPlugin.out",
                     "NAV/DB_DWNL/db_dwnl_gl.out"):
                save(Path(n).name, z.read(a))
            for size in ("256", "512"):
                if n == f"BSP/SMEG_PLUS_{size}/vxWorks.bin":
                    save("BSP" + size, z.read(a))
            for branch in ("AUDIO_BT", "AUDIO_BT_256", "NAV"):
                if n == branch + "/AppBin/f_BigQuick.bin":
                    for i, image in enumerate(streams(z.read(a))):
                        save(branch + str(i), image)
                if n in (branch + "/system.bin", branch + "/system_data.bin"):
                    with tarfile.open(fileobj=io.BytesIO(z.read(a)), mode="r:gz") as t:
                        for item in t:
                            if not item.isfile() or item.size > LIMIT:
                                continue
                            key = item.name
                            report["files"][n + "/" + key] = [item.size]
                            if key == "Application/CCOD/libcheatcode_SPYSTORE.out":
                                save(branch + ".out", t.extractfile(item).read())
                            if key.startswith("Application/PKG/") and key.endswith(".txt.gz"):
                                with gzip.GzipFile(fileobj=t.extractfile(item)) as f:
                                    value = f.read(LIMIT + 1)
                                if len(value) > LIMIT:
                                    raise ValueError("oversized map")
                                save(branch + Path(key).stem, value)
    (dest / "report.json").write_text(json.dumps(report, indent=2))
    return digest


if __name__ == "__main__":
    path = Path(sys.argv[1]).resolve()
    print(inventory(path, Path(__file__).resolve().parents[1] / "private" / (path.stem + "-review")))
