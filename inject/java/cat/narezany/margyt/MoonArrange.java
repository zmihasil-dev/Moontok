package cat.narezany.margyt;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class MoonArrange {
    private static final String[] NAMES={MoonLang.ui("Аватар"),MoonLang.ui("Ник"),MoonLang.ui("Статистика"),MoonLang.ui("Описание"),MoonLang.ui("Ссылки"),MoonLang.ui("Действия")};
    private static final Set<ViewGroup> pages=Collections.newSetFromMap(new WeakHashMap<ViewGroup,Boolean>());
    private static final int STATE=0x7e0c0754, CLIP=0x7e0c0755;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static long deadline;
    private static boolean editing;
    private static float[] offsets;
    private static float[] saved(Context c){
        if(offsets==null){
            offsets=new float[2*NAMES.length];
            SharedPreferences p=AccountAppearance.prefs(c);
            for(int i=0;i<offsets.length;i++)offsets[i]=p.getFloat("moon.move."+i,0);
        }
        return offsets;
    }
    private static void commit(Context c,float[] next){
        offsets=next.clone();
        SharedPreferences.Editor e=AccountAppearance.prefs(c).edit();
        for(int i=0;i<offsets.length;i++)e.putFloat("moon.move."+i,offsets[i]);
        e.apply();
        for(ViewGroup page:new ArrayList<>(pages))if(page!=null&&page.isAttachedToWindow())position(page,offsets);
    }
    static void bind(ViewGroup page){
        if(pages.add(page))page.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(!editing)position((ViewGroup)v,saved(v.getContext()));
        });
        if(!editing)position(page,saved(page.getContext()));
    }
    static View avatarAt(View root,int x,int y){
        if(editing)return null;
        Rect bounds=new Rect();
        for(ViewGroup page:pages){
            if(page==null||page.getRootView()!=root||!page.isShown()||!page.hasWindowFocus())continue;
            View avatar=find(page,"tgt");
            if(avatar==null)avatar=find(page,"bti");
            if(avatar!=null&&avatar.getGlobalVisibleRect(bounds)){
                int[] xy=new int[2];root.getLocationOnScreen(xy);
                bounds.offset(xy[0],xy[1]);
                if(bounds.width()>bounds.height()*1.5f){
                    int mid=bounds.centerX();bounds.left=mid-bounds.height()/2;bounds.right=mid+bounds.height()/2;
                }
                if(bounds.contains(x,y))return avatar;
            }
        }
        return null;
    }
    static void dockChanged(Context c){
        float[] next=saved(c).clone();
        next[0]=next[1]=0;
        commit(c,next);
        for(ViewGroup page:new ArrayList<>(pages))if(page!=null)page.requestLayout();
    }
    private static View find(View page,String name){
        int id=page.getResources().getIdentifier(name,"id",page.getContext().getPackageName());
        return id==0?null:page.findViewById(id);
    }
    static View[] targets(ViewGroup page){
        View stats=find(page,"tl6");
        if(stats!=null&&stats.getParent() instanceof ViewGroup){
            ViewGroup group=(ViewGroup)stats.getParent();
            if(group!=page&&group.getParent() instanceof ViewGroup){
                ViewGroup row=(ViewGroup)group.getParent();
                if(row!=page&&row.getHeight()<page.getHeight()*.5f&&find(row,"tgt")==null)group=row;
            }
            if(group!=page)stats=group;
        }
        return new View[]{find(page,"tgt"),find(page,"tg5"),stats,ProfileParts.find(page,ProfileParts.BIO),
                ProfileParts.find(page,ProfileParts.TOOLS),find(page,"q4c")};
    }
    private static final class Origin{
        final float x,y;
        Origin(View v){x=v.getTranslationX();y=v.getTranslationY();}
    }
    private static boolean moved(float[] a){
        for(float n:a)if(n!=0)return true;
        return false;
    }
    private static void position(ViewGroup page,float[] values){
        if(page.getWidth()<1||page.getHeight()<1)return;
        if(!moved(values)&&page.getTag(CLIP)==null)return;
        place(page,targets(page),values);
    }
    @SuppressWarnings("unchecked")
    private static void place(ViewGroup page,View[] views,float[] values){
        Map<ViewGroup,boolean[]> clips=(Map<ViewGroup,boolean[]>)page.getTag(CLIP);
        if(clips==null){clips=new WeakHashMap<>();page.setTag(CLIP,clips);}
        float dp=page.getResources().getDisplayMetrics().density;
        int[] loc=new int[2],base=new int[2];page.getLocationInWindow(base);
        for(int i=0;i<views.length;i++){
            View v=views[i];if(v==null||v==page||v.getWidth()<1)continue;
            Origin origin=(Origin)v.getTag(STATE);
            float dx=values[2*i]*dp,dy=values[2*i+1]*dp;
            if(origin==null&&dx==0&&dy==0)continue;
            if(origin==null){origin=new Origin(v);v.setTag(STATE,origin);}
            if(dx==0&&dy==0){
                v.setTranslationX(origin.x);v.setTranslationY(origin.y);v.setTag(STATE,null);continue;
            }
            if(v.getWidth()<1||v.getHeight()<1)continue;
            for(ViewParent p=v.getParent();p instanceof ViewGroup&&p!=page;p=p.getParent()){
                ViewGroup parent=(ViewGroup)p;
                if(!clips.containsKey(parent))clips.put(parent,new boolean[]{parent.getClipChildren(),parent.getClipToPadding()});
                parent.setClipChildren(false);parent.setClipToPadding(false);
            }
            v.getLocationInWindow(loc);
            float x=loc[0]-base[0]-v.getTranslationX()+origin.x;
            float y=loc[1]-base[1]-v.getTranslationY()+origin.y;
            float tx=origin.x+Math.max(-x,Math.min(dx,page.getWidth()-v.getWidth()-x));
            float ty=origin.y+Math.max(-y,Math.min(dy,page.getHeight()-v.getHeight()-y));
            if(Math.abs(tx-v.getTranslationX())>.5f)v.setTranslationX(tx);
            if(Math.abs(ty-v.getTranslationY())>.5f)v.setTranslationY(ty);
        }
        if(!moved(values)){
            for(Map.Entry<ViewGroup,boolean[]> e:clips.entrySet()){
                ViewGroup p=e.getKey();if(p==null)continue;
                p.setClipChildren(e.getValue()[0]);p.setClipToPadding(e.getValue()[1]);
            }
            page.setTag(CLIP,null);
        }
    }
    static void menu(Activity a){
        new AlertDialog.Builder(a).setTitle(MoonLang.ui("Расстановка в профиле"))
            .setMessage(MoonLang.ui("Нажми «Начать», вернись назад и открой профиль в течение минуты. Передвигай выделенные блоки пальцем и нажми «Готово». Расположение применяется только на этом устройстве ко всем профилям."))
            .setPositiveButton(MoonLang.ui("Начать"),(d,i)->{
                deadline=SystemClock.uptimeMillis()+60000;
                ui.removeCallbacks(waitPage);ui.post(waitPage);
                Toast.makeText(a,MoonLang.ui("Вернись к профилю. Редактор откроется автоматически"),Toast.LENGTH_LONG).show();
            }).setNegativeButton(MoonLang.ui("Отмена"),(d,i)->deadline=0)
            .setNeutralButton(MoonLang.ui("Сбросить"),(d,i)->{
                deadline=0;commit(a,new float[2*NAMES.length]);
                Toast.makeText(a,MoonLang.ui("Расположение сброшено"),Toast.LENGTH_SHORT).show();
            }).show();
    }
    private static final Runnable waitPage=new Runnable(){
        public void run(){
            if(editing||deadline==0)return;
            if(SystemClock.uptimeMillis()>deadline){
                deadline=0;Toast.makeText(Margy.context(),MoonLang.ui("Время ожидания истекло. Запусти расстановку снова"),Toast.LENGTH_LONG).show();return;
            }
            for(ViewGroup v:new ArrayList<>(pages)){
                if(v==null||!v.isAttachedToWindow()||!v.hasWindowFocus()||!v.isShown())continue;
                Rect visible=new Rect();
                if(!v.getGlobalVisibleRect(visible)||visible.height()<v.getHeight()*.55f||visible.width()<v.getWidth()*.85f)continue;
                for(View t:targets(v))if(t!=null&&t.isShown()&&t.getWidth()>0){
                    try{new Board(v).show();deadline=0;return;}
                    catch(RuntimeException ignored){editing=false;break;}
                }
            }
            ui.postDelayed(this,250);
        }
    };
    private static final class Board extends View {
        final ViewGroup page;
        final View[] views;
        final float[] draft;
        final float dp;
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect=new RectF();
        final int[] loc=new int[2],base=new int[2];
        int active=-1;
        float startX,startY,dx,dy;
        boolean accepted;
        Board(ViewGroup p){
            super(p.getContext());page=p;views=targets(p);dp=getResources().getDisplayMetrics().density;
            draft=saved(getContext()).clone();
        }
        void show(){
            FrameLayout content=new FrameLayout(getContext());content.addView(this,-1,-1);
            LinearLayout actions=new LinearLayout(getContext());actions.setBackgroundColor(0xf51b2023);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,Math.round(60*dp),Gravity.BOTTOM);
            lp.bottomMargin=Math.round(24*dp);content.addView(actions,lp);
            PopupWindow popup=new PopupWindow(content,-1,-1,true);
            popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            for(String title:new String[]{MoonLang.ui("Отмена"),MoonLang.ui("Сбросить"),MoonLang.ui("Готово")}){
                TextView v=new TextView(getContext());v.setText(title);v.setTextSize(16);v.setGravity(Gravity.CENTER);
                v.setTextColor(title.equals(MoonLang.ui("Готово"))?0xff80e1ce:Color.WHITE);
                actions.addView(v,new LinearLayout.LayoutParams(0,-1,1));
                v.setOnClickListener(t->{
                    if(title.equals(MoonLang.ui("Сбросить"))){Arrays.fill(draft,0f);place(page,views,draft);invalidate();return;}
                    accepted=title.equals(MoonLang.ui("Готово"));popup.dismiss();
                });
            }
            OnAttachStateChangeListener watch=new OnAttachStateChangeListener(){
                public void onViewAttachedToWindow(View v){}
                public void onViewDetachedFromWindow(View v){popup.dismiss();}
            };
            popup.setOnDismissListener(()->{
                editing=false;page.removeOnAttachStateChangeListener(watch);
                if(accepted)commit(getContext(),draft);else place(page,views,saved(getContext()));
            });
            popup.showAtLocation(page,Gravity.NO_GRAVITY,0,0);
            editing=true;page.addOnAttachStateChangeListener(watch);
        }
        boolean bounds(View v){
            if(v==null||!v.isShown()||v.getWidth()==0||v.getHeight()==0)return false;
            getLocationOnScreen(base);v.getLocationOnScreen(loc);
            float x=loc[0]-base[0],y=loc[1]-base[1];
            rect.set(x,y,x+v.getWidth(),y+v.getHeight());return true;
        }
        protected void onDraw(Canvas c){
            for(int i=0;i<views.length;i++)if(bounds(views[i])){
                pen.setStyle(Paint.Style.FILL);pen.setColor(active==i?0x385eeace:0x155eeace);
                c.drawRoundRect(rect,8*dp,8*dp,pen);
                pen.setStyle(Paint.Style.STROKE);pen.setColor(0xff62ceb8);pen.setStrokeWidth(dp*(active==i?3:1));
                c.drawRoundRect(rect,8*dp,8*dp,pen);
                pen.setStyle(Paint.Style.FILL);pen.setTextSize(11*dp);
                float y=Math.max(0,rect.top-13*dp),x=rect.left;
                pen.setColor(0xff153e39);c.drawRoundRect(x,y,x+pen.measureText(NAMES[i])+10*dp,y+15*dp,4*dp,4*dp,pen);
                pen.setColor(Color.WHITE);c.drawText(NAMES[i],x+5*dp,y+11*dp,pen);
            }
        }
        public boolean onTouchEvent(MotionEvent e){
            float x=e.getX(),y=e.getY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    active=-1;float smallest=Float.MAX_VALUE;
                    for(int i=0;i<views.length;i++)if(bounds(views[i])){
                        rect.top-=14*dp;
                        float size=rect.width()*rect.height();
                        if(rect.contains(x,y)&&size<smallest){active=i;smallest=size;}
                    }
                    if(active>=0){startX=x;startY=y;dx=draft[2*active];dy=draft[2*active+1];}
                    break;
                case MotionEvent.ACTION_MOVE:
                    if(active>=0){
                        draft[2*active]=Math.round(dx+(x-startX)/dp);
                        draft[2*active+1]=Math.round(dy+(y-startY)/dp);
                        place(page,views,draft);
                    }
                    break;
                case MotionEvent.ACTION_CANCEL:
                    if(active>=0){draft[2*active]=dx;draft[2*active+1]=dy;place(page,views,draft);}
                case MotionEvent.ACTION_UP:active=-1;break;
            }
            invalidate();return true;
        }
    }
}
