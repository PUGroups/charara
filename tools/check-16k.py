"""Checks that the 64-bit native libraries inside an APK or AAB load on phones with 16 KB memory pages (a Google Play rule).

Usage: python3 tools/check-16k.py file.apk [file.aab ...]
Every PT_LOAD segment must be aligned to 16384 bytes or a multiple of it.
"""
import struct
import sys
import zipfile

PAGE = 16384
bad = seen = 0
for path in sys.argv[1:]:
    with zipfile.ZipFile(path) as z:
        for name in sorted(z.namelist()):
            if not name.endswith(".so") or not ("/arm64-v8a/" in name or "/x86_64/" in name):
                continue
            so = z.read(name)
            if so[:5] != b"\x7fELF\x02":
                sys.exit(f"{path}: {name} is not a 64-bit ELF file")
            seen += 1
            phoff, = struct.unpack_from("<Q", so, 32)
            size, count = struct.unpack_from("<HH", so, 54)
            aligns = []
            for i in range(count):
                at = phoff + i * size
                if struct.unpack_from("<I", so, at)[0] == 1:
                    aligns.append(struct.unpack_from("<Q", so, at + 48)[0])
            ok = bool(aligns) and all(a >= PAGE and a % PAGE == 0 for a in aligns)
            bad += not ok
            print("ok " if ok else "BAD", path, name, aligns)
if not seen:
    sys.exit("no 64-bit libraries found")
sys.exit(1 if bad else 0)
