"""Source snapshot of the Android mod, without host APK, signing data or service databases."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile, ZIP_DEFLATED

def archive(root):
    root = Path(root)
    out = BytesIO()
    patterns = ['LICENSE','ADDITIONAL-TERMS.md','README.md','MOONTOK.md','VERSION','VERSION-NAME','VERSION-LITE','build-moontok.ps1',
                'margyt/**/*.py','margyt/**/*.java','inject/**/*.java','icons/*.png','icons/launcher/moon*.png',
                'assets/moontok/*','assets/emoji/packs.json','assets/fonts/*','assets/*.ttf',
                'assets/tilcayo*.png','assets/burn_eye*.png','assets/party/cake*.png','assets/meow.ogg',
                'assets/make_moon_icons.py','third_party/liquid-glass/LICENSE','tests/MoonTests.java',
                'tests/verify_moontok.py','tests/test_dexcache.py','RELEASE.md','.gitignore']
    allowed = {'','.md','.txt','.java','.py','.ps1','.png','.jpg','.ttf','.ogg','.json'}
    with ZipFile(out,'w',ZIP_DEFLATED) as z:
        for path in sorted({p for pattern in patterns for p in root.glob(pattern)}):
            if path.is_file() and not path.is_symlink() and path.suffix in allowed:
                z.write(path,path.relative_to(root).as_posix())
    return out.getvalue()
