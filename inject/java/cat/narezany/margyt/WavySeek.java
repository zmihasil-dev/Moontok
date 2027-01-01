package cat.narezany.margyt;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import java.lang.ref.WeakReference;

/**
 * The feed's progress bar as Material 3 draws one now: the part already watched is a
 * wave in the accent colour that keeps moving while the video plays and lies flat when
 * it stops, then a gap, a small upright handle, and the rest as a plain faint line.
 *
 * Glass has its own slider independent of the Material 3 feed. TikTok's own bar keeps working: only the
 * picture of it is swapped, and its own picture is put back when the switch goes off.
 */
final class WavySeek {

    private WavySeek() {}
    private static final java.util.WeakHashMap<SeekBar,Boolean> sliders=new java.util.WeakHashMap<>();
    private static WeakReference<View> window=new WeakReference<>(null);
    private static final FeedSwipe swipe=new FeedSwipe();
    static void motion(View root,android.view.MotionEvent e){
        int action=e.getActionMasked();
        if(action==0)window=new WeakReference<>(root);
        if(window.get()!=root)return;
        long delay=swipe.update(action,e.getRawX(),e.getRawY(),root.getResources().getDisplayMetrics().density,SystemClock.uptimeMillis());
        if(delay>=0)refresh(root,delay);
    }
    static void selected(){
        View root=window.get();
        if(root!=null)root.post(()->{
            if(window.get()==root&&swipe.settle(SystemClock.uptimeMillis()))refresh(root,240);
        });
    }
    private static void refresh(View root,long delay){
        for(SeekBar s:sliders.keySet())if(s!=null&&s.getRootView()==root){
            s.invalidate();
            if(delay>0)s.postInvalidateDelayed(delay+16);
        }
    }

    private static final int WATCHED = 0x7e0c0341;
    private static WeakReference<SeekBar> bar = new WeakReference<>(null);
    private static final int SAVED=0x7e0c039c;
    private static final class Saved {
        Drawable original,thumb;
        Saved(SeekBar seek){original=seek.getProgressDrawable();thumb=seek.getThumb();}
    }
    static void prepared(View host){
        host.post(()->{
            Object child=NativeRead.get(host,"getMutableSeekBar");
            if(child instanceof SeekBar)style((SeekBar)child);
        });
    }
    private static void style(SeekBar seek){
        try{
            int mode=Design.glass()&&!Version.LITE?1:Md3.isOn(Md3.KEY_FEED)?0:-1;
            if(mode==1)sliders.put(seek,true);else sliders.remove(seek);
            Drawable current=seek.getProgressDrawable();
            boolean ours=current instanceof Wave||current instanceof Slider;
            Saved saved=(Saved)seek.getTag(SAVED);
            if(mode<0){
                if(saved!=null){
                    if(ours)seek.setProgressDrawable(saved.original);
                    if(seek.getThumb()==null||seek.getThumb() instanceof Blank)seek.setThumb(saved.thumb);
                    seek.setTag(SAVED,null);
                }
                return;
            }
            if(saved==null){saved=new Saved(seek);seek.setTag(SAVED,saved);}
            if(!ours)saved.original=current;
            if(seek.getThumb()!=null&&!(seek.getThumb() instanceof Blank))saved.thumb=seek.getThumb();
            boolean right=mode==0?current instanceof Wave:current instanceof Slider&&((Slider)current).style==mode;
            if(!right)seek.setProgressDrawable(mode==0?new Wave(seek):new Slider(seek,mode));
            if(mode==1&&seek.getParent() instanceof ViewGroup)
                ((ViewGroup)seek.getParent()).setClipChildren(false);
            Drawable desired=mode==0?saved.thumb:null;
            if(seek.getThumb()!=desired)seek.setThumb(desired);
        }catch(Throwable error){Diary.note("seek style: "+error);}
    }
    private static long looked;

    static void attach(Activity activity) {
        if (activity == null || !activity.getClass().getName().equals("com.ss.android.ugc.aweme.main.MainActivity")) return;
        final View root = activity.getWindow().getDecorView();
        if (Boolean.TRUE.equals(root.getTag(WATCHED))) {root.post(()->check(root));return;}
        root.setTag(WATCHED, Boolean.TRUE);
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> check(root));
        root.post(() -> check(root));
    }

    private static void check(View root) {
        try {
            SeekBar known=bar.get();
            if(known==null||!known.isAttachedToWindow()||known.getRootView()!=root||!known.isShown()){
                long now=SystemClock.uptimeMillis();
                if(now-looked<350)return;
                looked=now;
                View found=find(root,0,new int[]{3000});
                if(!(found instanceof SeekBar))return;
                known=(SeekBar)found;
                bar=new WeakReference<>(known);
            }
            style(known);
        } catch (Throwable error) {
            Diary.note("wavy seek: " + error);
        }
    }


    static SeekBar seek() {
        SeekBar known = bar.get();
        if (known == null || !known.isAttachedToWindow()) return null;
        hush(known);
        return known;
    }

    private static void hush(SeekBar known) {
        Drawable shown = known.getThumb();
        if (shown == null || shown instanceof Blank) return;
        Saved saved=(Saved)known.getTag(SAVED);
        if(saved!=null)saved.thumb=shown;
        known.setThumb(new Blank(shown.getIntrinsicWidth(), shown.getIntrinsicHeight()));
    }

    private static final class Blank extends Drawable {
        private final int wide, tall;

        Blank(int wide, int tall) {
            this.wide = wide;
            this.tall = tall;
        }

        @Override public void draw(Canvas canvas) {}
        @Override public int getIntrinsicWidth() { return wide; }
        @Override public int getIntrinsicHeight() { return tall; }
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSPARENT; }
    }

    private static java.lang.reflect.Method moveAsk, downAsk;
    private static Class<?> askedClass;

    private static WeakReference<View> duration = new WeakReference<>(null);
    private static int durationId = -1;

    static boolean held(SeekBar seek) {
        if (seek.isPressed()) return true;
        View shown = duration.get();
        if (shown == null || !shown.isAttachedToWindow() || shown.getRootView() != seek.getRootView()) {
            if (durationId < 0) durationId = seek.getResources().getIdentifier("video_seek_duration", "id", seek.getContext().getPackageName());
            shown = durationId == 0 ? null : seek.getRootView().findViewById(durationId);
            duration = new WeakReference<>(shown);
        }
        if (shown != null && shown.isShown()) return true;
        try {
            if (askedClass != seek.getClass()) {
                askedClass = seek.getClass();
                moveAsk = null;
                downAsk = null;
                try { moveAsk = askedClass.getMethod("getHasActionMove"); } catch (Throwable ignored) {}
                try { downAsk = askedClass.getMethod("getMDownEventRawX"); } catch (Throwable ignored) {}
            }
            if (moveAsk != null && Boolean.TRUE.equals(moveAsk.invoke(seek))) return true;
            return downAsk != null && downAsk.invoke(seek) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** TikTok 47.2.41 names the feed's bar "w4p", inside "video_seek_bar". */
    private static View find(View view, int depth, int[] budget) {
        if (view == null || depth > 40 || budget[0]-- <= 0) return null;
        if (view instanceof SeekBar && view.isShown() && "w4p".equals(Names.of(view))) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), depth + 1, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static final class Wave extends Drawable {
        private final WeakReference<SeekBar> owner;
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float unit;
        private float phase, amplitude;
        private long last;

        Wave(SeekBar seek) {
            owner = new WeakReference<>(seek);
            unit = seek.getResources().getDisplayMetrics().density;
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setStrokeJoin(Paint.Join.ROUND);
        }

        private java.lang.reflect.Method pausedAsk;
        private boolean asked;

        private boolean playing(SeekBar seek) {
            try {
                if (!asked) { asked = true; try { pausedAsk = seek.getClass().getMethod("getMPauseStatus"); } catch (Throwable ignored) {} }
                if (pausedAsk == null) return !seek.isPressed();
                Object paused = pausedAsk.invoke(seek);
                return !Boolean.TRUE.equals(paused) && !held(seek);
            } catch (Throwable ignored) {
                return !seek.isPressed();
            }
        }

        @Override public void draw(Canvas canvas) {
            SeekBar seek = owner.get();
            if (seek == null) return;
            android.graphics.Rect box = getBounds();
            float left = box.left, right = box.right, cy = box.exactCenterY();
            int max = Math.max(1, seek.getMax());
            float at = left + (right - left) * Math.max(0, Math.min(max, seek.getProgress())) / max;
            boolean dragging = held(seek);
            float thick = unit * (dragging ? 6f : 4f), gap = unit * 5f;
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            boolean moving = playing(seek);
            // the wave rises while the video plays and settles flat when it stops
            float target = moving ? unit * 3f : 0f;
            amplitude += (target - amplitude) * Math.min(1f, dt * 8f);
            float length = unit * 28f;
            if (moving) phase = (phase + dt * length * 1.2f) % length;
            int accent = Accent.colour();

            // the rest of the video: a faint straight line to the end, and a dot that marks it
            line.setStrokeWidth(thick);
            line.setColor((accent & 0xFFFFFF) | 0x4D000000);
            float restFrom = Math.min(right, at + gap + unit * 2f);
            if (restFrom < right - thick / 2) canvas.drawLine(restFrom, cy, right - thick / 2, cy, line);
            line.setStyle(Paint.Style.FILL);
            line.setColor(accent);
            canvas.drawCircle(right - thick / 2, cy, thick / 2.4f, line);
            line.setStyle(Paint.Style.STROKE);

            // what has been watched: the wave
            float waveTo = at - gap;
            if (waveTo > left + thick / 2) {
                path.reset();
                float step = unit * 2f;
                boolean first = true;
                for (float x = left + thick / 2; x <= waveTo; x += step) {
                    float y = cy + (float) Math.sin((x + phase) / length * Math.PI * 2) * amplitude;
                    if (first) { path.moveTo(x, y); first = false; } else path.lineTo(x, y);
                }
                float y = cy + (float) Math.sin((waveTo + phase) / length * Math.PI * 2) * amplitude;
                path.lineTo(waveTo, y);
                line.setColor(accent);
                line.setStrokeWidth(thick);
                canvas.drawPath(path, line);
            }

            // the handle: a short upright bar
            line.setStyle(Paint.Style.FILL);
            line.setColor(accent);
            float half = unit * (dragging ? 2.5f : 2f), tall = unit * (dragging ? 12f : 9f);
            canvas.drawRoundRect(at - half, cy - tall, at + half, cy + tall, half, half, line);
            line.setStyle(Paint.Style.STROKE);

            // keep moving while there is something to move, a little under thirty frames a second
            if (seek.isShown() && (moving || Math.abs(amplitude - target) > 0.1f)) scheduleSelf(this::invalidateSelf, now + 33);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override protected boolean onLevelChange(int level) { invalidateSelf(); return true; }
    }

    private static final class Slider extends Drawable {
        final int style;
        private final WeakReference<SeekBar> owner;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF box = new android.graphics.RectF();
        private final android.graphics.Path lens = new android.graphics.Path();
        private final float unit;
        private float grow, growSpeed, stretch, stretchSpeed, lastAt = Float.NaN, speed;
        private long last;

        Slider(SeekBar seek, int style) {
            this.style = style;
            owner = new WeakReference<>(seek);
            unit = seek.getResources().getDisplayMetrics().density;
            rim.setStyle(Paint.Style.STROKE);
        }

        @Override public void draw(Canvas canvas) {
            SeekBar seek = owner.get();
            if (seek == null) return;
            if(style==1&&window.get()==seek.getRootView()&&swipe.hidden(SystemClock.uptimeMillis())){
                grow=growSpeed=stretch=stretchSpeed=speed=0;last=0;lastAt=Float.NaN;
                return;
            }
            android.graphics.Rect bounds = getBounds();
            float left = bounds.left, right = bounds.right, cy = bounds.exactCenterY();
            int max = Math.max(1, seek.getMax());
            float at = left + (right - left) * Math.max(0, Math.min(max, seek.getProgress())) / max;
            boolean held = held(seek);
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            if (dt > 0 && !Float.isNaN(lastAt)) speed += ((at - lastAt) / dt - speed) * Math.min(1f, dt * 14f);
            lastAt = at;
            float target = held ? 1f : 0f;
            float wanted = held ? Math.max(-1f, Math.min(1f, speed / (unit * 1100f))) : 0f;
            float step = Math.min(dt, 1f / 30f);
            if (step > 0f) {
                float pull = 420f, damp = 2f * (float) Math.sqrt(pull) * (held ? 0.62f : 0.78f);
                growSpeed += (pull * (target - grow) - damp * growSpeed) * step;
                grow += growSpeed * step;
                float tug = 260f, drag = 2f * (float) Math.sqrt(tug) * 0.45f;
                stretchSpeed += (tug * (wanted - stretch) - drag * stretchSpeed) * step;
                stretch += stretchSpeed * step;
            }
            int accent = Accent.colour() | 0xFF000000;
            if (style == 1) glass(canvas, left, right, cy, at, accent);
            else windows(canvas, left, right, cy, at, accent, held);
            boolean busy = Math.abs(grow - target) > 0.002f || Math.abs(growSpeed) > 0.01f
                    || Math.abs(stretch - wanted) > 0.002f || Math.abs(stretchSpeed) > 0.01f;
            if (seek.isShown() && (busy || held)) scheduleSelf(this::invalidateSelf, now + 16);
        }

        private void track(Canvas canvas, float left, float right, float cy, float at, float thick, int rest, int fill) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(rest);
            box.set(left, cy - thick / 2f, right, cy + thick / 2f);
            canvas.drawRoundRect(box, thick / 2f, thick / 2f, paint);
            if (at > left) {
                paint.setColor(fill);
                box.set(left, cy - thick / 2f, Math.max(left + thick, at), cy + thick / 2f);
                canvas.drawRoundRect(box, thick / 2f, thick / 2f, paint);
            }
        }

        private void glass(Canvas canvas, float left, float right, float cy, float at, int accent) {
            float g = Math.max(0f, grow);
            float t = Math.max(0f, Math.min(1f, (grow - 0.1f) / 0.55f));
            float clear = t * t * (3f - 2f * t);
            float thick = unit * (2f+2f*g);
            track(canvas, left, right, cy, at, thick, 0x47FFFFFF, accent);
            float halfW = unit * 6f + unit * 15f * g, halfH = unit * 4f + unit * 10f * g;
            float pull = Math.min(1f, Math.abs(stretch));
            float wide = 1f + 0.3f * pull;
            halfW *= wide;
            halfH /= (float) Math.sqrt(wide);
            int saved;
            box.set(at - halfW, cy - halfH, at + halfW, cy + halfH);
            float radius = halfH;
            lens.rewind();
            lens.addRoundRect(box, radius, radius, android.graphics.Path.Direction.CW);
            saved = canvas.save();
            if (android.os.Build.VERSION.SDK_INT >= 26) canvas.clipOutPath(lens);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            for (int i = 1; i <= 3; i++) {
                float spread = unit * 0.9f * i;
                paint.setColor(Math.round(0x16 + 0x0A * clear) << 24);
                canvas.drawRoundRect(box.left - spread, box.top - spread + unit * 1.4f, box.right + spread,
                        box.bottom + spread + unit * 1.4f, radius + spread, radius + spread, paint);
            }
            canvas.restoreToCount(saved);
            if (clear > 0.01f) {
                saved = canvas.save();
                canvas.clipPath(lens);
                float zoom = 1f + 0.5f * clear;
                canvas.scale(zoom, zoom, at, cy);
                float span = right - left;
                paint.setColor(0x5CFFFFFF);
                canvas.drawRect(at - span, cy - thick / 2f, at + span, cy + thick / 2f, paint);
                paint.setColor(accent);
                canvas.drawRect(at - span, cy - thick / 2f, at, cy + thick / 2f, paint);
                canvas.restoreToCount(saved);
                paint.setShader(new android.graphics.LinearGradient(0, box.top, 0, box.bottom,
                        new int[]{Math.round(0x38 * clear) << 24 | 0xFFFFFF, 0x00FFFFFF, Math.round(0x1C * clear) << 24 | 0xFFFFFF},
                        new float[]{0f, .5f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawRoundRect(box, radius, radius, paint);
                paint.setShader(null);
            }
            int body = Math.round(255f * (1f - clear));
            if (body > 0) {
                paint.setColor(body << 24 | 0xFFFFFF);
                canvas.drawRoundRect(box, radius, radius, paint);
            }
            if (clear > 0.01f) {
                rim.setStrokeWidth(unit * 1.3f);
                rim.setShader(new android.graphics.LinearGradient(box.left, box.top, box.right, box.bottom,
                        new int[]{Math.round(0xF2 * clear) << 24 | 0xFFFFFF, Math.round(0x30 * clear) << 24 | 0xFFFFFF,
                                Math.round(0xA6 * clear) << 24 | 0xFFFFFF},
                        new float[]{0f, .5f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                float in = unit * 0.65f;
                canvas.drawRoundRect(box.left + in, box.top + in, box.right - in, box.bottom - in, radius - in, radius - in, rim);
                rim.setShader(null);
                rim.setStrokeWidth(Math.max(1f, unit * 0.6f));
                rim.setColor(Math.round(0x40 * clear) << 24);
                canvas.drawRoundRect(box, radius, radius, rim);
            }
        }

        private void windows(Canvas canvas, float left, float right, float cy, float at, int accent, boolean held) {
            track(canvas, left, right, cy, at, unit * 4f, 0x59FFFFFF, accent);
            float outer = unit * 10f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x4D000000);
            canvas.drawCircle(at, cy + unit, outer + unit * 0.5f, paint);
            paint.setColor(0xFF454545);
            canvas.drawCircle(at, cy, outer, paint);
            rim.setShader(null);
            rim.setStrokeWidth(unit);
            rim.setColor(0x24FFFFFF);
            canvas.drawCircle(at, cy, outer - unit * 0.5f, rim);
            paint.setColor(accent);
            canvas.drawCircle(at, cy, unit * (6f - 1f * grow), paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override protected boolean onLevelChange(int level) { invalidateSelf(); return true; }
    }
}
