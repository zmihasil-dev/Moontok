// MargyT, narezany, 1bf0114 (GPL-3.0). https://git.narez.xyz/narezany/MargyT
package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

final class SpeechArt extends Drawable {
    static final int OIL = 0, CAT = 1, BLOT = 2, VICE = 3, INK = 4, GLASS = 5;
    static final float[][] ROOM = {{0, 0, 0, 14}, {2, 15, 16, 0}, {11, 10, 13, 13}, {0, 0, 0, 0}, {2, 2, 9, 3}, {0, 0, 0, 0}};
    private static final float SMALL = .62f;

    private final int kind;
    private final float d;
    private final boolean mini;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), extra = new Path();
    private final RectF box = new RectF();
    private int rim;

    SpeechArt(int kind, float density, boolean mini) {
        this.kind = kind;
        this.d = density * (mini ? SMALL : 1f);
        this.mini = mini;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    static boolean known(int kind) { return kind >= 0 && kind < ROOM.length; }

    @Override public int getIntrinsicWidth() { return mini ? Math.round((108 + ROOM[kind][0] + ROOM[kind][2]) * d) : -1; }

    @Override public int getIntrinsicHeight() { return mini ? Math.round((56 + ROOM[kind][1] + ROOM[kind][3]) * d) : -1; }

    @Override protected void onBoundsChange(Rect bounds) { build(); }

    private void build() {
        Rect b = getBounds();
        float[] room = ROOM[kind];
        box.set(b.left + room[0] * d, b.top + room[1] * d, b.right - room[2] * d, b.bottom - room[3] * d);
        body.rewind();
        extra.rewind();
        if (box.width() <= 0 || box.height() <= 0) return;
        float w = box.width(), h = box.height(), x = box.left, y = box.top;
        if (kind == OIL) oil(x, y, w, h);
        else if (kind == CAT) cat(x, y, w, h);
        else if (kind == BLOT) blot(x, y, w, h);
        else if (kind == INK) paper(x, y, w, h);
        else body.addRoundRect(box, round(h), round(h), Path.Direction.CW);
        fill.setShader(kind == VICE ? new LinearGradient(x, y, x + w, y + h, new int[] {0xFFFF4FA3, 0xFFA94BE0, 0xFF23C4E8}, new float[] {0f, .55f, 1f}, Shader.TileMode.CLAMP)
                : kind == GLASS ? new LinearGradient(0, y, 0, y + h, new int[] {0x66FFFFFF, 0x2EFFFFFF, 0x42FFFFFF}, new float[] {0f, .5f, 1f}, Shader.TileMode.CLAMP) : null);
    }

    private float round(float h) { return Math.min(20 * d, h / 2f); }

    private void drip(float x, float base, float length, float wide) {
        float tip = base + length * .62f, half = wide * .5f;
        body.lineTo(x + wide * 1.5f, base);
        body.cubicTo(x + wide, base, x + wide * .55f, base + length * .3f, x + half, tip);
        body.arcTo(new RectF(x - half, tip - half, x + half, tip + half), 0f, 180f, false);
        body.cubicTo(x - wide * .55f, base + length * .3f, x - wide, base, x - wide * 1.5f, base);
    }

    private void oil(float x, float y, float w, float h) {
        float r = round(h), base = y + h;
        body.moveTo(x + r, y);
        body.lineTo(x + w - r, y);
        body.arcTo(new RectF(x + w - 2 * r, y, x + w, y + 2 * r), -90f, 90f, false);
        body.lineTo(x + w, base - r);
        body.arcTo(new RectF(x + w - 2 * r, base - 2 * r, x + w, base), 0f, 90f, false);
        float[][] drops = w > 110 * d ? new float[][] {{.78f, 17, 7}, {.55f, 9, 5}, {.24f, 13, 6}} : w > 64 * d ? new float[][] {{.66f, 13, 5}, {.36f, 8, 4}} : new float[][] {{.52f, 11, 4}};
        for (float[] one : drops) {
            float at = x + w * one[0], wide = one[2] * d;
            if (at + wide * 1.5f < x + w - r * .6f && at - wide * 1.5f > x + r * .6f) drip(at, base, one[1] * d, wide);
        }
        body.lineTo(x + r, base);
        body.arcTo(new RectF(x, base - 2 * r, x + 2 * r, base), 90f, 90f, false);
        body.lineTo(x, y + r);
        body.arcTo(new RectF(x, y, x + 2 * r, y + 2 * r), 180f, 90f, false);
        body.close();
        float in = 1.3f * d;
        extra.moveTo(x + in, y + r + 3 * d);
        extra.lineTo(x + in, y + r);
        extra.arcTo(new RectF(x + in, y + in, x + 2 * r - in, y + 2 * r - in), 180f, 90f, false);
        extra.lineTo(x + w - r, y + in);
        extra.arcTo(new RectF(x + w - 2 * r + in, y + in, x + w - in, y + 2 * r - in), -90f, 90f, false);
        extra.lineTo(x + w - in, y + r + 3 * d);
    }

    private float paw(float w) { return Math.max(.58f, Math.min(1f, w / (92 * d))); }

    private void ear(Path into, float x, float y, float side) {
        float k = Math.abs(side);
        into.moveTo(x + side * 14 * d, y + 8 * d);
        into.lineTo(x + side * 11 * d, y - 12 * k * d);
        into.quadTo(x + side * 12 * d, y - 16 * k * d, x + side * 16 * d, y - 13 * k * d);
        into.lineTo(x + side * 36 * d, y + 2 * d);
        into.close();
    }

    private void cat(float x, float y, float w, float h) {
        body.addRoundRect(box, round(h), round(h), Path.Direction.CW);
        ear(extra, x, y, paw(w));
        ear(extra, x + w, y, -paw(w));
    }

    private void blot(float x, float y, float w, float h) {
        float q = Math.min(20 * d, h / 2.2f), around = 2 * (w + h);
        int many = Math.max(10, Math.round(around / (13 * d)));
        float[] bumps = {3, -2, 5, -1, 2, -3, 6, 0};
        float[] px = new float[many], py = new float[many];
        for (int i = 0; i < many; i++) {
            float t = i / (float) many * around, sx, sy;
            if (t < w) { sx = t; sy = 0; } else if (t < w + h) { sx = w; sy = t - w; } else if (t < 2 * w + h) { sx = w - (t - w - h); sy = h; } else { sx = 0; sy = h - (t - 2 * w - h); }
            float cx = Math.min(Math.max(sx, q), w - q), cy = Math.min(Math.max(sy, q), h - q), long_ = (float) Math.hypot(sx - cx, sy - cy);
            if (long_ < .01f) long_ = 1f;
            float reach = q + bumps[i % bumps.length] * d;
            px[i] = x + cx + (sx - cx) / long_ * reach;
            py[i] = y + cy + (sy - cy) / long_ * reach;
        }
        body.moveTo((px[many - 1] + px[0]) / 2f, (py[many - 1] + py[0]) / 2f);
        for (int i = 0; i < many; i++) {
            int next = (i + 1) % many;
            body.quadTo(px[i], py[i], (px[i] + px[next]) / 2f, (py[i] + py[next]) / 2f);
        }
        body.close();
        body.addCircle(x + w + 8 * d, y + 5 * d, 4.2f * d, Path.Direction.CW);
        body.addCircle(x + w + 5 * d, y - 6 * d, 2.4f * d, Path.Direction.CW);
        body.addCircle(x - 7 * d, y + h + 3 * d, 3.8f * d, Path.Direction.CW);
        body.addCircle(x - 2 * d, y + h + 10 * d, 2f * d, Path.Direction.CW);
    }

    private void paper(float x, float y, float w, float h) {
        body.moveTo(x + 6 * d, y + 2 * d);
        body.quadTo(x + w * .3f, y - d, x + w * .6f, y + d);
        body.quadTo(x + w * .85f, y + 2.5f * d, x + w - 5 * d, y);
        body.quadTo(x + w + d, y + h * .4f, x + w - d, y + h - 4 * d);
        body.quadTo(x + w * .7f, y + h + d, x + w * .4f, y + h);
        body.quadTo(x + w * .15f, y + h - 1.5f * d, x + 3 * d, y + h - d);
        body.quadTo(x - d, y + h * .5f, x + 6 * d, y + 2 * d);
        body.close();
        extra.moveTo(x + w - 2 * d, y + h - 20 * d);
        extra.quadTo(x + w - 6 * d, y + h - 6 * d, x + w - 24 * d, y + h - 2 * d);
        extra.lineTo(x + w - 2 * d, y + h - 3 * d);
        extra.close();
        extra.addCircle(x + w + 6 * d, y + h - 3 * d, 2.6f * d, Path.Direction.CW);
    }

    private void solid(Canvas canvas, Path path, int colour) {
        fill.setColor(colour);
        canvas.drawPath(path, fill);
    }

    private void stroke(Canvas canvas, Path path, int colour, float wide) {
        line.setColor(colour);
        line.setStrokeWidth(wide * d);
        canvas.drawPath(path, line);
    }

    @Override public void draw(Canvas canvas) {
        if (box.width() <= 0 || box.height() <= 0) return;
        float x = box.left, y = box.top, w = box.width(), h = box.height();
        switch (kind) {
            case OIL:
                if (rim == 0) rim = Accent.colour() | 0xFF000000;
                solid(canvas, body, 0xFF070907);
                stroke(canvas, extra, rim, 2.6f);
                break;
            case CAT: {
                solid(canvas, extra, 0xFFE8963A);
                solid(canvas, body, 0xFFE8963A);
                Path inner = new Path();
                for (float side : new float[] {paw(w), -paw(w)}) {
                    float from = side > 0 ? x : x + w, k = Math.abs(side);
                    inner.moveTo(from + side * 17 * d, y + 2 * d);
                    inner.lineTo(from + side * 16 * d, y - 7.500f * k * d);
                    inner.lineTo(from + side * 27 * d, y + d);
                    inner.close();
                }
                solid(canvas, inner, 0xFFFFD2A1);
                Path tail = new Path();
                tail.moveTo(x + w - 3 * d, y + h - 12 * d);
                tail.cubicTo(x + w + 13 * d, y + h - 8 * d, x + w + 14 * d, y + h - 26 * d, x + w + 7 * d, y + h - 31 * d);
                stroke(canvas, tail, 0xFFE8963A, 6.500f);
                if (w > 86 * d) {
                    line.setColor(0xFFB9651A);
                    line.setStrokeWidth(4 * d);
                    float mid = x + w / 2f;
                    canvas.drawLine(mid - 13 * d, y + 2 * d, mid - 13 * d, y + 5 * d, line);
                    canvas.drawLine(mid, y + 2 * d, mid, y + 7 * d, line);
                    canvas.drawLine(mid + 13 * d, y + 2 * d, mid + 13 * d, y + 5 * d, line);
                }
                break;
            }
            case BLOT:
                solid(canvas, body, 0xFF3B2A7E);
                break;
            case VICE: {
                solid(canvas, body, 0xFFFFFFFF);
                float in = 3 * d, r = round(h) - in;
                line.setColor(0x8CFFFFFF);
                line.setStrokeWidth(1.5f * d);
                canvas.drawRoundRect(x + in, y + in, x + w - in, y + h - in, r, r, line);
                break;
            }
            case INK:
                solid(canvas, body, 0xFFECD9A0);
                stroke(canvas, body, 0xFF15110A, 3.600f);
                solid(canvas, extra, 0xFF15110A);
                break;
            default: {
                solid(canvas, body, 0xFFFFFFFF);
                float in = .6f * d, r = round(h);
                line.setColor(0x80FFFFFF);
                line.setStrokeWidth(1.2f * d);
                canvas.drawRoundRect(x + in, y + in, x + w - in, y + h - in, r, r, line);
                line.setColor(0xB3FFFFFF);
                line.setStrokeWidth(2 * d);
                if (w > 48 * d) canvas.drawLine(x + 18 * d, y + 5 * d, x + w - 22 * d, y + 5 * d, line);
            }
        }
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
