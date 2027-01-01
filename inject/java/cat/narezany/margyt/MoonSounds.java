package cat.narezany.margyt;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

final class MoonSounds {
    private static final Pattern ID=Pattern.compile("[1-9][0-9]{4,24}");
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("moontok_blocked_sounds",Context.MODE_PRIVATE);
    }
    static String valid(Object value){
        if(!(value instanceof String||value instanceof Number))return null;
        String s=value.toString();
        return ID.matcher(s).matches()?s:null;
    }
    static String soundId(Object post){
        if(post==null)return null;
        Object music=NativeRead.get(post,"getMusic");
        String id=valid(NativeRead.get(music,"getIdStr"));
        if(id==null)id=valid(NativeRead.get(music,"getMid"));
        if(id==null)id=valid(NativeRead.get(music,"getId"));
        if(id==null)id=valid(NativeRead.get(post,"getMusicId"));
        if(id==null)id=valid(NativeRead.field(post,"musicId"));
        return id;
    }
    static SharedPreferences active(){
        Context c=Margy.context();
        if(c==null)return null;
        SharedPreferences p=prefs(c);
        return p.getBoolean("active",false)?p:null;
    }
    static boolean blocks(SharedPreferences p,Object post){
        if(p==null||post==null)return false;
        String id=soundId(post);
        MoonBlockedActivity.remember(post,id);
        return id!=null&&p.contains(id);
    }
    static boolean blocked(Context c,String id){return prefs(c).contains(id);}
    static String label(Context c,String id){
        return prefs(c).contains(id)?MoonLang.ui("Разблокировать звук"):MoonLang.ui("Заблокировать звук");
    }
    static void confirm(Activity a,String id,String name,Runnable done){
        if(valid(id)==null||a.isFinishing())return;
        SharedPreferences p=prefs(a);
        boolean remove=p.contains(id);
        String title=remove?p.getString(id,id):name==null||name.trim().isEmpty()?MoonLang.ui("Звук ")+id:name.trim();
        new AlertDialog.Builder(a).setTitle((remove?MoonLang.ui("Разблокировать"):MoonLang.ui("Заблокировать"))+" «"+title+"»?")
            .setMessage(remove?MoonLang.ui("Видео с этим звуком снова смогут появляться в ленте."):MoonLang.ui("После обновления ленты Moontok скроет видео с этим звуком на этом устройстве."))
            .setNegativeButton(MoonLang.ui("Отмена"),null)
            .setPositiveButton(remove?MoonLang.ui("Разблокировать"):MoonLang.ui("Заблокировать"),(dialog,which)->{
                if(remove)p.edit().remove(id).putBoolean("active",p.getAll().size()>2).apply();
                else p.edit().putString(id,title).putBoolean("active",true).apply();
                Toast.makeText(a,remove?MoonLang.ui("Звук разблокирован"):MoonLang.ui("Звук заблокирован"),Toast.LENGTH_SHORT).show();
                done.run();
            }).show();
    }
    static void manage(Activity a){
        SharedPreferences p=prefs(a);
        List<String> ids=new ArrayList<>(p.getAll().keySet());
        ids.remove("active");
        Collections.sort(ids);
        if(ids.isEmpty()){
            Toast.makeText(a,MoonLang.ui("На странице звука нажми «Заблокировать звук»"),Toast.LENGTH_LONG).show();
            return;
        }
        String[] names=new String[ids.size()];
        for(int i=0;i<names.length;i++)names[i]=p.getString(ids.get(i),MoonLang.ui("Звук"))+" · "+ids.get(i);
        new AlertDialog.Builder(a).setTitle(MoonLang.ui("Заблокированные звуки"))
            .setItems(names,(dialog,i)->confirm(a,ids.get(i),null,()->{
                if(p.getBoolean("active",false))manage(a);
            })).setNegativeButton(MoonLang.ui("Закрыть"),null).show();
    }
}
