package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.ArrayList;
import java.util.WeakHashMap;

/**
 * Liquid glass the way Telegram draws it (blur3/LiquidGlassEffect and liquid_glass_shader.agsl,
 * Telegram for Android, GPL): nothing is copied into a bitmap. What lies under the glass is
 * recorded as a display list (the views' own render nodes, a video's texture layer among them),
 * blurred by the GPU with a RenderEffect and bent by a runtime shader, on every frame the window
 * draws. A video behind it moves at the video's own rate, and a list scrolls under it in step.
 *
 * Android 13 and later; 12 gets the live blur without the bending, older ones a plain tint.
 */
final class LiveGlass {

    // Kyant Backdrop refraction with a single sample in the flat centre.
    private static final String SHADER=KyantLens.OPTICS+"""
        uniform shader img;
        uniform float2 resolution;
        uniform float4 radius;
        uniform float thickness;
        uniform float refract_intensity;
        uniform float2 material;
        uniform float volume;
        half4 main(float2 fragCoord){
            float2 halfSize=resolution*.5;
            float2 p=fragCoord-halfSize;
            float r=radiusAt(p,radius);
            float sd=sdRoundedRect(p,halfSize,r);
            float2 normal=kyantNormal(p,halfSize,r);
            if(volume>.5){
                float t=clamp(1.0-min(fragCoord.y,resolution.y-fragCoord.y)/(resolution.y*.31),0.0,1.0);
                float border=resolution.x*(.068+.932*t*t*t);
                float2 grad=float2(-1.0,sign(p.y)*2.796*resolution.x*t*t/(resolution.y*.31));
                sd=(border-fragCoord.x)/length(grad);
                normal=safeNormal(grad);
            }
            float edge=glassSlope(clamp(1.0+sd/max(thickness,1.0),0.0,1.0));
            float2 bend=normal*edge*thickness*refract_intensity;
            float2 lo=float2(.5),hi=resolution-lo;
            half4 src=img.eval(clamp(fragCoord-bend,lo,hi));
            if(edge>.03){
                src.r=img.eval(clamp(fragCoord-bend*.97,lo,hi)).r;
                src.b=img.eval(clamp(fragCoord-bend*1.03,lo,hi)).b;
            }
            float a=float(src.a);
            float3 rgb=float3(src.rgb)/max(a,.001);
            float y=dot(rgb,float3(.2126,.7152,.0722));
            float base=mix(.08,.81,material.y);
            float amount=material.x*(1.0-.18*edge);
            float3 col=float3(mix(y,base,.34*amount))+(rgb-float3(y))*(1.15-.45*amount);
            // QWEA0 GlassLensRenderer, MIT: directional highlight, no continuous white border.
            float facing=dot(normal,float2(-.6,-.8));
            float lobeF=pow(max(facing,0.0),4.5);
            float lobeB=pow(max(-facing,0.0),4.5);
            float hair=clamp(1.0-abs(sd+1.0)*.5,0.0,1.0);
            float glow=smoothstep(1.0,3.0,-sd)*(1.0-smoothstep(3.0,9.0,-sd));
            col+=float3(hair*.38*(lobeF+lobeB)+glow*.105*lobeF);
            return half4(half3(clamp(col,0.0,1.0)*a),src.a);
        }
        """;
    private final boolean volume;
    LiveGlass(){this(false);}
    LiveGlass(boolean volume){this.volume=volume;}

    static boolean available() {
        // the live glass reads what is under it every frame: a weak phone keeps the plain frosted look
        return android.os.Build.VERSION.SDK_INT >= 31 && (android.os.Build.VERSION.SDK_INT>=33||!DevicePerformance.limited(Margy.context())) && !CommentStyle.anyOpen();
    }

    private final RenderNode source = new RenderNode("margyt-glass-under");
    private final RenderNode fill = new RenderNode("margyt-glass");
    private final Outline outline = new Outline();
    private final int[] at = new int[2];
    private Object lens;
    private float blurNow = -1;
    private float lastW, lastH, lastTop, lastBottom, lastThick;
    private int lastTint,lastLevel=-1;

    /**
     * Draws the glass of `view` into `canvas`, whose origin is the glass's top left corner,
     * `w` by `h`, at `left`,`top` inside the view. False when it cannot be done here.
     */
    boolean draw(Canvas canvas, View view, float left, float top, float w, float h,
                 float rTop, float rBottom, int tint, boolean bend) {
        if (!canvas.isHardwareAccelerated() || w < 1 || h < 1) return false;
        View root = view.getRootView();
        if (root == null || root == view) return false;
        if(recordingDepth>0){
            if(!fill.hasDisplayList())return false;
            canvas.drawRenderNode(fill);
            return true;
        }
        watch(root,view);
        float density = view.getResources().getDisplayMetrics().density;
        int level=bend?GlassTint.get():0;
        float blur=(bend?GlassTint.blur(level)*(android.os.Build.VERSION.SDK_INT>=33?.55f:1f):Math.max(2f,Design.style().blur*2.2f))*density;
        int margin=Math.round(blur*2f+4f*density);
        boolean feed=bend&&NavBar.overFeed(view);
        int sw = Math.round(w) + 2 * margin, sh = Math.round(h) + 2 * margin;

        view.getLocationInWindow(at);
        float gx = at[0] + left, gy = at[1] + top;
        int revision=feed?NavBar.feedRevision(view):volume&&NavBar.glassOverFeed()?GlassVideo.generation():-1;
        boolean sceneChanged=revision!=recordedRevision;
        long now = android.os.SystemClock.uptimeMillis();
        Watcher watcher = watcherOf(root);
        int generation = watcher == null ? 0 : watcher.generation;
        // What is under the glass is recorded again only when the screen has moved or been laid
        // out, or twice a second: the pictures in it (a video, a list's rows) are references to
        // the views' own render nodes and stay live without it. Recording it on every frame was
        // the lag of the first version.
        boolean resized=!source.hasDisplayList()||sw!=recordedW||sh!=recordedH;
        boolean moved=Math.abs(gx-recordedX)>.5f||Math.abs(gy-recordedY)>.5f;
        boolean focus=volume||NavBar.wears(view);
        boolean scrolled=focus&&watcher!=null&&watcher.scroll!=recordedScroll;
        boolean due=moved||generation!=recordedGeneration||now-recordedAt>500L;
        long remaining=spacing-(now-recordedAt);
        if(resized||sceneChanged||scrolled||(focus&&moved)||(due&&remaining<=0)){
            recordedScroll=watcher==null?0:watcher.scroll;
            recordedRevision=revision;
            record(root,view,sw,sh,margin,gx,gy,generation,now);
        }else if(due&&!settlePosted){
            settlePosted=true;
            view.postOnAnimationDelayed(()->{settlePosted=false;view.invalidate();},remaining);
        }
        float dx=Math.max(-margin,Math.min(margin,gx-recordedX));
        float dy=Math.max(-margin,Math.min(margin,gy-recordedY));
        drawGlass(canvas, w, h, rTop, rBottom, tint,bend,level,margin,density,blur,dx,dy,view);
        return true;
    }

    private int recordedRevision=-1,recordedScroll;
    private static boolean recordingFeed;
    private static float railTop,railBottom;
    private static final android.graphics.Rect visible=new android.graphics.Rect();

    private static int drawn, videosDrawn;
    /** How many recordings of what is under some glass are being made right now. */
    private static int recordingDepth;
    private static long lastLog;
    private int recordedW, recordedH, recordedGeneration;
    private float recordedX = Float.NaN, recordedY = Float.NaN;
    private long recordedAt;

    /** The least time between two recordings of this piece for a change elsewhere, ms. */
    private long spacing = 48L;
    private boolean settlePosted;
    private float renderScale=.75f;
    private boolean dirty=true,lastBend;
    private float oldDx,oldDy;
    private int oldWidth,oldHeight,oldTint,oldLevel=-1;
    private float oldRadius;
    private int bendLevel=-1;

    private void record(View root, View view, int sw, int sh, int margin, float gx, float gy, int generation, long now) {
        long started = System.nanoTime();
        try {
            recordInner(root, view, sw, sh, margin, gx, gy, generation, now);
        } finally {
            float took = (System.nanoTime() - started) / 1e6f;
            // a slow one is asked for less often, a quick one back to the usual
            spacing = took > 6f ? Math.min(200L, spacing + 32L) : Math.max(48L, spacing - 8L);
            if (took > 6f && now - slowLog > 2000L) {
                slowLog = now;
                android.util.Log.w("MargyTGlass", "slow glass record " + String.format(java.util.Locale.ROOT, "%.1f", took)
                        + " ms on " + view.getClass().getName() + ", " + drawn + " views, " + videosDrawn + " videos, next in " + spacing + " ms");
            }
        }
    }

    // Reference the current player directly. No second walk through the feed per frame.
    // If TikTok ends its video above the rail, continue its bottom edge only in the rail.
    private static final int[] playerAt=new int[2];
    private static boolean videoArea(Canvas c,View owner,View player,float l,float t,float r,float b,boolean rail){
        if(player==null||player.getRootView()!=owner.getRootView()||!player.isShown()
                ||!c.isHardwareAccelerated()||player.getWidth()<1||player.getHeight()<1)return false;
        player.getLocationInWindow(playerAt);
        int x=playerAt[0],y=playerAt[1],end=y+player.getHeight();
        if(x>Math.max(0,l)+2||x+player.getWidth()<Math.min(r,owner.getRootView().getWidth())-2||y>t||end<(rail?t-owner.getHeight()*.8f:b))return false;
        if(!(player instanceof android.view.SurfaceView)&&!(player instanceof android.view.TextureView))return false;
        int saved=c.save();
        try{
            c.clipRect(l,t,r,b);
            c.translate(x,y);
            VideoCopy copy=null;
            if(player instanceof android.view.SurfaceView){
                copy=VideoCopy.of((android.view.SurfaceView)player);
                if(recording!=null&&!recording.contains(copy))recording.add(copy);
                copy.want(owner);
            }
            if(end>t){
                if(copy!=null)copy.draw(c);else player.draw(c);
            }
            if(rail&&end<b){
                c.translate(0,2f*player.getHeight());c.scale(1,-1);
                if(copy!=null)copy.draw(c);else player.draw(c);
            }
            return true;
        }finally{c.restoreToCount(saved);}
    }
    private static final int[] railAt=new int[2];
    static void underRail(Canvas c,View bar){
        if(bar==null||recordingDepth!=0||!available()||!c.isHardwareAccelerated())return;
        View player=GlassVideo.current(bar.getRootView());
        bar.getLocationInWindow(railAt);
        int x=railAt[0],y=railAt[1],saved=c.save();
        try{
            c.translate(-x,-y);
            videoArea(c,bar,player,x,y,x+bar.getWidth(),y+bar.getHeight(),true);
        }catch(RuntimeException ignored){}finally{c.restoreToCount(saved);}
    }
    static void textureFrame(View player){
        Watcher watcher=watcherOf(player.getRootView());
        if(watcher!=null)watcher.refreshVideo();
    }
    private static long slowLog;

    private void recordInner(View root, View view, int sw, int sh, int margin, float gx, float gy, int generation, long now) {
        recordedW = sw; recordedH = sh; recordedX = gx; recordedY = gy; recordedGeneration = generation; recordedAt = now;
        renderScale=volume||NavBar.wears(view)?1f:.75f;
        int width=(int)Math.ceil(sw*renderScale),height=(int)Math.ceil(sh*renderScale);
        source.setPosition(0,0,width,height);
        RecordingCanvas under=source.beginRecording(width,height);
        under.scale(renderScale,renderScale);
        dirty=true;
        // Never a flag that makes other glass draw plain: drawing a view into this recording
        // also records that view's own display list when it is due, and the plain version
        // stayed there and was what the window showed (the top bar, the share sheet and the
        // date window flickered between glass and a flat tint). Glass met inside a recording
        // shows its last picture instead (`recording > 0`).
        recordingDepth++;
        try {
            under.translate(margin - gx, margin - gy);
            areaL = gx - margin; areaT = gy - margin; areaR = gx - margin + sw; areaB = gy - margin + sh;
            videosHeld.clear();
            recording = videosHeld;
            drawn = 0; videosDrawn = 0;
            if(!clearQueued){
                clearQueued=true;
                android.view.Choreographer.getInstance().postFrameCallback(time->{
                    clearQueued=false;
                    videoBranches.clear();
                });
            }
            View underWindow=activityDecor(view);
            View playing=GlassVideo.render(underWindow!=null?underWindow:root);
            recordingBar=NavBar.wears(view);
            recordingFeed=recordingBar&&NavBar.overFeed(view);
            if(recordingFeed){
                view.getLocationInWindow(at);
                railTop=at[1];
                railBottom=railTop+view.getHeight();
                under.clipRect(areaL,railTop,areaR,railBottom);
            }
            activeVideo=playing instanceof android.view.SurfaceView||playing instanceof android.view.TextureView?playing:null;
            if(recordingFeed||volume&&NavBar.glassOverFeed()){
                // Never traverse the activity during a player handoff.
                if(!videoArea(under,view,activeVideo,areaL,areaT,areaR,areaB,recordingFeed)){
                    under.drawColor(0x44101418);
                    if(!settlePosted){
                        settlePosted=true;
                        view.postOnAnimationDelayed(()->{
                            settlePosted=false;recordedRevision=Integer.MIN_VALUE;
                            if(view.isAttachedToWindow()&&view.isShown())view.invalidate();
                        },96);
                    }
                }
            }else behind(root,view,under);
            if (now - lastLog > 3000L) {
                lastLog = now;
                android.util.Log.w("MargyTGlass", "live glass on " + view.getClass().getName() + " " + Math.round(gx) + "," + Math.round(gy)
                        + ": " + drawn + " views under it, " + videosDrawn + " videos");
            }
        } catch (Throwable error) {
            Diary.detail("live glass capture: " + error);
        } finally {
            recordingBar=false;
            recordingFeed=false;
            activeVideo=null;
            recording = null;
            recordingDepth--;
            source.endRecording();
        }
    }

    private void drawGlass(Canvas canvas, float w, float h, float rTop, float rBottom, int tint, boolean bend,
                           int level,int margin,float density,float blur,float dx,float dy,View owner) {
        for(int i=0;i<videosHeld.size();i++)videosHeld.get(i).want(owner);
        blur*=renderScale;
        if (blur != blurNow) {
            blurNow = blur;
            source.setRenderEffect(RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
        }

        int iw = Math.round(w), ih = Math.round(h);
        if(bend&&bendLevel!=GlassTint.refraction()){
            bendLevel=GlassTint.refraction();dirty=true;lastW=-1;
        }
        if(!dirty&&fill.hasDisplayList()&&iw==oldWidth&&ih==oldHeight&&tint==oldTint&&level==oldLevel&&bend==lastBend
                &&rTop==oldRadius&&rBottom==lastBottom&&oldDx==dx&&oldDy==dy){
            canvas.drawRenderNode(fill);
            return;
        }
        if(lastBend!=bend)lastW=-1;
        oldWidth=iw;oldHeight=ih;oldTint=tint;oldLevel=level;lastBend=bend;oldRadius=rTop;oldDx=dx;oldDy=dy;
        fill.setPosition(0, 0, iw, ih);
        float radius = Math.min(rTop, Math.min(w, h) / 2f);
        outline.setRoundRect(0, 0, iw, ih, radius);
        fill.setOutline(outline);
        fill.setClipToOutline(true);
        float thick = Math.max(1f, Math.min(17f * density, Math.min(w, h) * .30f));
        if (bend && android.os.Build.VERSION.SDK_INT >= 33) {
            Lens shaded = lens instanceof Lens ? (Lens) lens : null;
            if (shaded == null) { shaded = new Lens(); shaded.side=volume; lens = shaded; }
            if (w != lastW || h != lastH || rTop != lastTop || rBottom != lastBottom || thick != lastThick || tint != lastTint || level!=lastLevel) {
                lastW = w; lastH = h; lastTop = rTop; lastBottom = rBottom; lastThick = thick; lastTint = tint; lastLevel=level;
                float rt = Math.min(rTop, h / 2f), rb = Math.min(rBottom, h / 2f);
                fill.setRenderEffect(shaded.effect(w,h,rt,rb,thick,level,NavBar.bright(tint)>.5f));
            }
        } else {
            lastBottom=rBottom;
            if(!bend)fill.setRenderEffect(null);
            else if(lastLevel!=level||lastTint!=tint||lastW<0){
                lastLevel=level;
                lastTint=tint;
                lastW=w;
                fill.setRenderEffect(toneFilter(level,NavBar.bright(tint)<.5f));
            }
        }
        RecordingCanvas glass = fill.beginRecording(iw, ih);
        try{
            int saved=glass.save();
            glass.translate(-margin-dx,-margin-dy);
            glass.scale(1f/renderScale,1f/renderScale);
            glass.drawRenderNode(source);
            glass.restoreToCount(saved);
            if(!bend)glass.drawColor(tint);
        }finally{fill.endRecording();}
        dirty=false;
        canvas.drawRenderNode(fill);
    }

    /** Kept apart so Android 12 never loads RuntimeShader. */
    private static final class Lens {
        private boolean side;
        private final RuntimeShader shader = new RuntimeShader(SHADER);

        RenderEffect effect(float w, float h, float rTop, float rBottom, float thick,int level,boolean light) {
            float amount=GlassTint.amount(level);
            shader.setFloatUniform("resolution", w, h);
            shader.setFloatUniform("volume",side?1f:0f);
            shader.setFloatUniform("radius", rTop, rTop, rBottom, rBottom);
            shader.setFloatUniform("thickness", thick);
            shader.setFloatUniform("refract_intensity",(1.42f-.22f*amount)*GlassTint.power());
            shader.setFloatUniform("material",amount,light?1f:0f);
            return RenderEffect.createRuntimeShaderEffect(shader, "img");
        }
    }

    private static RenderEffect toneFilter(int level,boolean dark){
        return RenderEffect.createColorFilterEffect(new android.graphics.ColorMatrixColorFilter(GlassTint.matrix(level,dark)));
    }

    static final class Sample {
        private Object lens;
        private boolean simple;
        void apply(View view,int level,boolean dark){
            if(simple){applySimple(view,level,dark);return;}
            try{
                render(view,level,dark);
            }catch(RuntimeException|LinkageError failure){
                simple=true;
                Diary.detail("Glass preview: "+failure);
                applySimple(view,level,dark);
            }
        }

        private void applySimple(View view,int level,boolean dark){
            view.setRenderEffect(null);
            view.getBackground().setColorFilter(new android.graphics.ColorMatrixColorFilter(GlassTint.matrix(level,dark)));
        }

        private void render(View view,int level,boolean dark){
            int w=view.getWidth(),h=view.getHeight();
            if(w<=0||h<=0)return;
            float dp=view.getResources().getDisplayMetrics().density;
            float radius=GlassTint.blur(level)*dp;
            RenderEffect blur=RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP);
            RenderEffect optics;
            if(android.os.Build.VERSION.SDK_INT>=33){
                if(lens==null)lens=new Lens();
                optics=((Lens)lens).effect(w,h,h*.5f,h*.5f,h*.2f,level,!dark);
            }else optics=toneFilter(level,dark);
            view.setRenderEffect(RenderEffect.createChainEffect(optics,blur));
        }
    }

    private static final Matrix SCRATCH = new Matrix();

    /**
     * Everything of the window that is drawn before `target`: at each step down from the root,
     * the parent's background and the children before the one on the way. Views draw through
     * their own render nodes here, so this is a list of references, not a second drawing.
     */
    /** The glass's place in the window being recorded, a little wider for what the edge bends in. */
    private static float areaL, areaT, areaR, areaB;
    /** The video copies the recording being made holds. */
    private static ArrayList<VideoCopy> recording;
    /** The ones this glass's last recording holds: kept coming while the glass is drawn. */
    private final ArrayList<VideoCopy> videosHeld = new ArrayList<>();

    private static void behind(View root, View target, Canvas canvas) {
        // a window of the mod over the app (a sheet, a panel): the app's own window is under it
        View host = activityDecor(target);
        if (host != null && host != root && host.isAttachedToWindow() && host instanceof ViewGroup) {
            int[] a = new int[2], b = new int[2];
            host.getLocationOnScreen(a);
            root.getLocationOnScreen(b);
            int saved = canvas.save();
            canvas.translate(a[0] - b[0], a[1] - b[1]);
            manual(canvas, (ViewGroup) host, a[0] - b[0], a[1] - b[1]);
            canvas.restoreToCount(saved);
        }
        ArrayList<View> chain = new ArrayList<>();
        for (View v = target; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            chain.add(0, v);
            if (v == root) break;
        }
        if (chain.isEmpty() || chain.get(0) != root) return;
        int saved = canvas.save();
        float ox = 0, oy = 0;
        for (int level = 0; level < chain.size() - 1; level++) {
            if (!(chain.get(level) instanceof ViewGroup)) break;
            ViewGroup group = (ViewGroup) chain.get(level);
            View next = chain.get(level + 1);
            Drawable background = group.getBackground();
            if (background != null) background.draw(canvas);
            // a group draws its children by Z first and by place second, as Android does: a bar
            // raised above the feed by its elevation has the feed under it even when the feed
            // comes after it among the children (TikTok's top tabs over the video are that)
            int index = group.indexOfChild(next);
            float z = next.getZ();
            for (int i = 0; i < group.getChildCount(); i++) {
                if (i == index) continue;
                View other = group.getChildAt(i);
                float oz = other.getZ();
                if (oz < z || (oz == z && i < index)) child(canvas, group, other, ox, oy);
            }
            float dx = next.getLeft() - group.getScrollX(), dy = next.getTop() - group.getScrollY();
            canvas.translate(dx, dy);
            ox += dx + next.getTranslationX();
            oy += dy + next.getTranslationY();
            Matrix matrix = next.getMatrix();
            if (!matrix.isIdentity()) canvas.concat(matrix);
        }
        canvas.restoreToCount(saved);
    }

    /** The activity's window a view of a dialog or a popup belongs to, or null. */
    private static View activityDecor(View view) {
        android.content.Context context = view.getContext();
        for (int i = 0; i < 12 && context instanceof android.content.ContextWrapper; i++) {
            if (context instanceof android.app.Activity) {
                android.view.Window window = ((android.app.Activity) context).getWindow();
                return window == null ? null : window.getDecorView();
            }
            android.content.Context next = ((android.content.ContextWrapper) context).getBaseContext();
            if (next == context) break;
            context = next;
        }
        return null;
    }

    /** Whether a view at `x`,`y` in the window, as big as it is, reaches the glass. */
    private static boolean reaches(View view, float x, float y) {
        return x < areaR && x + view.getWidth() > areaL && y < areaB && y + view.getHeight() > areaT;
    }

    /** `group` lies at `ox`,`oy` in the window; one of its children is drawn, if it reaches the glass. */
    private static void child(Canvas canvas, ViewGroup group, View child, float ox, float oy) {
        if (child.getVisibility() != View.VISIBLE || child.getAlpha() <= 0.01f
                || child.getWidth() <= 0 || child.getHeight() <= 0) return;
        float cx = ox + child.getLeft() - group.getScrollX() + child.getTranslationX();
        float cy = oy + child.getTop() - group.getScrollY() + child.getTranslationY();
        boolean pager=recordingFeed&&GlassStrip.pager(child.getId())&&child instanceof ViewGroup;
        boolean page=recordingFeed&&GlassStrip.pager(group.getId());
        boolean media=child instanceof android.view.SurfaceView||child instanceof android.view.TextureView;
        if(!reaches(child,cx,cy))return;
        if(recordingFeed){
            if(page&&!pager&&!GlassStrip.crossing(cy,cy+child.getHeight(),railTop))return;
            if(media){
                if(!GlassStrip.intersects(cx,cy,cx+child.getWidth(),cy+child.getHeight(),areaL,railTop,areaR-areaL,railBottom-railTop))return;
                if(!child.getGlobalVisibleRect(visible))return;
                if(child instanceof android.view.TextureView&&!((android.view.TextureView)child).isAvailable())return;
            }
        }else if(media&&(recordingBar||activeVideo!=null)&&child!=activeVideo)return;
        int saved = canvas.save();
        canvas.translate(child.getLeft() - group.getScrollX(), child.getTop() - group.getScrollY());
        Matrix matrix = child.getMatrix();
        if (!matrix.isIdentity()) canvas.concat(matrix);
        float end=child.getHeight();
        if(pager&&Math.abs(cy+end-railTop)<=2)end=railBottom-cy;
        if((group.getClipChildren()||media||page)&&!canvas.clipRect(0,0,child.getWidth(),end)){
            canvas.restoreToCount(saved);
            return;
        }
        if(recordingFeed&&child.getClipBounds(visible)&&!canvas.clipRect(visible)){
            canvas.restoreToCount(saved);
            return;
        }
        if (child instanceof android.view.SurfaceView) {
            // never the SurfaceView itself: in an ordinary drawing it is a see-through hole,
            // and drawing its render node a second time moved the video's layer about.
            // Its picture comes from a copy of its frames instead.
            VideoCopy copy = VideoCopy.of((android.view.SurfaceView) child);
            copy.draw(canvas);
            if (recording != null && !recording.contains(copy)) recording.add(copy);
            videosDrawn++;
            canvas.restoreToCount(saved);
            return;
        }
        if (child.getAlpha() < 0.99f) {
            canvas.saveLayerAlpha(0, 0, child.getWidth(), child.getHeight(), Math.round(child.getAlpha() * 255f));
        }
        // a branch with a video in it (looked for here, every time, not taken from a list that
        // can be a moment old) is taken apart by hand; any other is drawn whole, by reference
        if (child instanceof ViewGroup && (pager||page||anyVideo((ViewGroup)child))) manual(canvas, (ViewGroup) child, cx, cy);
        else child.draw(canvas);
        drawn++;
        canvas.restoreToCount(saved);
    }

    /** A group with a video in it, taken apart by hand so the video's own view is never drawn. */
    private static void manual(Canvas canvas, ViewGroup group, float ox, float oy) {
        Drawable background = group.getBackground();
        if (background != null) background.draw(canvas);
        int count = group.getChildCount();
        boolean sorted=true;
        for(int i=1;i<count;i++){
            if(group.getChildAt(i-1).getZ()>group.getChildAt(i).getZ()){sorted=false;break;}
        }
        if(sorted){
            for(int i=0;i<count;i++)child(canvas,group,group.getChildAt(i),ox,oy);
            return;
        }
        Integer[] order = new Integer[count];
        for (int i = 0; i < count; i++) order[i] = i;
        final ViewGroup g = group;
        java.util.Arrays.sort(order, (x, y) -> {
            int byZ = Float.compare(g.getChildAt(x).getZ(), g.getChildAt(y).getZ());
            return byZ != 0 ? byZ : Integer.compare(x, y);
        });
        for (Integer i : order) child(canvas, group, group.getChildAt(i), ox, oy);
    }

    /**
     * A SurfaceView anywhere in `group`, under the glass or not. One that is in the branch but
     * not under the glass still must never be drawn here: a SurfaceView places its picture
     * where its view was last drawn, and drawn into another window (a sheet over the feed)
     * the video jumped between the two.
     */
    private static View activeVideo;
    private static boolean recordingBar;
    private static boolean clearQueued;
    private static final java.util.IdentityHashMap<ViewGroup,Boolean> videoBranches=new java.util.IdentityHashMap<>();

    private static boolean anyVideo(ViewGroup group){
        Boolean known=videoBranches.get(group);
        if(known!=null)return known;
        boolean contains=false;
        for(int i=0;i<group.getChildCount();i++){
            View child=group.getChildAt(i);
            if(child.getVisibility()!=View.VISIBLE||child.getWidth()<=0||child.getHeight()<=0)continue;
            if(child instanceof android.view.SurfaceView||child instanceof android.view.TextureView
                    ||(child instanceof ViewGroup&&(GlassStrip.pager(child.getId())||anyVideo((ViewGroup)child)))){
                contains=true;
                break;
            }
        }
        videoBranches.put(group,contains);
        return contains;
    }

    private static Media mediaOf(View root) {
        Watcher watcher = watcherOf(root);
        if (watcher == null) {
            watcher = new Watcher();
            root.setTag(WATCHER, watcher);
            ViewTreeObserver observer = root.getViewTreeObserver();
            observer.addOnGlobalLayoutListener(watcher);
            observer.addOnScrollChangedListener(watcher);
        }
        return watcher.media(root);
    }

    private static boolean inside(View view, View group) {
        for (Object up = view.getParent(); up instanceof View; up = ((View) up).getParent()) if (up == group) return true;
        return false;
    }

    /** What in a window has a picture worth bending: videos, and pictures that are not one colour. */
    static final class Media {
        final ArrayList<android.view.SurfaceView> videos = new ArrayList<>();
        final ArrayList<View> pictures = new ArrayList<>();
        final int[] spot=new int[2];
        long at;

        void find(View root) {
            videos.clear();
            pictures.clear();
            at = android.os.SystemClock.uptimeMillis();
            // the video TikTok is playing is known by name: it is never missed, however big the screen
            View playing = GlassVideo.render(root);
            if (playing instanceof android.view.SurfaceView) { videos.add((android.view.SurfaceView) playing); pictures.add(playing); }
            long started = System.nanoTime();
            int[] budget = {30000};
            walk(root, budget);
            float took = (System.nanoTime() - started) / 1e6f;
            if (took > 4f) android.util.Log.w("MargyTGlass", "slow media scan " + String.format(java.util.Locale.ROOT, "%.1f", took)
                    + " ms, " + (30000 - budget[0]) + " views, " + pictures.size() + " pictures");
        }

        private void walk(View view, int[] budget) {
            if (budget[0]-- <= 0 || view.getVisibility() != View.VISIBLE || view.getWidth() <= 0 || view.getHeight() <= 0) return;
            if (view instanceof android.view.SurfaceView) {
                if (!videos.contains(view)) { videos.add((android.view.SurfaceView) view); pictures.add(view); }
                return;
            }
            if (view instanceof android.view.TextureView) { pictures.add(view); return; }
            if (view instanceof android.widget.ImageView) {
                Drawable shown = ((android.widget.ImageView) view).getDrawable();
                float d = view.getResources().getDisplayMetrics().density;
                if (shown != null && !(shown instanceof android.graphics.drawable.ColorDrawable)
                        && view.getWidth() >= 40 * d && view.getHeight() >= 40 * d) pictures.add(view);
                return;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) walk(group.getChildAt(i), budget);
            }
        }
    }

    /**
     * Whether anything with a picture is under this piece of glass. Over a page of one colour
     * there is nothing to blur or bend, and the glass is drawn as a tint, at no cost: the
     * comments, a card in a list, a button. A window of the mod over the app always has the
     * app under it. Asked at most twice a second for each piece.
     */
    static boolean worthIt(View view, float left, float top, float w, float h) {
        View root = view.getRootView();
        if (root == null) return false;
        View host = activityDecor(view);
        if (host != null && host != root) return true;
        Media media=mediaOf(root);
        int[] spot=media.spot;
        view.getLocationInWindow(spot);
        float gl = spot[0] + left - 8, gt = spot[1] + top - 8, gr = gl + w + 16, gb = gt + h + 16;
        for(int i=0;i<media.pictures.size();i++){
            View picture=media.pictures.get(i);
            if(picture==null||picture==view||!picture.isShown()||inside(picture,view))continue;
            if(NavBar.wears(view)&&(picture instanceof android.view.SurfaceView||picture instanceof android.view.TextureView)
                    &&picture!=GlassVideo.render(root))continue;
            picture.getLocationInWindow(spot);
            if (spot[0] < gr && spot[0] + picture.getWidth() > gl && spot[1] < gb && spot[1] + picture.getHeight() > gt) return true;
        }
        return false;
    }

    /**
     * Copies of one SurfaceView's frames, small (a blur needs little), about twenty a second
     * and only while some glass has drawn it in the last moment. Each copy is put into a
     * render node of its own, which the glass's recording holds: a new frame needs no new
     * recording, only a frame of the window, which is asked for.
     */
    private static final class VideoCopy implements android.view.PixelCopy.OnPixelCopyFinishedListener {
        private static final WeakHashMap<android.view.SurfaceView, VideoCopy> ALL = new WeakHashMap<>();
        private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());
        // Preserve the short rail at display resolution, cap larger copies by area.
        static int copyWidth(int width,int height){
            if(width<1||height<1)return 1;
            return Math.min(width,Math.min(1080,Math.max(1,(int)Math.sqrt(360000.0*width/height))));
        }
        final java.lang.ref.WeakReference<android.view.SurfaceView> view;
        final RenderNode node = new RenderNode("margyt-glass-video");
        final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
        android.graphics.Bitmap bitmap;
        long wanted;
        boolean busy, scheduled;

        VideoCopy(android.view.SurfaceView view) {
            this.view = new java.lang.ref.WeakReference<>(view);
        }

        static VideoCopy of(android.view.SurfaceView view) {
            VideoCopy copy = ALL.get(view);
            if (copy == null) { copy = new VideoCopy(view); ALL.put(view, copy); }
            return copy;
        }

        final WeakHashMap<View,Long> owners=new WeakHashMap<>();
        private long next;
        private int frameGeneration=-1;
        private android.graphics.Bitmap spare;
        private android.view.Surface copiedSurface;
        private final Runnable takeFrame=this::take;
        private boolean asleep;
        // PixelCopy callbacks run on MAIN. Share a single slot across recycled players.
        private static VideoCopy inFlight;
        private final android.graphics.Rect crop=new android.graphics.Rect();
        private final int[] location=new int[2];
        private int pendingTop,copiedTop=-1;
        private int cropTop(android.view.SurfaceView player,long now){
            player.getLocationInWindow(location);
            int bottom=location[1]+player.getHeight(),top=player.getHeight();
            for(java.util.Map.Entry<View,Long> entry:owners.entrySet()){
                View v=entry.getKey();
                if(v==null||!v.isShown()||now-entry.getValue()>550)continue;
                if(!NavBar.overFeed(v)&&!(v instanceof MoonVolume))return 0;
                if(v.getRootView()!=player.getRootView())return 0;
                v.getLocationInWindow(location);
                // Include both the refracting edge and any mirrored rail area.
                int extent=Math.abs(bottom-location[1])+v.getHeight()+Math.round(32*v.getResources().getDisplayMetrics().density);
                top=Math.min(top,Math.max(0,player.getHeight()-extent));
            }
            return top==player.getHeight()?0:(top/64)*64;
        }
        private boolean visibleOwner(){
            for(View v:owners.keySet())if(v!=null&&v.isAttachedToWindow()&&v.isShown()&&v.getWindowVisibility()==View.VISIBLE)return true;
            return false;
        }

        void want(View owner) {
            wanted=android.os.SystemClock.uptimeMillis();
            owners.put(owner,wanted);
            if(!scheduled&&!busy){
                scheduled=true;
                MAIN.postDelayed(takeFrame,Math.max(0,next-wanted));
            }
        }

        /** The last copy that came out, of whichever video: drawn while a new one has none yet. */
        void draw(Canvas canvas){
            android.view.SurfaceView source=view.get();
            if(source==null)return;
            int w=source.getWidth(),h=source.getHeight();
            if(node.getWidth()!=w||node.getHeight()!=h||frameGeneration!=GlassVideo.generation()||source.getHolder().getSurface()!=copiedSurface||!node.hasDisplayList()){
                frameGeneration=-1;
                node.setPosition(0,0,w,h);
                node.beginRecording(w,h);
                node.endRecording();
            }
            canvas.drawRenderNode(node);
        }

        private void take() {
            scheduled = false;
            android.view.SurfaceView source = view.get();
            long now=android.os.SystemClock.uptimeMillis();
            if(source==null||busy||!source.isAttachedToWindow()||!source.isShown()||source.getWindowVisibility()!=View.VISIBLE
                    ||(!asleep&&now-wanted>550)||!Design.frosted()||!available()||!visibleOwner())return;
            android.view.Surface surface=source.getHolder().getSurface();
            if(surface==null||!surface.isValid()||source.getWidth()<=0||source.getHeight()<=0)return;
            int gen=GlassVideo.generation();
            View current=GlassVideo.current(source.getRootView());
            if(current!=null&&source!=current&&NavBar.glassOverFeed())return;
            if(inFlight!=null){later(16);return;}
            int top=cropTop(source,now);
            if(frameGeneration==gen&&copiedTop==top&&copiedSurface==surface&&current==source&&!GlassVideo.playing()){
                asleep=true;
                later(350L);
                return;
            }
            if(asleep){
                asleep=false;
                for(java.util.Map.Entry<View,Long> owner:owners.entrySet())owner.setValue(now);
            }
            android.graphics.Rect bounds=source.getHolder().getSurfaceFrame();
            if(bounds==null||bounds.isEmpty()){later(80);return;}
            int from=Math.min(bounds.height()-1,Math.round(bounds.height()*(top/(float)source.getHeight())));
            crop.set(0,from,bounds.width(),bounds.height());
            pendingTop=top;
            int rows=source.getHeight()-top;
            int width=copyWidth(source.getWidth(),rows);
            int h=Math.max(1,Math.round(width*rows/(float)source.getWidth()));
            if(bitmap==null||bitmap.getHeight()!=h||bitmap.getWidth()!=width)
                bitmap=android.graphics.Bitmap.createBitmap(width,h,android.graphics.Bitmap.Config.ARGB_8888);
            busy=true;
            startedAt=now;
            pendingSurface=surface;
            pendingGeneration=gen;
            try{
                inFlight=this;
                android.view.PixelCopy.request(source,crop,bitmap,this,MAIN);
            }catch(RuntimeException error){
                inFlight=null;busy=false;
                later(160L);
            }
        }

        private long startedAt;
        private android.view.Surface pendingSurface;
        private int pendingGeneration;

        @Override public void onPixelCopyFinished(int result){
            if(inFlight==this)inFlight=null;
            busy=false;
            android.view.SurfaceView source=view.get();
            if(source==null||!source.isAttachedToWindow()||!source.isShown())return;
            if(result!=android.view.PixelCopy.SUCCESS||source.getHolder().getSurface()!=pendingSurface
                    ||pendingGeneration!=GlassVideo.generation()||source.getWidth()<=0||source.getHeight()<=0){
                later(160L);
                return;
            }
            if(source.getHeight()<=pendingTop){later(33);return;}
            copiedTop=pendingTop;
            frameGeneration=pendingGeneration;
            copiedSurface=pendingSurface;
            int width=source.getWidth(),height=source.getHeight();
            node.setPosition(0,0,width,height);
            RecordingCanvas canvas=node.beginRecording(width,height);
            try{
                canvas.translate(0,copiedTop);
                canvas.scale(width/(float)bitmap.getWidth(),(height-copiedTop)/(float)bitmap.getHeight());
                canvas.drawBitmap(bitmap,0,0,paint);
            }finally{node.endRecording();}
            android.graphics.Bitmap old=spare;
            spare=bitmap;
            bitmap=old;
            long time=android.os.SystemClock.uptimeMillis();
            for(java.util.Iterator<java.util.Map.Entry<View,Long>> iter=owners.entrySet().iterator();iter.hasNext();){
                java.util.Map.Entry<View,Long> entry=iter.next();
                View owner=entry.getKey();
                if(owner==null||!owner.isAttachedToWindow()||!owner.isShown()||time-entry.getValue()>550L)iter.remove();
                else {
                    Watcher watcher=watcherOf(owner.getRootView());
                    if(watcher!=null&&(NavBar.overFeed(owner)||owner instanceof MoonVolume))watcher.refreshVideo();
                    else owner.postInvalidateOnAnimation();
                }
            }
            if(!owners.isEmpty())later(Math.max(0L,33L-(time-startedAt)));
        }

        private void later(long delay){
            if(!scheduled){
                next=android.os.SystemClock.uptimeMillis()+delay;
                scheduled=true;
                MAIN.postDelayed(takeFrame,delay);
            }
        }
    }

    private static final int WATCHER = 0x7e0c0641;

    private static Watcher watcherOf(View root) {
        Object held = root == null ? null : root.getTag(WATCHER);
        return held instanceof Watcher ? (Watcher) held : null;
    }

    /**
     * Whenever the window draws a frame, every piece of glass in it is drawn again: a video
     * frame or a list moving under it is a frame of the window, and the glass follows it.
     * A window that does not draw costs nothing.
     */
    private static void watch(View root, View glass) {
        Watcher watcher = watcherOf(root);
        if (watcher == null) {
            watcher = new Watcher();
            root.setTag(WATCHER, watcher);
            ViewTreeObserver observer = root.getViewTreeObserver();
            observer.addOnGlobalLayoutListener(watcher);
            observer.addOnScrollChangedListener(watcher);
        }
        watcher.glass.put(glass, Boolean.TRUE);
    }

    /**
     * The screen was laid out or scrolled: what is under the glass is recorded again on the
     * next frame. Nothing is asked of a window that is still.
     */
    private static final class Watcher implements ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnScrollChangedListener {
        final WeakHashMap<View, Boolean> glass = new WeakHashMap<>();
        int generation,scroll;
        boolean all;
        void refreshVideo(){redraw();}

        private final Media media = new Media();

        Media media(View root) {
            if (android.os.SystemClock.uptimeMillis() - media.at > 2000L) media.find(root);
            return media;
        }

        @Override public void onGlobalLayout() { changed(); }

        @Override public void onScrollChanged() {
            if(!Design.frosted())return;
            scroll++;
            changed();
        }

        void changed() {
            if (!Design.frosted()) return;
            generation++;all=true;
            redraw();
        }

        private boolean queued;
        private final android.view.Choreographer.FrameCallback redrawNext=time->{
            queued=false;
            boolean every=all;all=false;
            if(!Design.frosted())return;
            for(View view:glass.keySet()){
                if(view!=null&&view.isAttachedToWindow()&&view.isShown()
                        &&(every||view instanceof MoonVolume||NavBar.overFeed(view)))view.invalidate();
            }
        };
        void redraw(){
            if(!queued&&!glass.isEmpty()){
                queued=true;
                android.view.Choreographer.getInstance().postFrameCallback(redrawNext);
            }
        }
    }
}
