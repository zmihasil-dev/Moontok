package cat.narezany.margyt;

import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.view.MotionEvent;
import android.view.View;

/** Filter only the pressed view's existing render node, including text and icons. */
final class GlassFlow {
    private static final int TAG=0x7e0c075c;
    static boolean owns(View v){return v.getTag(TAG)!=null;}
    static void touch(View v,MotionEvent event){
        if(android.os.Build.VERSION.SDK_INT<33)return;
        int action=event.getActionMasked();
        try{
            Lens lens=(Lens)v.getTag(TAG);
            if(action==MotionEvent.ACTION_DOWN){
                if(!v.isClickable()||!v.isEnabled()||!v.isHardwareAccelerated()||
                        !Motion.enabled(v.getContext())||GlassTint.refraction()==0||
                        v.getHeight()<2||v.getWidth()<2||
                        v.getHeight()>v.getResources().getDisplayMetrics().density*160)return;
                if(lens==null)lens=new Lens(v);
                lens.down=true;
            }
            if(lens==null)return;
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)lens.down=false;
            if(action!=MotionEvent.ACTION_CANCEL){
                lens.x=Math.max(0,Math.min(v.getWidth(),event.getX()));
                lens.y=Math.max(0,Math.min(v.getHeight(),event.getY()));
            }
            lens.schedule();
        }catch(RuntimeException|LinkageError failure){Diary.note("Glass pressure: "+failure.getClass().getSimpleName());}
    }
    private static final class Lens implements Runnable,View.OnAttachStateChangeListener{
        final View view;
        final RuntimeShader shader=new RuntimeShader(KyantLens.TOUCH);
        final GlassMotion horizontal=new GlassMotion(),vertical=new GlassMotion();
        final GlassSpring pressure=new GlassSpring();
        final float dp;
        boolean down,posted;
        float x,y;
        Lens(View v){
            view=v;dp=v.getResources().getDisplayMetrics().density;
            v.addOnAttachStateChangeListener(this);v.setTag(TAG,this);
        }
        void schedule(){if(!posted){posted=true;view.postOnAnimation(this);}}
        void stop(){
            view.removeCallbacks(this);view.setRenderEffect(null);
            view.removeOnAttachStateChangeListener(this);view.setTag(TAG,null);
        }
        public void onViewAttachedToWindow(View v){}
        public void onViewDetachedFromWindow(View v){stop();}
        public void run(){
            posted=false;
            try{
                if(!view.isAttachedToWindow()||!view.isShown()||view.getWidth()<2||view.getHeight()<2){stop();return;}
                long now=android.os.SystemClock.uptimeMillis();
                float k=Math.max(0,Math.min(1,pressure.sample(now,down,true)));
                if(!down&&k<.006f){stop();return;}
                boolean moving=horizontal.advance(now,x,down,true,dp);
                moving|=vertical.advance(now,y,down,true,dp);
                float rx=Math.min(56*dp,view.getWidth()*.48f)*(.75f+.25f*k+horizontal.stretch);
                float ry=Math.min(26*dp,view.getHeight()*.46f)*(.75f+.25f*k+vertical.stretch);
                shader.setFloatUniform("center",horizontal.x,vertical.x);
                shader.setFloatUniform("halfSize",rx,ry);
                shader.setFloatUniform("limit",view.getWidth()-.5f,view.getHeight()-.5f);
                shader.setFloatUniform("strength",k*GlassTint.power());
                view.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader,"content"));
                if(moving||pressure.moving(down)||!down)schedule();
            }catch(RuntimeException|LinkageError failure){stop();}
        }
    }
}
