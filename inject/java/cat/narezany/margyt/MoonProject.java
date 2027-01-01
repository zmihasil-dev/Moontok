package cat.narezany.margyt;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.InputStream;
import java.io.OutputStream;

final class MoonProject {
    static final int EXPORT = 24682;
    private static volatile Bitmap picture;

    static Bitmap avatar() {
        if (picture != null) return picture;
        if (Margy.context() == null) return null;
        try (InputStream in = Margy.context().getAssets().open("moontok/mihasil.jpg")) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 4;
            picture = BitmapFactory.decodeStream(in, null, opts);
        } catch (Exception e) { Diary.detail("Mihasil avatar: " + e); }
        return picture;
    }

    static void export(Activity host) {
        try {
            host.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip")
                    .putExtra(Intent.EXTRA_TITLE, "Moontok-source.zip"), EXPORT);
        } catch (Exception e) { Screen.say(MoonLang.ui("Открой системное приложение «Файлы»")); }
    }

    static void write(Activity host, Uri target) {
        Net.away("sources", () -> {
            try (InputStream in = host.getAssets().open("moontok/source.zip");
                 OutputStream out = host.getContentResolver().openOutputStream(target, "wt")) {
                if (out == null) throw new java.io.IOException();
                byte[] buffer = new byte[65536];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer,0,n);
            } catch (Exception e) {
                host.runOnUiThread(() -> Screen.say(MoonLang.ui("Не удалось сохранить ZIP")));
                return;
            }
            host.runOnUiThread(() -> Screen.say(MoonLang.ui("Исходники Moontok сохранены")));
        });
    }
}
