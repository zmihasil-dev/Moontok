package cat.narezany.margyt;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;

final class MoonExtras {
    static final String FAST="fast", INSET="inset", PHOTO="photo", CAMERA="camera",
        SORT="sort", AUTO="auto", TRIPLE="triple", REVIEW="review", ARROWS="arrows";
    static boolean on(String key){
        Context c=Margy.context();
        return c!=null&&c.getSharedPreferences(Margy.PREFS,0).getBoolean("moon.extras."+key,false);
    }
    static boolean nativeOption(String key){
        return PHOTO.equals(key)||CAMERA.equals(key)||SORT.equals(key);
    }
    static void set(String key,boolean enabled){
        Context c=Margy.context();
        if(c==null)return;
        c.getSharedPreferences(Margy.PREFS,0).edit().putBoolean("moon.extras."+key,enabled).apply();
        if(nativeOption(key))Flags.forget();
        if(!enabled&&REVIEW.equals(key)){
            SharedPreferences p=history(c);
            if(p!=null)p.edit().clear().apply();
        }
        if(!enabled&&TRIPLE.equals(key))rate(PlayerTools.manager(),1f);
        if(!enabled&&AUTO.equals(key))main.removeCallbacks(advance);
    }
    private static void rate(Object player,float value){
        try{if(player!=null)NativeRead.floating(player,"LJJIJL",value);}
        catch(Throwable ignored){}
    }
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static String watching="";
    private static java.lang.ref.WeakReference<Object> lastPost=new java.lang.ref.WeakReference<>(null);
    private static String lastAccount;
    private static long previous;
    private static String skippedSoundPost;
    static void skipMuted(String id,Object post){
        if(id==null||id.isEmpty()||!MoonSounds.blocks(MoonSounds.active(),post))return;
        main.postDelayed(()->{
            Activity a=Watch.here();
            if(a==null||!a.hasWindowFocus()||!a.getClass().getName().endsWith(".MainActivity")
                ||!id.equals(PlayerTools.aid())||id.equals(skippedSoundPost)
                ||!MoonSounds.blocks(MoonSounds.active(),post))return;
            try{
                View next=pager(a.getWindow().getDecorView(),0);
                if(next!=null&&next.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null))
                    skippedSoundPost=id;
            }catch(RuntimeException ignored){}
        },180);
    }
    static void playing(String id,Object post,Object player){
        if(Looper.myLooper()!=Looper.getMainLooper()){
            main.post(()->{if(player==PlayerTools.manager()&&id.equals(PlayerTools.aid()))playing(id,post,player);});
            return;
        }
        if(!id.equals(skippedSoundPost))skippedSoundPost=null;
        skipMuted(id,post);
        if(on(REVIEW)){
            Object old=lastPost.get();
            if(old!=null&&old!=post&&lastAccount!=null&&lastAccount.equals(Account.liveId()))
                observe(old,NativeRead.aid(old));
            lastPost=new java.lang.ref.WeakReference<>(post);
            lastAccount=Account.liveId();
            observe(post,id);
        }
        if(on(TRIPLE))rate(player,3f);
        main.removeCallbacks(advance);
        if(!on(AUTO))return;
        watching=id;previous=0;
        main.postDelayed(advance,300);
    }
    private static final Runnable advance=new Runnable(){
        public void run(){
            Activity a=Watch.here();
            if(a==null||!watching.equals(PlayerTools.aid())||!on(AUTO))return;
            Object player=PlayerTools.manager();
            if(player==null)return;
            long duration=PlayerTools.duration(player),pos=PlayerTools.position(player);
            boolean end=duration>500&&pos>previous&&pos>=duration-150;
            boolean loop=duration>500&&previous>duration*.82&&pos<duration*.18;
            previous=pos;
            if((end||loop)&&a.hasWindowFocus()&&!(a instanceof SettingsActivity)){
                View root=a.getWindow().getDecorView();
                View pager=pager(root,0);
                try{
                    if(pager!=null&&pager.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null))return;
                }catch(RuntimeException unavailable){return;}
            }
            main.postDelayed(this,duration>0&&duration-pos<1000?60:250);
        }
    };
    private static View pager(View v,int depth){
        if(depth>32||!v.isShown()||v.getAlpha()==0)return null;
        if(v.getClass().getName().equals("com.ss.android.ugc.aweme.common.widget.VerticalViewPager")
                &&v.getGlobalVisibleRect(new android.graphics.Rect())&&v.canScrollVertically(1))return v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=group.getChildCount()-1;i>=0;i--){
                View match=pager(group.getChildAt(i),depth+1);
                if(match!=null)return match;
            }
        }
        return null;
    }
    private static SharedPreferences history(Context c){
        String uid=Account.liveId();
        return uid==null||!uid.matches("[0-9]+")?null:c.getSharedPreferences("moon_review_"+uid,0);
    }
    // A bounded local sample. Never infer inactivity from a single impression.
    private static void observe(Object post,String id){
        Object author=NativeRead.get(post,"getAuthor");
        String uid=NativeRead.uid(author),name=NativeRead.string(NativeRead.get(author,"getUniqueId"));
        long follow=NativeRead.number(NativeRead.get(author,"getFollowStatus"));
        if(uid.isEmpty()||name.isEmpty()||id.isEmpty())return;
        SharedPreferences p=history(Margy.context());
        if(p==null)return;
        if(follow!=1&&follow!=2){
            if(p.contains(uid)&&NativeRead.get(author,"getFollowStatus")!=null)p.edit().remove(uid).apply();
            return;
        }
        String[] parts=p.getString(uid,"").split("[|]",-1);
        long now=System.currentTimeMillis();
        if(!p.contains(uid)&&p.getAll().size()>=500)return;
        boolean interest=NativeRead.number(NativeRead.get(post,"getUserDigg"))==1
                || NativeRead.number(NativeRead.get(post,"getCollectStatus"))==1;
        String since=parts.length==3&&!interest?parts[1]:String.valueOf(now);
        LinkedHashSet<String> seen=new LinkedHashSet<>();
        if(parts.length==3&&!interest&&!parts[2].isEmpty())Collections.addAll(seen,parts[2].split(","));
        if(!interest&&seen.size()<8)seen.add(id);
        p.edit().putString(uid,name+"|"+since+"|"+android.text.TextUtils.join(",",seen)).apply();
    }
    static void review(Activity a){
        Panel panel=Panel.with(a,Skin.remembered(a),MoonLang.ui("Проверить подписки"));
        SharedPreferences p=history(a);
        if(!on(REVIEW))panel.text(MoonLang.ui("Сначала включи анализ подписок. При выключении история этого аккаунта очищается."));
        else if(p==null)panel.text(MoonLang.ui("Открой свой профиль, чтобы определить аккаунт."));
        else{
            panel.text(MoonLang.ui("Здесь появятся авторы, у которых за 14 дней ты открыл минимум три ролика без замеченных лайков и сохранений. Нажми на имя, чтобы проверить профиль и решить, отписываться ли."));
            int count=0;
            for(Object raw:p.getAll().values()){
                String[] parts=String.valueOf(raw).split("[|]",-1);
                if(parts.length!=3||parts[2].split(",").length<3)continue;
                try{if(System.currentTimeMillis()-Long.parseLong(parts[1])<14L*86400000)continue;}
                catch(NumberFormatException ignored){continue;}
                String handle=parts[0];
                panel.item("account_circle","@"+handle,MoonLang.ui("Открыть профиль"),()->{
                    Intent go=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.tiktok.com/@"+Uri.encode(handle)));
                    go.setPackage(a.getPackageName());
                    try{a.startActivity(go);}catch(ActivityNotFoundException missing){
                        android.widget.Toast.makeText(a,MoonLang.ui("Найди @")+handle+MoonLang.ui(" через поиск TikTok"),1).show();
                    }
                });
                if(++count==40)break;
            }
            if(count==0)panel.text(MoonLang.ui("Пока нет рекомендаций."));
        }
        panel.quiet(MoonLang.ui("Закрыть"),null).show();
    }
}
