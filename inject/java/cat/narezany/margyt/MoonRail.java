package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.ImageView;
import java.lang.ref.WeakReference;

/** Keep the host ImageView and its animations, hit target and accessibility node.
 * Resource IDs verified against TikTok 47.9.3 VideoDigg/Comment/FavoriteAssem. */
final class MoonRail implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
    private static final int TAG=0x7e0c0751;
    private static final int[] ICONS={0x7f0a2220,0x7f0a194a,0x7f0a2caa};
    private final View slot;
    private final int kind;
    private final Symbol overlay=new Symbol();
    private WeakReference<Object> owner;
    private ViewTreeObserver observer;
    private ImageView image;
    private int alpha;
    private long checked;
    private boolean active;
    private MoonRail(View root,int button){
        slot=root;kind=button;
        slot.setTag(TAG,this);
        slot.addOnAttachStateChangeListener(this);
    }
    static void bind(View root,int button,Object component){
        MoonRail rail=(MoonRail)root.getTag(TAG);
        if(rail==null)rail=new MoonRail(root,button);
        rail.owner=new WeakReference<>(component);
        rail.checked=0;
        rail.refresh();
    }
    static void refresh(View root){
        if(root!=null&&root.getTag(TAG) instanceof MoonRail)((MoonRail)root.getTag(TAG)).refresh();
    }
    private void refresh(){
        if(!slot.isAttachedToWindow()||(MoonShapes.forButton(kind)==null&&MoonIcons.get(kind)==null)){stop();return;}
        if(observer==null||!observer.isAlive()){
            observer=slot.getViewTreeObserver();
            observer.addOnPreDrawListener(this);
        }
        onPreDraw();
    }
    @Override public void onViewAttachedToWindow(View v){refresh();}
    @Override public void onViewDetachedFromWindow(View v){stop();}
    private void restore(){
        if(image==null)return;
        image.getOverlay().remove(overlay);
        image.setImageAlpha(alpha);
        image=null;
    }
    private void stop(){
        if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(this);
        observer=null;
        restore();
    }
    private ImageView biggest(View v,int depth){
        if(depth>6||v==null||!v.isShown())return null;
        if(v instanceof ImageView)return (ImageView)v;
        ImageView best=null;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                ImageView child=biggest(group.getChildAt(i),depth+1);
                if(child!=null&&(best==null||child.getWidth()*child.getHeight()>best.getWidth()*best.getHeight()))best=child;
            }
        }
        return best;
    }
    private ImageView locate(){
        if(kind==3){
            for(int id:new int[]{0x7f0a7887,0x7f0a7870,0x7f0a609a}){
                ImageView icon=biggest(slot.findViewById(id),0);
                if(icon!=null)return icon;
            }
            return biggest(slot,0);
        }
        View icon=slot.findViewById(ICONS[kind]);
        if(kind==1&&(icon==null||!icon.isShown())){
            View other=slot.findViewById(0x7f0a1946);
            if(other instanceof ImageView&&other.isShown())icon=other;
        }
        return icon instanceof ImageView?(ImageView)icon:null;
    }
    @Override public boolean onPreDraw(){
        try{
            Path shape=MoonShapes.forButton(kind);
            Bitmap photo=MoonIcons.get(kind);
            if(shape==null&&photo==null){stop();return true;}
            if(!slot.isShown())return true;
            if(image==null||!image.isAttachedToWindow()||!image.isShown()){
                ImageView target=locate();
                if(target!=image){
                    restore();
                    if(target==null)return true;
                    image=target;
                    alpha=image.getImageAlpha();
                    image.getOverlay().add(overlay);
                    checked=0;
                }
            }
            if(image==null)return true;
            int w=image.getWidth(),h=image.getHeight();
            if(w<=0||h<=0)return true;
            if(image.getImageAlpha()!=0)image.setImageAlpha(0);
            long now=android.os.SystemClock.uptimeMillis();
            if((kind==0||kind==2)&&now-checked>75){
                Object model=NativeRead.get(NativeRead.item(owner.get()),"getAweme");
                Object state=NativeRead.get(model,kind==0?"getUserDigg":"getCollectStatus");
                active=state instanceof Number?NativeRead.number(state)==1:image.isSelected()||image.isActivated();
                checked=now;
            }
            int ink=active?(kind==0?Accent.colour():0xffffc633):Color.WHITE;
            overlay.update(shape,photo,ink,w,h,image.getResources().getDisplayMetrics().density);
        }catch(RuntimeException error){stop();}
        return true;
    }
    private static final class Symbol extends Drawable {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path;
        Bitmap photo;
        final RectF dest=new RectF();
        float side;
        void update(Path next,Bitmap bitmap,int tint,int w,int h,float dp){
            if(photo==bitmap&&path==next&&paint.getColor()==tint&&getBounds().width()==w&&getBounds().height()==h)return;
            photo=bitmap;path=next;paint.setFilterBitmap(true);paint.setColor(tint);side=Math.min(36*dp,Math.min(w,h));
            setBounds(0,0,w,h);invalidateSelf();
        }
        @Override public void draw(Canvas c){
            if((path==null&&photo==null)||side<=0)return;
            int n=c.save();
            c.translate(getBounds().exactCenterX(),getBounds().exactCenterY());
            if(photo!=null){
                float half=side/2;
                dest.set(-half,-half,half,half);
                c.drawBitmap(photo,null,dest,paint);
                if(paint.getColor()!=Color.WHITE)c.drawCircle(half*.73f,half*.73f,side*.12f,paint);
                c.restoreToCount(n);return;
            }
            c.scale(side/24,side/24);c.translate(-12,-12);
            c.drawPath(path,paint);c.restoreToCount(n);
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
