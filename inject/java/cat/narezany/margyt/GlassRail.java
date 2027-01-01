package cat.narezany.margyt;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.util.ArrayList;

final class GlassRail implements ViewTreeObserver.OnGlobalLayoutListener,View.OnAttachStateChangeListener {
    private static final int TABS=0x7f0a4fb5,ALTERNATE=0x7f0a4fa6,LINE=0x7f0a0ef8;
    private static final int WRAPPER=0x7f0a8463,INNER=0x7f0a8462,CONTENT=0x7f0a8417;
    private final ArrayList<Change> changes=new ArrayList<>();
    private final int[] pos=new int[2];
    private ViewGroup owner;
    private ViewTreeObserver observer;
    private boolean dirty,home;
    private int selected,standard,epsilon,top,bottom,left,right,budget;
    private long checked;

    private static final class Change {
        final View view;
        Drawable background;
        boolean clear;
        ViewGroup pager;
        int margin,before;
        Change(View v){view=v;}
        void clear(){
            clear=true;
            if(view.getBackground()!=null){
                background=view.getBackground();
                view.setBackground(null);
            }
        }
        void space(ViewGroup feed,int height){
            clear();
            if(pager==null){
                Integer now=margin(feed);
                if(now==null)return;
                pager=feed;
                before=now;
                margin=height;
            }
            keep();
        }
        void keep(){
            if(pager==null)return;
            Integer now=margin(pager);
            if(now!=null&&now!=margin)margin(pager,margin);
        }
        void restore(){
            if(clear&&background!=null&&view.getBackground()==null)view.setBackground(background);
            if(pager!=null){
                Integer now=margin(pager);
                if(now!=null&&now==margin)margin(pager,before);
                pager=null;
            }
        }
    }

    private static Class<?> known;
    private static java.lang.reflect.Method getter,setter;

    private static boolean methods(ViewGroup pager){
        if(pager.getClass()==known)return getter!=null&&setter!=null;
        known=pager.getClass();
        try{
            getter=known.getMethod("getPageMargin");
            setter=known.getMethod("setPageMargin",int.class);
        }catch(ReflectiveOperationException|RuntimeException missing){
            getter=null;
            setter=null;
        }
        return getter!=null&&setter!=null;
    }

    private static Integer margin(ViewGroup pager){
        if(!methods(pager))return null;
        try{
            return (Integer)getter.invoke(pager);
        }catch(ReflectiveOperationException|RuntimeException failed){
            return null;
        }
    }

    private static void margin(ViewGroup pager,int value){
        if(!methods(pager))return;
        try{
            setter.invoke(pager,value);
        }catch(ReflectiveOperationException|RuntimeException ignored){
        }
    }

    private static ViewGroup feedPager(View spacer){
        if(!(spacer.getParent() instanceof android.widget.LinearLayout))return null;
        android.widget.LinearLayout column=(android.widget.LinearLayout)spacer.getParent();
        if(column.getOrientation()!=android.widget.LinearLayout.VERTICAL)return null;
        if(column.getChildAt(column.getChildCount()-1)!=spacer)return null;
        for(int i=0;i<column.getChildCount();i++){
            ViewGroup found=pagerIn(column.getChildAt(i),0);
            if(found!=null)return found;
        }
        return null;
    }

    private static ViewGroup pagerIn(View view,int depth){
        if(depth>3||!(view instanceof ViewGroup))return null;
        if(view.getClass().getName().endsWith("VerticalViewPager"))return (ViewGroup)view;
        ViewGroup group=(ViewGroup)view;
        for(int i=0;i<group.getChildCount();i++){
            ViewGroup found=pagerIn(group.getChildAt(i),depth+1);
            if(found!=null)return found;
        }
        return null;
    }

    private Change change(View view){
        for(int i=0;i<changes.size();i++)if(changes.get(i).view==view)return changes.get(i);
        Change item=new Change(view);
        changes.add(item);
        return item;
    }

    private void inspect(View view,int depth){
        if(view==owner||depth>26||budget--<=0||view.getVisibility()!=View.VISIBLE||view.getAlpha()<=.01f)return;
        if(view.getWidth()<right-left-epsilon*2||view.getHeight()<=0)return;
        view.getLocationInWindow(pos);
        int x=pos[0],y=pos[1],end=y+view.getHeight();
        if(x>left+epsilon||x+view.getWidth()<right-epsilon||y>bottom+epsilon||end<top-epsilon)return;
        if(home&&Math.abs(y-bottom)<=epsilon&&view.getHeight()<standard*1.36f
                &&view.getBackground()!=null&&!view.isClickable()&&!view.isLongClickable()
                &&(view instanceof ViewGroup||view.getClass()==View.class)){
            change(view).clear();return;
        }
        if(!view.isClickable()&&!view.isLongClickable()&&view.getBackground()!=null
                &&(view.getId()==ALTERNATE||view.getClass()==View.class||view instanceof ViewGroup&&((ViewGroup)view).getChildCount()==0)
                &&((Math.abs(end-bottom)<=epsilon&&Math.abs(view.getHeight()-standard)<=epsilon)
                   ||(home&&view.getHeight()<=standard*1.8f&&Math.abs(x-left)<=epsilon
                      &&Math.abs(view.getWidth()-(right-left))<=epsilon
                      &&(Math.abs(y-bottom)<=epsilon||Math.abs(end-bottom)<=epsilon&&y<=top+epsilon)
                      &&view.getBackground() instanceof android.graphics.drawable.ColorDrawable
                      &&dark(((android.graphics.drawable.ColorDrawable)view.getBackground()).getColor())))){
            ViewGroup feed=feedPager(view);
            if(feed!=null)change(view).space(feed,view.getHeight());
            else change(view).clear();
            return;
        }
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=group.getChildCount()-1;i>=0&&budget>0;i--)inspect(group.getChildAt(i),depth+1);
        }
    }

    private static boolean dark(int color){
        return (color>>>24)>128&&((color>>16)&255)<48&&((color>>8)&255)<48&&(color&255)<48;
    }

    void sync(ViewGroup bar,float unit,int index,long now,boolean active){
        if(home!=active){restore();home=active;}
        if(!home&&bar.getId()!=TABS&&bar.getId()!=ALTERNATE){restore();return;}
        if(!bar.isShown()||bar.getAlpha()<=.01f){
            restore();
            return;
        }
        if(owner!=bar){
            restore();
            owner=bar;
            observer=bar.getViewTreeObserver();
            if(observer.isAlive())observer.addOnGlobalLayoutListener(this);
            bar.addOnAttachStateChangeListener(this);
            dirty=true;
            selected=-2;
            standard=Math.round(47*unit);
            epsilon=Math.max(2,Math.round(2*unit));
        }
        for(int i=changes.size()-1;i>=0;i--){
            Change item=changes.get(i);
            if(!item.view.isAttachedToWindow()){
                item.restore();
                changes.remove(i);
            }else{
                if(item.clear&&item.view.getBackground()!=null)item.clear();
                item.keep();
            }
        }
        if(selected==index&&(!dirty||now-checked<160))return;
        dirty=false;
        checked=now;
        selected=index;
        bar.getLocationInWindow(pos);
        left=pos[0];right=left+bar.getWidth();
        bottom=pos[1]+bar.getHeight();top=home?pos[1]:bottom-standard;
        View current=bar;
        budget=170;
        for(int i=0;i<5&&current.getParent() instanceof ViewGroup;i++){
            ViewGroup parent=(ViewGroup)current.getParent();
            if(home&&parent.getHeight()<=standard*1.8f&&Math.abs(parent.getWidth()-bar.getWidth())<=epsilon
                    &&parent.getBackground() instanceof android.graphics.drawable.ColorDrawable
                    &&dark(((android.graphics.drawable.ColorDrawable)parent.getBackground()).getColor()))change(parent).clear();
            if(parent.getId()==INNER||parent.getId()==WRAPPER){
                change(parent).clear();
                current=parent;
                continue;
            }
            if(parent.getId()==0x7f0a4fba||parent.getId()==0x7f0a33ed){
                for(int n=0;n<parent.getChildCount();n++){
                    View sibling=parent.getChildAt(n);
                    if(sibling==current)continue;
                    if(sibling.getId()==LINE)change(sibling).clear();
                    else if(sibling.getId()==CONTENT||sibling.getId()==0x7f0aa116)inspect(sibling,0);
                }
            }
            break;
        }
        if(home){
            budget=260;inspect(bar.getRootView(),0);
        }
    }

    void restore(){
        if(owner==null)return;
        owner.removeOnAttachStateChangeListener(this);
        if(observer!=null&&observer.isAlive())observer.removeOnGlobalLayoutListener(this);
        observer=null;
        owner=null;
        for(int i=changes.size()-1;i>=0;i--)changes.get(i).restore();
        changes.clear();
        selected=-1;
        checked=0;
    }

    @Override public void onGlobalLayout(){dirty=true;}
    @Override public void onViewDetachedFromWindow(View view){restore();}
    @Override public void onViewAttachedToWindow(View view){}
}
