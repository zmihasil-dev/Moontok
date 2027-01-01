package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/** Retain native profile geometry, foreground colours and ripple ownership. */
final class ProfileGlass {
    static boolean empty(View bio){
        return Design.glass()&&!content(bio,0);
    }
    private static boolean content(View v,int depth){
        if(v.getVisibility()!=View.VISIBLE)return false;
        if(depth>8)return true;
        if(v instanceof android.widget.TextView)return ((android.widget.TextView)v).length()>0;
        if(v instanceof android.widget.ImageView)return ((android.widget.ImageView)v).getDrawable()!=null;
        if(!(v instanceof android.view.ViewGroup))return v.isClickable()||v.getMinimumHeight()>0;
        android.view.ViewGroup g=(android.view.ViewGroup)v;
        for(int i=0;i<g.getChildCount();i++)if(content(g.getChildAt(i),depth+1))return true;
        return false;
    }
    static void actions(View row){
        if(!Design.glass()||!(row instanceof android.view.ViewGroup))return;
        android.view.ViewGroup group=(android.view.ViewGroup)row;
        for(int i=0;i<group.getChildCount();i++){
            View child=group.getChildAt(i);
            if(!child.isClickable()||child instanceof android.widget.ImageView)continue;
            android.graphics.drawable.Drawable bg=child.getBackground();
            if(bg!=null && bg.getClass()==GradientDrawable.class){
                Design.Surface plate=new Design.Surface(child,bg);
                child.setBackground(plate);plate.bind();
            }else if(bg instanceof android.graphics.drawable.RippleDrawable){
                android.graphics.drawable.RippleDrawable ripple=(android.graphics.drawable.RippleDrawable)bg;
                for(int n=0;n<ripple.getNumberOfLayers();n++){
                    android.graphics.drawable.Drawable part=ripple.getDrawable(n);
                    if(ripple.getId(n)==android.R.id.mask||part==null||part.getClass()!=GradientDrawable.class)continue;
                    Design.Surface plate=new Design.Surface(child,part);
                    ripple.setDrawable(n,plate);plate.bind();
                }
            }
        }
    }
    private final RectF box=new RectF();
    private final Paint tint=new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean draw(Canvas canvas,GradientDrawable surface,float top,float bottom,int fill){
        if(!Design.glass()||GlassBackdrop.capturing)return false;
        View host=Design.owner(surface);
        if(host==null)return false;
        if(android.os.Build.VERSION.SDK_INT>=24&&surface.getColor()!=null)
            fill=surface.getColor().getDefaultColor();
        box.set(surface.getBounds());
        if(!host.isClickable()&&box.height()<=host.getResources().getDisplayMetrics().density*19)return true;
        if(!Design.draw(canvas,surface,host,box,top,bottom,fill,host.isPressed()?1:0))return false;
        if(top==bottom&&host.isClickable()){
            tint.setColor(fill);tint.setAlpha(76);
            canvas.drawRoundRect(box,top,top,tint);
        }
        return true;
    }
}
