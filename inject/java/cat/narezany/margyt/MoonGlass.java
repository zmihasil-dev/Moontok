package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

/** Floating controls only sample the settings column, a sibling subtree. */
final class MoonGlass extends Drawable {
    private final View host, source;
    private final int fill, page;
    private final float radius, dp;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area=new RectF();
    private final Path clip=new Path();
    private final int[] a=new int[2], b=new int[2];
    private final boolean dark;
    private LinearGradient edge;
    private Object layer;
    private boolean failed;
    private int opacity=255;
    private boolean windowPane,clear,pressed;
    private boolean windowBlur;
    private LiveGlass windowGlass;
    private static boolean blurEnabled(android.view.Window window){
        if(Build.VERSION.SDK_INT<31||window==null)return false;
        try{return window.getWindowManager().isCrossWindowBlurEnabled();}
        catch(RuntimeException|LinkageError unavailable){return false;}
    }
    private Object refraction;
    private boolean disabled;
    // Keep shader work local to a small pressed control. Never filter the feed.
    private void refract(){
        if(GlassFlow.owns(host))return;
        if(GlassTint.refraction()==0&&refraction!=null)((TouchLens)refraction).stop();
        if(GlassTint.refraction()==0||Build.VERSION.SDK_INT<33||disabled||windowPane||source!=null)return;
        try{
            if(!pressed){
                if(refraction!=null)((TouchLens)refraction).stop();
                return;
            }
            if(!host.isHardwareAccelerated()||!host.isClickable()||host.getHeight()>dp*125
                ||!Motion.enabled(host.getContext()))return;
            if(refraction==null)refraction=new TouchLens(host);
            ((TouchLens)refraction).at(Float.isNaN(touchX)?area.centerX():touchX,
                    Float.isNaN(touchX)?area.centerY():touchY,Math.min(62*dp,host.getHeight()*.9f));
        }catch(RuntimeException|LinkageError failure){disabled=true;refraction=null;}
    }
    private static final class TouchLens implements View.OnAttachStateChangeListener {
        private final View view;
        private final RuntimeShader shader=new RuntimeShader(KyantLens.TOUCH);
        private boolean active;
        TouchLens(View v){view=v;}
        void at(float x,float y,float radius){
            shader.setFloatUniform("center",x,y);
            shader.setFloatUniform("halfSize",Math.min(radius,view.getWidth()*.48f),Math.min(radius*.52f,view.getHeight()*.47f));
            shader.setFloatUniform("limit",view.getWidth()-.5f,view.getHeight()-.5f);
            shader.setFloatUniform("strength",GlassTint.power());
            view.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader,"content"));
            if(!active)view.addOnAttachStateChangeListener(this);
            active=true;
        }
        void stop(){
            if(!active)return;
            view.setRenderEffect(null);view.removeOnAttachStateChangeListener(this);active=false;
        }
        public void onViewAttachedToWindow(View v){}
        public void onViewDetachedFromWindow(View v){stop();}
    }
    private float touchX=Float.NaN,touchY;
    private long release;
    private final Matrix shineMatrix=new Matrix();
    private final RadialGradient shine=new RadialGradient(0,0,1,
            new int[]{0x22ffffff,0x0affffff,0x3cffffff,0x00ffffff},
            new float[]{0f,.68f,.89f,1f},Shader.TileMode.CLAMP);

    // This pane belongs to a separate window. Android composites the current
    // video behind it; never capture the player's previous frame here.
    static void pane(android.app.Dialog dialog,View card,Skin skin,float radius){
        MoonGlass bg=new MoonGlass(card,null,skin.card,skin.page,radius);
        bg.windowPane=true;
        bg.windowBlur=blurEnabled(dialog.getWindow());
        card.setBackground(bg);
        android.view.Window window=dialog.getWindow();
        if(window==null)return;
        Design.FixedGradient outline=new Design.FixedGradient();
        outline.setColor(0x01000000);outline.setCornerRadius(radius);
        window.setBackgroundDrawable(outline);
        window.getDecorView().setTag(0x7e0c0757,Boolean.TRUE);
    }
    static boolean paneRoot(View root){return Boolean.TRUE.equals(root.getTag(0x7e0c0757));}
    static void row(View v,float radius){
        if(v.getBackground() instanceof MoonGlass)return;
        MoonGlass bg=new MoonGlass(v,null,0xff000000,0xff000000,radius);
        bg.clear=true;v.setBackground(bg);
    }
    @Override public boolean isStateful(){return true;}
    @Override public void setHotspot(float x,float y){
        touchX=x;touchY=y;if(pressed){refract();invalidateSelf();}
    }
    @Override protected boolean onStateChange(int[] states){
        boolean down=false;
        for(int state:states)if(state==android.R.attr.state_pressed)down=true;
        if(down==pressed)return false;
        pressed=down;refract();
        release=down||!Motion.enabled(host.getContext())?0:android.os.SystemClock.uptimeMillis();
        invalidateSelf();return true;
    }
    private void light(Canvas c){
        float t=pressed?1:release==0?0:1-(android.os.SystemClock.uptimeMillis()-release)/190f;
        if(t<=0){release=0;return;}
        float x=Float.isNaN(touchX)?area.centerX():touchX;
        float y=Float.isNaN(touchX)?area.centerY():touchY;
        float r=Math.min(area.width()*.56f,Math.min(area.height()*.82f,54*dp))*(1.15f-.15f*t);
        shineMatrix.setScale(r*1.35f,r);shineMatrix.postTranslate(x,y);
        shine.setLocalMatrix(shineMatrix);
        paint.setStyle(Paint.Style.FILL);paint.setShader(shine);paint.setAlpha(Math.round(t*opacity));
        c.drawRoundRect(area,radius,radius,paint);
        paint.setShader(null);
        if(!pressed)host.postInvalidateOnAnimation();
    }

    MoonGlass(View host,View source,int fill,int page,float radius){
        this.host=host;this.source=source;this.fill=fill;this.page=page;this.radius=radius;
        dp=host.getResources().getDisplayMetrics().density;
        dark=Color.red(fill)*.299+Color.green(fill)*.587+Color.blue(fill)*.114<128;
    }

    @Override protected void onBoundsChange(Rect bounds){
        area.set(bounds);clip.reset();clip.addRoundRect(area,radius,radius,Path.Direction.CW);
        edge=new LinearGradient(0,0,Math.max(1,area.width()*.4f),Math.max(1,area.height()),
            dark?new int[]{0x80ffffff,0x12ffffff,0x07ffffff,0x38ffffff}
                :new int[]{0xffffffff,0x32ffffff,0x10000000,0x28ffffff},
            new float[]{0f,.26f,.68f,1f},Shader.TileMode.CLAMP);
    }

    @Override public void draw(Canvas c){
        if(area.isEmpty())return;
        if(clear){light(c);return;}
        if(source==null&&!windowPane&&Design.glass()&&opacity==255
                &&Design.draw(c,this,host,area,radius,radius,fill,pressed?1f:0f)){
            // Preserve foreground contrast on solid accent buttons.
            if(Math.abs(NavBar.bright(fill)-NavBar.bright(Design.pageColour(host.getContext())))>.32f
                    ||fill==Accent.colour()){
                paint.setStyle(Paint.Style.FILL);paint.setShader(null);paint.setColor(fill);paint.setAlpha(112);
                c.drawRoundRect(area,radius,radius,paint);
            }
            light(c);return;
        }
        int save=c.save();
        boolean live=false;
        try{
            if(windowPane&&!failed&&Build.VERSION.SDK_INT>=31&&c.isHardwareAccelerated()
                    &&host.isAttachedToWindow()&&!GlassBackdrop.capturing&&LiveGlass.available()){
                int clipped=c.save();
                try{
                    c.clipPath(clip);
                    if(windowGlass==null)windowGlass=new LiveGlass();
                    live=windowGlass.draw(c,host,0,0,area.width(),area.height(),radius,radius,fill,true);
                }catch(RuntimeException|LinkageError failure){
                    failed=true;windowGlass=null;Diary.note("Dialog lens: "+failure.getClass().getSimpleName());
                }finally{c.restoreToCount(clipped);}
            }
            if(source!=null && !failed && Build.VERSION.SDK_INT>=31 && c.isHardwareAccelerated()
                    && !DevicePerformance.limited(host.getContext()) && source.isAttachedToWindow()
                    && source.getWidth()>0 && !GlassBackdrop.capturing){
                int clipped=c.save();
                try{
                    if(layer==null)layer=new Blur();
                    source.getLocationInWindow(a);
                    host.getLocationInWindow(b);
                    c.clipPath(clip);
                    ((Blur)layer).draw(c,source,a[0]-b[0],a[1]-b[1],getBounds().width(),getBounds().height(),
                        radius,dp,page);
                    live=true;
                }catch(RuntimeException|LinkageError failure){
                    failed=true;layer=null;
                    Diary.note("MoonGlass fallback: "+failure.getClass().getSimpleName());
                }finally{c.restoreToCount(clipped);}
            }
            paint.setShader(null);paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            int alpha=live?(dark?96:110):source==null?187:229;
            if(windowPane)alpha=live?(dark?127:147):(windowBlur?173:232);
            paint.setAlpha(alpha*opacity/255);
            c.drawRoundRect(area,radius,radius,paint);
            paint.setStyle(Paint.Style.STROKE);
            float stroke=Math.max(1f,dp*.8f);
            paint.setStrokeWidth(stroke);paint.setShader(edge);paint.setAlpha(opacity);
            area.inset(stroke/2,stroke/2);
            c.drawRoundRect(area,Math.max(0,radius-stroke/2),Math.max(0,radius-stroke/2),paint);
            area.set(getBounds());
            light(c);
        }finally{c.restoreToCount(save);}
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),radius);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void setAlpha(int value){opacity=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}

    // Class boundaries keep API 31 and API 33 references off older execution paths.
    private static final class Blur {
        private final RenderNode node=new RenderNode("Moontok settings glass");
        private int width,height,bend=-1;
        void draw(Canvas canvas,View content,int x,int y,int w,int h,float radius,float dp,int base){
            if(w!=width||h!=height||bend!=GlassTint.refraction()){
                bend=GlassTint.refraction();
                node.setPosition(0,0,w,h);
                float blur=Math.min((Build.VERSION.SDK_INT>=33?3.5f:7f)*dp,h*.14f);
                RenderEffect effect=RenderEffect.createBlurEffect(blur,blur,Shader.TileMode.CLAMP);
                if(Build.VERSION.SDK_INT>=33){
                    try{effect=Lens.attach(effect,w,h,radius,dp);}
                    catch(RuntimeException|LinkageError error){Diary.note("MoonGlass: blur only");}
                }
                node.setRenderEffect(effect);
                width=w;height=h;
            }
            Canvas backdrop=node.beginRecording(w,h);
            try{
                backdrop.drawColor(base);
                backdrop.clipRect(0,0,w,h);
                backdrop.translate(x,y);
                content.draw(backdrop);
            }finally{node.endRecording();}
            canvas.drawRenderNode(node);
        }
    }

    private static final class Lens {
        static RenderEffect attach(RenderEffect blur,int w,int h,float r,float dp){
            RuntimeShader shader=new RuntimeShader(GlassShader.LENS);
            float x=w*.5f,y=h*.5f;
            shader.setFloatUniform("margin",0);
            shader.setFloatUniform("viewSize",w,h);
            shader.setFloatUniform("shape1",x,y,x,y);
            shader.setFloatUniform("shape1L",x,y,x,y);
            shader.setFloatUniform("radii1",r,r,r,r);
            shader.setFloatUniform("shape2",0,0,0,0);
            shader.setFloatUniform("radius2",0);
            shader.setFloatUniform("blendK",0);
            shader.setFloatUniform("bevel",Math.min(dp*16,h*.29f));
            shader.setFloatUniform("refractPx",Math.min(dp*19,h*.36f)*GlassTint.power());
            
            shader.setFloatUniform("refractDir",-1);
            shader.setFloatUniform("rimSoft",0);
            shader.setFloatUniform("sampleLo",.5f,.5f);
            shader.setFloatUniform("sampleHi",w-.5f,h-.5f);
            shader.setFloatUniform("dispersion",.055f);
            shader.setFloatUniform("lightDir",.50f,.866f);
            shader.setFloatUniform("specStrength",.82f);
            shader.setFloatUniform("rimBandMax",Math.max(2,dp*4));
            shader.setFloatUniform("tintColor",1,1,1,0);
            shader.setFloatUniform("adaptiveTint",1);
            shader.setFloatUniform("glassTint",1,1,1,0);
            shader.setFloatUniform("dimAmount",0);
            shader.setFloatUniform("satFactor",1.24f);
            shader.setFloatUniform("press",0);
            shader.setFloatUniform("touchPos",x,y);
            shader.setFloatUniform("touchAmp",0);
            return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(shader,"content"),blur);
        }
    }
}
