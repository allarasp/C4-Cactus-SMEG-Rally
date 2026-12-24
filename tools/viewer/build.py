"""Generate a private, static resource catalog from the pinned 5.4.B.R8 ZIP."""
import base64
import collections
import ctypes
import hashlib
from html.parser import HTMLParser
import io
import json
from pathlib import Path
import posixpath
import re
import struct
import tarfile
import zipfile
import zlib

ROOT = Path(__file__).resolve().parents[2]
TARGET = ROOT / "private/viewer"
HASH = "745cc4422d7b5057ad38afd1d09fa1e473f13e705511c493e86b54dc7db32c07"
PNG = b"\x89PNG\r\n\x1a\n"


def chunk(tag, data):
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag+data))


def texture_preview(blob, decode):
    count = blob[3]
    start = 8 + 24*count
    if not count or start > len(blob):
        raise ValueError("Invalid header")
    x, y = struct.unpack_from(">HH", blob, start-4)
    w, h = x//4*4, y//4*4
    if not (0 < w <= 4096 and 0 < h <= 4096 and len(blob)-start == w*h//2):
        raise ValueError("Unexpected texture extent")
    pixels = ctypes.create_string_buffer(w*h*4)
    if not decode(blob[start:], len(blob)-start, w, h, pixels):
        raise ValueError("Preview failed")
    raw = pixels.raw
    lines = b"".join(b"\0"+raw[i:i+4*w] for i in range(0,len(raw),4*w))
    return (PNG + chunk(b"IHDR", struct.pack(">IIBBBBB",w,h,8,6,0,0,0))
            + chunk(b"IDAT",zlib.compress(lines,1)) + chunk(b"IEND",b""))


def decoder():
    fn = ctypes.CDLL(str(ROOT / "work/texture.so")).preview
    fn.argtypes = [ctypes.c_char_p,ctypes.c_size_t,ctypes.c_int,ctypes.c_int,ctypes.c_void_p]
    fn.restype = ctypes.c_int
    return fn


def guides(blob):
    version, tree, data, names = struct.unpack_from(">4I",blob,4)
    if blob[:4] != b"qres" or version != 1:
        raise ValueError("Expected Qt RCC v1")
    seen = set()

    def walk(i, parent):
        if i in seen:
            raise ValueError("Cyclic resource tree")
        seen.add(i)
        name, flags, a, b = struct.unpack_from(">IHII",blob,tree+14*i)
        name += names
        length = struct.unpack_from(">H",blob,name)[0]
        part = blob[name+6:name+6+2*length].decode("utf-16be") if i else ""
        path = posixpath.join(parent, part)
        if flags & 2:
            for j in range(b,b+a):
                yield from walk(j,path)
        else:
            start = data+b
            size = struct.unpack_from(">I",blob,start)[0]
            raw = blob[start+4:start+4+size]
            yield path, zlib.decompress(raw[4:]) if flags & 1 else raw
    yield from walk(0,"/")


class Page(HTMLParser):
    """Retain guide text and local image references only."""
    def __init__(self, path, images):
        super().__init__()
        self.path, self.images = path, images
        self.skip = 0
        self.parts = []
        self.href = None
        self.children = []

    def resolve(self, src):
        return posixpath.normpath(posixpath.join(posixpath.dirname(self.path),src))

    def handle_starttag(self, tag, attrs):
        if tag in ("script","style","head"):
            self.skip += 1
        if self.skip:
            return
        attrs = dict(attrs)
        if tag == "a":
            href = attrs.get("href") or ""
            self.href = self.resolve(href) if href.endswith(".html") else None
        if tag == "div" and (attrs.get("src") or "").endswith(".html"):
            self.children.append(self.resolve(attrs["src"]))
        if tag == "img":
            src = dict(attrs).get("src") or ""
            target = self.resolve(src)
            if target in self.images:
                self.parts.append([self.images[target],self.href])

    def handle_endtag(self, tag):
        if tag == "a":
            self.href = None
        if tag in ("script","style","head"):
            self.skip = max(0,self.skip-1)

    def handle_data(self, text):
        s = " ".join(text.split())
        if not self.skip and s:
            self.parts.append(s)


def embedded_pngs(data):
    for match in re.finditer(re.escape(PNG),data):
        i = match.end()
        while i+12 <= len(data):
            size, tag = struct.unpack_from(">I4s",data,i)
            end = i+12+size
            if end > len(data) or zlib.crc32(data[i+4:end-4]) != int.from_bytes(data[end-4:end],"big"):
                break
            if tag == b"IEND":
                yield data[match.start():end]
                break
            i = end


class Catalog:
    def __init__(self, folder):
        self.folder = folder
        self.rows = []
        self.cache = {}
        self.decode = decoder()

    def asset(self, data, ext):
        key = hashlib.sha256(data).hexdigest()
        if key not in self.cache:
            if ext == "texture":
                data = texture_preview(data,self.decode)
                ext = "png"
            path = f"assets/{key[:2]}/{key}.{ext}"
            dest = self.folder/path
            dest.parent.mkdir(parents=True,exist_ok=True)
            if not dest.exists():
                dest.write_bytes(data)
            self.cache[key] = path
        return self.cache[key]

    def add(self, category, group, title, payload, language=""):
        self.rows.append([category,group,title,payload,language])

    def guide(self, name, data):
        items = dict(guides(data))
        images = {}
        for path, raw in items.items():
            if path.lower().endswith((".png",".gif",".jpg")):
                images[path] = self.asset(raw,path.split(".")[-1].lower())
                self.add("Guide images",name,path,images[path])
        pages = {}
        for path, raw in items.items():
            if not re.match(r"^/[a-z]{2}/.*\.html$",path):
                continue
            page = Page(path,images)
            page.feed(raw.decode("utf8","replace"))
            page.close()
            pages[path] = page
        children = {p for page in pages.values() for p in page.children}
        for path, page in pages.items():
            if path in children:
                continue
            parts = page.parts.copy()
            for child in page.children:
                if child in pages:
                    parts.extend(pages[child].parts)
            if not parts:
                continue
            title = next((p for p in parts if isinstance(p,str)),Path(path).stem)
            if path.endswith("/index.html"):
                title = "Menu · " + Path(path).parent.name
            self.rows.append(["Owner guides",name,title[:100],parts,path[1:3],path])

    def harmony(self, blob):
        if not blob.startswith(b"BIGHARMONY"):
            raise ValueError("Unknown theme container")
        for i in range(blob[2083]):
            theme, block, size, crc = struct.unpack_from(">4I",blob,2284+216*i)
            packed = blob[2048*block:2048*block+size]
            if zlib.crc32(packed) != crc:
                raise ValueError("Theme CRC")
            data = zlib.decompress(packed[4:])
            size, count, start = struct.unpack_from(">III",data)
            if size != len(data) or size != int.from_bytes(packed[:4],"big") or start != 108+16*count:
                raise ValueError("Unknown layout table")
            group = f"Harmony {theme:02d}"
            entries = [struct.unpack_from(">4I",data,108+16*j) for j in range(count)]
            self.add("Layout tables",group,"Record directory",
                     "Inferred structure · field meanings unverified\n\n"
                     "Row      A       B        C        D\n" +
                     "\n".join(f"{j:3} {a:6} {b:7} {c:9} {d:8}" for j,(a,b,c,d) in enumerate(entries)))
            length, offset = struct.unpack_from(">II",data,84)
            pool = data[offset:offset+length]
            total, records, header = struct.unpack_from(">III",pool)
            if total != len(pool) or header != 4+32*records:
                raise ValueError("Unknown texture pool")
            for j in range(records):
                pos, n = struct.unpack_from(">II",pool,20+32*j)
                if not pos or not n:
                    continue
                raw = pool[pos:pos+n]
                label = f"Entry {j:04}"
                if raw.startswith(PNG):
                    self.add("Theme PNGs",group,label,self.asset(raw,"png"))
                elif raw.startswith(b"30"):
                    self.add("Texture previews",group,label,self.asset(raw,"texture"))
                else:
                    self.add("Unclassified",group,label,f"{n} bytes")

    def read(self,z):
        for item in z.infolist():
            name = item.filename.removeprefix("SMEG_PLUS_UPG/")
            if name.endswith("BIG_HARMONY.bin"):
                self.harmony(z.read(item))
            elif name.endswith(".rcc"):
                self.guide(Path(name).stem.removeprefix("UserGuide_"), z.read(item))
            elif name.endswith(("/system.bin","BIG_SKIN_AUDIO.bin","BIG_SKIN_NAV.bin")):
                skin = "BIG_SKIN" in name
                group = ("NAV" if "NAV" in name else "AUDIO_BT") if skin else name.split("/")[0]
                with tarfile.open(fileobj=io.BytesIO(z.read(item)),mode="r:gz") as t:
                    for member in t:
                        ext = Path(member.name).suffix[1:].lower()
                        if not member.isfile() or ext not in ("ttf","png","bmp","jpg","xml"):
                            continue
                        raw = t.extractfile(member).read()
                        if ext == "ttf":
                            self.add("Fonts",group,Path(member.name).name,base64.b64encode(raw).decode())
                        elif ext == "xml":
                            self.add("GUI configuration",group,member.name,raw.decode("utf8","replace"))
                        else:
                            self.add("Skin previews" if skin else "System images",group,member.name,self.asset(raw,ext))
        for branch in ("AUDIO_BT","AUDIO_BT_256","NAV"):
            blob = z.read(f"SMEG_PLUS_UPG/{branch}/AppBin/f_BigQuick.bin")
            for i in range(2):
                start = 2049 if not i else blob.index(b"\x78\x9c")
                stream = zlib.decompressobj()
                raw = stream.decompress(blob[start:])
                blob = stream.unused_data
                for j,png in enumerate(embedded_pngs(raw)):
                    self.add("Application PNGs",branch,f"Image {i+1} · {j:03}",self.asset(png,"png"))


def build():
    path = ROOT/"private/ref.zip"
    with path.open("rb") as f:
        if hashlib.file_digest(f,"sha256").hexdigest() != HASH:
            raise ValueError("Expected the reviewed 5.4.B.R8 archive")
    TARGET.mkdir(mode=0o700,parents=True,exist_ok=True)
    catalog = Catalog(TARGET)
    with zipfile.ZipFile(path) as archive:
        catalog.read(archive)
    print(collections.Counter(row[0] for row in catalog.rows),flush=True)
    data = json.dumps(catalog.rows,ensure_ascii=False,separators=(",",":")).replace("<","\\u003c")
    tmp = TARGET/"catalog.tmp"
    tmp.write_text(data,encoding="utf8")
    tmp.replace(TARGET/"catalog.json")


if __name__ == "__main__":
    build()
