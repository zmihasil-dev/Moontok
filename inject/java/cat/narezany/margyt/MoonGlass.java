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
        int save=c.save();
        boolean live=false;
        try{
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
            int alpha=live?(dark?149:166):source==null?222:243;
            paint.setAlpha(alpha*opacity/255);
            c.drawRoundRect(area,radius,radius,paint);
            paint.setStyle(Paint.Style.STROKE);
            float stroke=Math.max(1f,dp*.8f);
            paint.setStrokeWidth(stroke);paint.setShader(edge);paint.setAlpha(opacity);
            area.inset(stroke/2,stroke/2);
            c.drawRoundRect(area,Math.max(0,radius-stroke/2),Math.max(0,radius-stroke/2),paint);
            area.set(getBounds());
        }finally{c.restoreToCount(save);}
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),radius);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void setAlpha(int value){opacity=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}

    // Class boundaries keep API 31 and API 33 references off older execution paths.
    private static final class Blur {
        private final RenderNode node=new RenderNode("Moontok settings glass");
        private int width,height;
        void draw(Canvas canvas,View content,int x,int y,int w,int h,float radius,float dp,int base){
            if(w!=width||h!=height){
                node.setPosition(0,0,w,h);
                float blur=Math.min(9*dp,h*.17f);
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
            shader.setFloatUniform("refractPx",Math.min(dp*19,h*.36f));
            shader.setFloatUniform("falloff",1.3f);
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
