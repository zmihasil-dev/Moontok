package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import java.util.LinkedHashMap;

/** A blocked result opens only this screen. Never forward the original video intent. */
public final class MoonBlockedActivity extends Activity {
    private static final String KEY="moon.blocked.id";
    private static final LinkedHashMap<String,String> seen=new LinkedHashMap<>();
    static Object searchPost(Object item){
        if(item==null)return null;
        if(item instanceof com.ss.android.ugc.aweme.feed.model.Aweme)return item;
        Object post=NativeRead.get(item,"getAweme");
        if(post==null)post=NativeRead.get(item,"getAwemeInfo");
        if(post==null)post=NativeRead.field(item,"aweme");
        if(post==null)post=NativeRead.get(item,"getAwemeModel");
        return post;
    }
    static void remember(Object post,String sound){
        if(sound==null)return;
        String id=NativeRead.aid(post);
        if(id.isEmpty())return;
        synchronized(seen){
            seen.put(id,sound);
            if(seen.size()>4096)seen.remove(seen.keySet().iterator().next());
        }
    }
    private static boolean detail(String name){
        return name.endsWith(".DetailActivity")||name.endsWith(".PostModeDetailActivity")
            ||name.endsWith(".SearchDetailActivity")||name.endsWith(".SearchVideoDetailActivity");
    }
    private static String resolve(Intent i){
        if(i==null||MoonSounds.active()==null)return null;
        Bundle b=i.getExtras();
        if(b==null)return null;
        for(String key:new String[]{"aweme","aweme_info","aweme_model","video_model"}){
            String sound=MoonSounds.soundId(b.get(key));
            if(sound!=null)return sound;
        }
        for(String key:new String[]{"aweme_id","awemeId","aid","item_id","id","group_id"}){
            String aid=MoonSounds.valid(b.get(key));
            if(aid==null)continue;
            synchronized(seen){String sound=seen.get(aid);if(sound!=null)return sound;}
        }
        return MoonSounds.valid(b.get("music_id"));
    }
    static boolean redirect(Context c,Intent i){
        if(c==null||i==null||i.getComponent()==null||!i.getComponent().getPackageName().equals(c.getPackageName())
            ||!detail(i.getComponent().getClassName()))return false;
        String sound=resolve(i);
        if(sound==null||!MoonSounds.blocked(c,sound))return false;
        i.setClass(c,MoonBlockedActivity.class);
        i.replaceExtras(new Bundle());
        i.setData(null);
        i.putExtra(KEY,sound);
        return true;
    }
    static void guard(Activity a){
        if(!detail(a.getClass().getName())||a.isFinishing())return;
        try{show(a,resolve(a.getIntent()));}catch(RuntimeException ignored){}
    }
    static void playback(Object post){
        android.content.SharedPreferences prefs=MoonSounds.active();
        if(post==null||prefs==null)return;
        String sound=MoonSounds.soundId(post);
        if(sound==null||!prefs.contains(sound))return;
        Activity a=Watch.here();
        if(a==null||!detail(a.getClass().getName()))return;
        a.runOnUiThread(()->show(a,sound));
    }
    private static void show(Activity a,String sound){
        if(sound==null||a.isFinishing()||a.isDestroyed()||!MoonSounds.blocked(a,sound))return;
        a.startActivity(new Intent(a,MoonBlockedActivity.class).putExtra(KEY,sound));
        a.finish();
        a.overridePendingTransition(0,0);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        String id=MoonSounds.valid(getIntent().getStringExtra(KEY));
        if(id==null||!MoonSounds.blocked(this,id)){finish();return;}
        setContentView(MoonSoundScreen.panel(this,id,this::finish));
    }
}
