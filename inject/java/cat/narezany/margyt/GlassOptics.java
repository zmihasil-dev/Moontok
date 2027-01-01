package cat.narezany.margyt;

import android.graphics.*;
import android.os.Build;
import android.view.View;

/** QWEA0's optical model with reusable shader state and one backdrop per window. */
final class GlassOptics {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF local = new RectF();
    private final Matrix transform = new Matrix();
    private final int[] point = new int[2];
    private Lens lens;
    private final int[] origin=new int[2];
    private Bitmap wallpaper;
    private BitmapShader photo;
    private boolean plain;
    private LinearGradient surface;
    private float materialHeight;
    private int materialColour;
    // A neutral optical surface for a wall with no image. Never paint the wall itself.
    private Shader neutral(float h,int colour){
        if(surface==null||materialHeight!=h||materialColour!=colour){
            materialColour=colour;materialHeight=h;
            int base=colour|0xff000000;
            boolean dark=NavBar.bright(base)<.5f;
            surface=new LinearGradient(0,0,0,Math.max(1,h),
                new int[]{Expressive.mix(base,0xffffffff,dark?.065f:.06f),
                    Expressive.mix(base,dark?0xffffffff:0xff000000,.012f),
                    Expressive.mix(base,0xff000000,dark?.12f:.095f),
                    Expressive.mix(base,0xffffffff,dark?.035f:.025f)},
                new float[]{0,.32f,.78f,1},Shader.TileMode.CLAMP);
        }
        return surface;
    }
    private boolean field(Canvas canvas,View v,RectF rect,float top,float bottom,int colour,float press,float dp){
        GlassField page=GlassField.behind(v);
        if(page==null)return false;
        page.locate(v,point,origin);
        float x=point[0]+rect.left,y=point[1]+rect.top;
        Bitmap image=page.image;
        boolean usePhoto=image!=null&&!image.isRecycled()&&page.opacity>0&&y>=page.photoTop-1;
        if(wallpaper!=image){
            wallpaper=image;photo=null;
        }
        Shader source;
        if(!usePhoto){
            source=neutral(local.height(),colour);
            transform.reset();
        }else{
            if(photo==null){
                photo=new BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
                if(Build.VERSION.SDK_INT>=33)Lens.filter(photo);
            }
            float width=page.getBounds().width(),height=page.getBounds().height()-page.photoTop;
            float scale=Math.max(width/image.getWidth(),height/image.getHeight());
            transform.setScale(scale,scale);
            transform.postTranslate((width-image.getWidth()*scale)/2-x,
                    page.photoTop+(height-image.getHeight()*scale)/2-y);
            source=photo;
        }
        source.setLocalMatrix(transform);
        if(!plain&&Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()){
            try{
                if(lens==null)lens=new Lens();
                lens.paint(canvas,source,local.width(),local.height(),top,bottom,colour,press,dp,
                        usePhoto?page.opacity/255f:1f);
                return true;
            }catch(RuntimeException|LinkageError bad){
                plain=true;lens=null;Diary.note("Glass field: "+bad.toString());
            }
        }
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setShader(source);
        canvas.drawRoundRect(local,top,top,paint);
        paint.setShader(null);paint.setColor((colour&0xffffff)|((usePhoto?Math.max(60,255-page.opacity):24)<<24));
        canvas.drawRoundRect(local,top,top,paint);
        return true;
    }
    private boolean failed;
    private Integer surfaceColour;
    private boolean surfaceDark;
    private LinearGradient shine;
    private float shineWidth,shineHeight;
    private boolean acrylic;

    private Shader edge(){
        if(shine==null||shineWidth!=local.width()||shineHeight!=local.height()||acrylic!=Design.fluent()){
            shineWidth=local.width();
            shineHeight=local.height();
            acrylic=Design.fluent();
            shine=new LinearGradient(0,0,shineWidth*.22f,shineHeight,acrylic
                    ?new int[]{0x30ffffff,0x10ffffff}
                    :new int[]{0x64ffffff,0x06ffffff,0x31ffffff},null,Shader.TileMode.CLAMP);
        }
        return shine;
    }

    void draw(Canvas canvas, View view, RectF bounds, float top, float bottom, int colour, float press) {
        float density = view.getResources().getDisplayMetrics().density;
        if (Color.alpha(colour) < 255) {
            // taken again when TikTok's theme turns: a card colour kept from the other theme
            // painted a light screen's glass dark
            boolean dark = Themes.isDark();
            if (surfaceColour == null || surfaceDark != dark) { surfaceColour = Skin.remembered(view.getContext()).card; surfaceDark = dark; }
            float alpha = Color.alpha(colour) / 255f;
            colour = Color.rgb(Math.round(Color.red(colour)*alpha+Color.red(surfaceColour)*(1-alpha)),
                    Math.round(Color.green(colour)*alpha+Color.green(surfaceColour)*(1-alpha)),
                    Math.round(Color.blue(colour)*alpha+Color.blue(surfaceColour)*(1-alpha)));
        }
        int save = canvas.save();
        canvas.translate(bounds.left,bounds.top);
        local.set(0,0,bounds.width(),bounds.height());
        float maxR=Math.min(local.width(),local.height())*.5f;
        top=Math.min(top,maxR); bottom=Math.min(bottom,maxR);
        if(Design.fluent()){top=Math.min(top,density*Design.style().card);bottom=Math.min(bottom,density*Design.style().card);}
        if(Design.glass() && !NavBar.wears(view) && !GlassBackdrop.capturing && field(canvas,view,bounds,top,bottom,colour,press,density)){
            if(top==bottom)rim(canvas,top,density,press);
            canvas.restoreToCount(save);
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        boolean nav=Design.glass()&&NavBar.wears(view);
        boolean available=!(view.getContext() instanceof SettingsActivity)&&!failed&&canvas.isHardwareAccelerated()&&LiveGlass.available();

        if (!nav && now - probedAt > 500L && available) {
            probedAt = now;
            boolean now_ = false;
            try { now_ = LiveGlass.worthIt(view, bounds.left, bounds.top, local.width(), local.height()); }
            catch (Throwable ignored) { }
            // live once is live until it has been plain for a while: one look that missed the
            // video used to drop the glass to a tint and back (the top bar "fought for its life")
            if (now_) { worth = true; misses = 0; }
            else if (++misses >= 6) worth = false;
        }
        if ((nav||worth)&&available) {
            try {
                if (live == null) live = new LiveGlass();
                int tint=Design.fluent()?(colour&0xffffff)|0x99000000:colour;
                if (live.draw(canvas, view, bounds.left, bounds.top, local.width(), local.height(), top, bottom,
                        tint, !Design.fluent())) {
                    rim(canvas, top, density, press);
                    if(Design.fluent())veil(canvas,view,top,bottom,density,colour);
                    canvas.restoreToCount(save);
                    return;
                }
            } catch (Throwable error) {
                failed = true;
                Diary.note("liquid glass: " + error);
                android.util.Log.e("MargyTGlass", "Live glass could not be rendered", error);
            }
        }
        if(Design.glass()&&!plain&&Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated()){
            try{
                if(lens==null)lens=new Lens();
                lens.paint(canvas,neutral(local.height(),colour),local.width(),local.height(),top,bottom,colour,press,density,1);
                canvas.restoreToCount(save);
                return;
            }catch(RuntimeException|LinkageError bad){plain=true;lens=null;Diary.note("Glass lens: "+bad);}
        }
        // Older devices still get the same controls, readable tint and directional rim.
        paint.setShader(null); paint.setStyle(Paint.Style.FILL);
        paint.setColor(Design.fluent()?(colour&0xffffff)|0x30000000:GlassTint.fallback(NavBar.bright(colour)<.5f,GlassTint.get()));
        canvas.drawRoundRect(local,top,top,paint);
        if(Design.glass()){
            if(top==bottom)rim(canvas,top,density,press);
            veil(canvas,view,top,bottom,density,colour);
            canvas.restoreToCount(save);
            return;
        }
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,density*.65f));
        paint.setShader(edge());
        local.inset(density*.4f,density*.4f);canvas.drawRoundRect(local,top,top,paint);
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);
        local.inset(-density*.4f,-density*.4f);veil(canvas,view,top,bottom,density,colour);
        canvas.restoreToCount(save);
    }

    private LiveGlass live;
    private long probedAt;
    private boolean worth;
    private int misses;

    /** The lit edge of the glass: brighter at the top left, where the light comes from. */
    private void rim(Canvas canvas, float radius, float density, float press) {
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, density * .65f));
        paint.setShader(edge());
        local.inset(density * .4f, density * .4f);
        float r = Math.min(radius, local.height() / 2f);
        canvas.drawRoundRect(local, r, r, paint);
        local.inset(-density * .4f, -density * .4f);
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        if (press > 0f) {
            paint.setColor(Color.argb(Math.round(press * 28), 255, 255, 255));
            canvas.drawRoundRect(local, radius, radius, paint);
        }
    }

    private final Path veilPath = new Path();
    private final float[] veilRadii = new float[8];
    /**
     * A layer of the page's colour over the glass, under what the surface holds, so that
     * words on it can be read. Fluent always has it: Microsoft's acrylic is a tinted
     * material, not a clear one. Liquid glass keeps the small things clear (buttons,
     * the tab bar) and lays it only under the big ones, the cards and sheets with text.
     */
    private void veil(Canvas canvas, View view, float top, float bottom, float density, int surface) {
        float w = local.width(), h = local.height();
        boolean big = h >= density * 120 && w >= view.getResources().getDisplayMetrics().widthPixels * .55f;
        if (!Design.fluent() && !big) return;
        int page = Design.pageColour(view.getContext());
        // the surface's own colour knows which theme it is in; a remembered page may not
        if ((NavBar.bright(page) < .5f) != (NavBar.bright(surface | 0xFF000000) < .5f)) page = surface;
        float amount = Design.fluent() ? (big ? .76f : .66f) : .5f;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((page & 0xffffff) | (Math.round(amount * 255f) << 24));
        veilRadii[0] = veilRadii[1] = veilRadii[2] = veilRadii[3] = top;
        veilRadii[4] = veilRadii[5] = veilRadii[6] = veilRadii[7] = bottom;
        veilPath.reset();
        veilPath.addRoundRect(local, veilRadii, Path.Direction.CW);
        canvas.drawPath(veilPath, paint);
    }

    /** Kept in a separate class so Android 6–12 never loads RuntimeShader. */
    static final class Lens {
        static void filter(BitmapShader image){image.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);}
        private final RuntimeShader shader=new RuntimeShader(GlassShader.LENS);
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] hsv=new float[3];
        void paint(Canvas canvas,Shader input,float w,float h,float top,float bottom,int colour,float press,float dp,float opacity){
            shader.setInputShader("content",input);
            float frost=GlassTint.amount(GlassTint.get());
            float shortSide=Math.min(w,h);
            shader.setFloatUniform("margin",0);
            shader.setFloatUniform("viewSize",w,h);
            shader.setFloatUniform("shape1",w/2,h/2,w/2,h/2);
            // Extend a joined edge outside its own view to avoid a second outline.
            float before=top==0&&bottom>0?dp*32:0,after=bottom==0&&top>0?dp*32:0;
            shader.setFloatUniform("shape1L",w/2,(h+after-before)/2,w/2,(h+after+before)/2);
            shader.setFloatUniform("radii1",top,top,bottom,bottom);
            shader.setFloatUniform("shape2",0,0,0,0);shader.setFloatUniform("radius2",0);shader.setFloatUniform("blendK",0);
            shader.setFloatUniform("bevel",Math.max(1f,Math.min(dp*22,shortSide*.34f)));
            shader.setFloatUniform("refractPx",Math.min(dp*21,shortSide*.35f)*Design.style().refraction*GlassTint.power());
            shader.setFloatUniform("refractDir",-1);
            shader.setFloatUniform("rimSoft",0);
            shader.setFloatUniform("sampleLo",-dp*48,-dp*48);
            shader.setFloatUniform("sampleHi",w+dp*48,h+dp*48);
            shader.setFloatUniform("dispersion",input instanceof LinearGradient?0:Design.style().dispersion);
            float tx=press>0?Math.max(-1,Math.min(1,viewTouchX)):0;
            float ty=press>0?Math.max(-1,Math.min(1,viewTouchY)):0;
            shader.setFloatUniform("lightDir",-.7071f+tx*.16f,-.7071f+ty*.16f);
            shader.setFloatUniform("specStrength",.62f+press*.28f);
            shader.setFloatUniform("rimBandMax",Math.max(2,Math.min(dp*4,h*.12f)));

            shader.setFloatUniform("tintColor",Color.red(colour)/255f,Color.green(colour)/255f,Color.blue(colour)/255f,Math.max(1-opacity,.075f+frost*.26f));
            shader.setFloatUniform("adaptiveTint",0);
            Color.colorToHSV(colour,hsv);
            shader.setFloatUniform("glassTint",Color.red(colour)/255f,Color.green(colour)/255f,Color.blue(colour)/255f,hsv[1]>.28f?.32f:.05f);
            shader.setFloatUniform("dimAmount",0);shader.setFloatUniform("satFactor",1.12f);
            shader.setFloatUniform("press",press);
            shader.setFloatUniform("touchPos",w*(.5f+tx*.5f),h*(.5f+ty*.5f));
            shader.setFloatUniform("touchAmp",press*.75f);
            paint.setShader(shader);canvas.drawRect(0,0,w,h,paint);
        }
    }
    static float viewTouchX,viewTouchY;
}
