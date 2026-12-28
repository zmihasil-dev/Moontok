package cat.narezany.margyt;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

final class Cats {
    private static volatile byte[] portrait;

    static byte[] fat(Context context) {
        if (portrait != null) return portrait;
        try (InputStream input = context.getAssets().open("moontok/irbis.jpg")) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) > 0) output.write(buf, 0, n);
            portrait = output.toByteArray();
            return portrait;
        } catch (java.io.IOException error) {
            Diary.note("Irbis: " + error);
            return null;
        }
    }
}
