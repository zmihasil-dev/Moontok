package cat.narezany.margyt;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public final class MoonActions implements ViewTreeObserver.OnGlobalLayoutListener {
    private static final int HANDLE=0x7e0c07a3;
    private final View root;
    private final Rect bounds=new Rect();
    private PopupWindow popup;
    private int x,y;

    public static void follow(View button){
        if(button==null || !"X.0AoG".equals(button.getClass().getName()))return;
        button.post(()->{
            if(!button.isAttachedToWindow())return;
            button.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->label(v));
            label(button);
        });
    }

    private static TextView caption(View v){
        if(v instanceof TextView)return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                TextView tv=caption(g.getChildAt(i));
                if(tv!=null)return tv;
            }
        }
        return null;
    }

    private static void label(View button){
        try{
            TextView tv=caption(button);
            if(tv==null)return;
            if(tv.length()==0)tv.setText(Local.of("Удалить"));
            if(tv.getVisibility()!=View.VISIBLE)tv.setVisibility(View.VISIBLE);
            if(tv.getTextSize()<1)tv.setTextSize(16);
            if(tv.getCurrentTextColor()!=Color.WHITE){
                tv.setTextColor(Color.WHITE);
                tv.setShadowLayer(3,0,1,Color.BLACK);
            }
        }catch(Throwable e){Diary.detail("follow label "+e);}
    }

    private MoonActions(View root){this.root=root;}

    static void chat(Object fragment,boolean start){
        try{
            Object v=NativeRead.get(fragment,"getView");
            if(!(v instanceof View))return;
            View root=(View)v;
            Object old=root.getTag(HANDLE);
            if(old instanceof MoonActions)((MoonActions)old).stop();
            if(!start||(!MoonExtras.on(MoonExtras.PHOTO)&&!MoonExtras.on(MoonExtras.CAMERA)))return;
            MoonActions actions=new MoonActions(root);
            root.setTag(HANDLE,actions);
            root.getViewTreeObserver().addOnGlobalLayoutListener(actions);
            root.post(actions::onGlobalLayout);
        }catch(Throwable e){Diary.detail("chat shortcuts "+e);}
    }

    private void stop(){
        root.setTag(HANDLE,null);
        root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
        hide();
    }
    private void hide(){
        if(popup!=null){popup.dismiss();popup=null;}
    }
    private View find(String id){
        int res=root.getResources().getIdentifier(id,"id",root.getContext().getPackageName());
        return res==0?null:root.findViewById(res);
    }
    private int dp(int n){return Math.round(n*root.getResources().getDisplayMetrics().density);}

    public void onGlobalLayout(){
        try{
            if(root.getTag(HANDLE)!=this)return;
            if(!root.isShown()||!(root.findFocus() instanceof EditText)){hide();return;}
            View row=find("a3c");
            if(row==null||!row.hasFocus()||!row.getGlobalVisibleRect(bounds)){hide();return;}
            int left=bounds.left+dp(12),top=bounds.top-dp(48);
            if(popup!=null){
                if(x!=left||y!=top)popup.update(x=left,y=top,-1,-1);
                return;
            }
            LinearLayout bar=new LinearLayout(root.getContext());
            if(MoonExtras.on(MoonExtras.PHOTO))chip(bar,false);
            if(MoonExtras.on(MoonExtras.CAMERA))chip(bar,true);
            if(bar.getChildCount()==0)return;
            popup=new PopupWindow(bar,-2,-2,false);
            popup.showAtLocation(root,Gravity.TOP|Gravity.LEFT,x=left,y=top);
        }catch(Throwable e){hide();Diary.detail("chat media "+e);}
    }

    private void chip(LinearLayout bar,boolean video){
        TextView chip=new TextView(root.getContext());
        chip.setText(video?MoonLang.ui("Видео"):MoonLang.ui("Фото"));
        chip.setTextSize(15);
        chip.setTextColor(Color.WHITE);
        chip.setGravity(Gravity.CENTER);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xee25252a);
        bg.setCornerRadius(dp(22));
        chip.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(82),dp(44));
        lp.rightMargin=dp(6);
        bar.addView(chip,lp);
        chip.setOnClickListener(v->open(video));
    }

    private View target(View v,String regex){
        if(v==null||!v.isShown()||!v.isEnabled())return null;
        CharSequence desc=v.getContentDescription();
        if(desc!=null&&desc.toString().toLowerCase(Locale.ROOT).matches(regex))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                View found=target(g.getChildAt(i),regex);
                if(found!=null)return found;
            }
        }
        return null;
    }
    private boolean tap(View row,View v){
        while(v!=null&&v!=row&&v.isShown()&&v.isEnabled()){
            if(v.isClickable())return v.performClick();
            v=v.getParent() instanceof View?(View)v.getParent():null;
        }
        return false;
    }
    private void open(boolean video){
        View row=find("a3c");
        if(row==null)return;
        if(video&&tap(row,row.findViewById(root.getResources().getIdentifier("do6","id",root.getContext().getPackageName()))))return;
        if(tap(row,target(row,video?"камера|открыть камеру|camera|open camera":"фото|галерея|открыть галерею|альбом|photos?|gallery|album")))return;
        boolean plus=tap(row,target(row,"[+]|ещё|еще|добавить|вложения|more|add|attachments"));
        Toast.makeText(root.getContext(),plus?(video?MoonLang.ui("Выбери камеру для записи видео"):MoonLang.ui("Выбери фото из галереи")):
            MoonLang.ui("В этом чате TikTok не показывает кнопку ")+(video?MoonLang.ui("камеры"):MoonLang.ui("галереи")),Toast.LENGTH_SHORT).show();
    }
}
