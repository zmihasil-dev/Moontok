from pathlib import Path
import hashlib
import zipfile
import re
import sys

def verify(path):
    with zipfile.ZipFile(path) as apk:
        broken = apk.testzip()
        if broken:
            raise RuntimeError("CRC failed: " + broken)
        dex = [name for name in apk.namelist() if re.fullmatch(r"classes\d*\.dex", name)]
        code = apk.read(max(dex, key=lambda n:int(n[7:-4] or '1')))
        for label in ('MoonId','MoonGrant','MoonShapeEditor','MoonShapes','MoonStudio','MoonCode','MoonPalette','SettingsActivity','Region'):
            marker = ('Lcat/narezany/margyt/' + label + ';').encode()
            if marker not in code:
                raise RuntimeError("Missing class " + label)
        for marker in ('MOON1','@Mihasil_rbx','@narezany','Moonlight','Moonrise Alpha 6 R2'):
            if marker.encode() not in code:
                raise RuntimeError("Missing marker " + marker)
        print(f"CRC OK, {len(dex)} dex files, MoonStudio and region module present")
    with path.open('rb') as source:
        digest = hashlib.file_digest(source, 'sha256').hexdigest()
    print(path.stat().st_size, digest)
    path.with_suffix('.apk.sha256').write_text(f"{digest}  {path.name}\n",encoding='ascii')

if __name__ == '__main__':
    verify(Path(sys.argv[1]))
