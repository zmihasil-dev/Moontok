package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

import java.util.WeakHashMap;

/** One optical background per owned page. No screen captures or recursive View.draw calls. */
final class GlassField extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final WeakHashMap<View,Boolean> plates=new WeakHashMap<>();
    private final Rect visible=new Rect();
    private static final int WALL=0x7e0c075b;
    private static final WeakHashMap<GlassField,Boolean> pages=new WeakHashMap<>();
    Bitmap image;
    int photoTop,opacity;
    final int base,accent;
    static void refresh(){
        for(GlassField field:pages.keySet())if(field!=null)field.invalidateVisible();
    }
    static GlassField wall(View owner,int base,Bitmap image,int top,int opacity){
        GlassField f=(GlassField)owner.getTag(WALL);
        if(!Design.glass()){
            if(f!=null)owner.setTag(WALL,null);
            return null;
        }
        int accent=Accent.colour();
        if(f==null||f.base!=base||f.accent!=accent){
            if(f!=null)f.invalidateVisible();
            f=new GlassField(base,accent);
            f.setCallback(owner);owner.setTag(WALL,f);
        }
        boolean changed=f.image!=image||f.photoTop!=top||f.opacity!=opacity||
            f.getBounds().width()!=owner.getWidth()||f.getBounds().height()!=owner.getHeight();
        f.image=image;f.photoTop=top;f.opacity=opacity;
        f.setBounds(0,0,owner.getWidth(),owner.getHeight());
        if(changed)f.invalidateVisible();
        return f;
    }
    static void forget(View owner){owner.setTag(WALL,null);}
    private void invalidateVisible(){
        for(View v:plates.keySet())if(v!=null&&v.getLocalVisibleRect(visible))v.postInvalidateOnAnimation();
    }
    GlassField(int base,int accent){
        this.base=base;this.accent=accent;pages.put(this,Boolean.TRUE);
        paint.setColor(base|0xff000000);
    }
    @Override public void draw(Canvas c){c.drawRect(getBounds(),paint);}
    @Override public void setAlpha(int a){paint.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    static GlassField behind(View v){
        for(View node=v;node!=null;node=node.getParent() instanceof View?(View)node.getParent():null){
            Object wall=node.getTag(WALL);
            if(wall instanceof GlassField&&!((GlassField)wall).getBounds().isEmpty())return (GlassField)wall;
            Drawable bg=node.getBackground();
            if(bg instanceof GlassField && !bg.getBounds().isEmpty())return (GlassField)bg;
        }
        return null;
    }
    void locate(View v,int[] xy,int[] origin){
        v.getLocationInWindow(xy);
        View page=Design.owner(this);
        if(page==null)return;
        page.getLocationInWindow(origin);
        xy[0]-=origin[0];xy[1]-=origin[1];
        plates.put(v,Boolean.TRUE);
    }
}
