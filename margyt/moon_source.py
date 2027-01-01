"""Source snapshot of the Android mod, without host APK, signing data or service databases."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile, ZIP_DEFLATED

def archive(root):
    root = Path(root)
    out = BytesIO()
    patterns = ['LICENSE','ADDITIONAL-TERMS.md','README.md','MOONTOK.md','VERSION','VERSION-NAME','VERSION-LITE','build-moontok.ps1',
                'margyt/**/*.py','margyt/**/*.java','inject/**/*.java','icons/*.png','icons/launcher/moon*.png',
                'moon-admin/*.mjs','moon-admin/*.css','moon-admin/*.html','moon-admin/*.js','moon-admin/*.md','moon-admin/*.cmd','assets/moontok/*.png','assets/moontok/mihasil.jpg','assets/moontok/owner.pub','assets/emoji/packs.json','assets/fonts/*','assets/*.ttf',
                'assets/moontok/irbis.jpg','assets/burn_eye*.png','assets/party/cake*.png','assets/moontok/title.m4a',
                'assets/make_moon_icons.py','third_party/kyant-backdrop/LICENSE','third_party/kyant-backdrop/NOTICE.txt','third_party/liquid-glass/NOTICE.md','third_party/liquid-glass/LICENSE','third_party/liquid-glass/ANDROID-VIEWS-LICENSE.md','tests/MoonTests.java','tests/BadgeMarkTest.java','tests/GrantTest.java',
                'tests/check_glass_*.py','tests/check_video_backdrop.py','tests/FeedSwipeTest.java','tests/verify_moontok.py','tests/test_dexcache.py','RELEASE.md','.gitignore']
    allowed = {'','.md','.txt','.java','.py','.ps1','.png','.jpg','.ttf','.ogg','.m4a','.json','.pub','.mjs','.js','.css','.html','.cmd'}
    with ZipFile(out,'w',ZIP_DEFLATED) as z:
        for path in sorted({p for pattern in patterns for p in root.glob(pattern)}):
            if path.is_file() and not path.is_symlink() and path.suffix in allowed:
                z.write(path,path.relative_to(root).as_posix())
    return out.getvalue()
