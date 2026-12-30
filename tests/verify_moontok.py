from pathlib import Path
import hashlib
import zipfile
import re
import sys

def verify(path):
    with zipfile.ZipFile(path) as apk:
        for name in ('irbis.png','irbis.jpg','owner.pub','title.m4a'):
            asset = 'assets/moontok/' + name
            assert apk.read(asset) == Path(asset).read_bytes()
        assert hashlib.sha256(apk.read('assets/moontok/owner.pub')).hexdigest() == '84f7797e267d2c6a183560b73377845a9a6c6f282b79526017c05e899b1b34c4'
        assert not any('tilcayo_run' in n for n in apk.namelist())
        broken = apk.testzip()
        if broken:
            raise RuntimeError("CRC failed: " + broken)
        dex = [name for name in apk.namelist() if re.fullmatch(r"classes\d*\.dex", name)]
        code = apk.read(max(dex, key=lambda n:int(n[7:-4] or '1')))
        for label in ('MoonSpecial','MoonArrange','MoonLink','MoonWalls','MoonWidth','MoonRail','MoonProfile','MoonProfileEditor','MoonId','MoonGrant','MoonRow','MoonVolume','MoonHeart','GlassRail','GlassTint','GlassMotion','GlassStrip','TabLens','MoonHeader','MoonBurst','MoonIcons','MoonShapeEditor','MoonGlass','GlassSpring','MoonShapes','MoonStudio','MoonCode','MoonPalette','SettingsActivity','Region'):
            marker = ('Lcat/narezany/margyt/' + label + ';').encode()
            if marker not in code:
                raise RuntimeError("Missing class " + label)
        for marker in ('MOON1','@Mihasil_rbx','@narezany','Moonlight','Irbis 1.0.16'):
            if marker.encode() not in code:
                raise RuntimeError("Missing marker " + marker)
        print(f"CRC OK, {len(dex)} dex files, MoonStudio and region module present")
    with path.open('rb') as source:
        digest = hashlib.file_digest(source, 'sha256').hexdigest()
    print(path.stat().st_size, digest)
    path.with_suffix('.apk.sha256').write_text(f"{digest}  {path.name}\n",encoding='ascii')

if __name__ == '__main__':
    verify(Path(sys.argv[1]))
