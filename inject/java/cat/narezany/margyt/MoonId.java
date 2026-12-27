package cat.narezany.margyt;

import android.content.*;
import android.graphics.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.util.*;

final class MoonId {
    static final Badges.Badge[] MARKS={
        badge(0,"Основатель",0xffa970ff),badge(1,"Команда",0xff28cbbd),badge(2,"Звезда",0xffffaa2b)};
    static final Frames.Frame[] RINGS={ring(0,"Затмение"),ring(1,"Аврора"),ring(2,"Солнце")};
    private static Badges.Badge badge(int n,String name,int c){
        return new Badges.Badge("moon_badge"+n,"moon:b"+n,c,name,"Значок Moontok · выдан Mihasil","");
    }
    private static Frames.Frame ring(int n,String name){
        return new Frames.Frame("moon_ring"+n,"moon:r"+n,1.21f,0f,name,"Рамка Moontok",Collections.emptyMap());
    }
    private static final Map<String,MoonGrant> entries=new java.util.concurrent.ConcurrentHashMap<>();
    private static final android.util.LruCache<String,String> ids=new android.util.LruCache<>(1024);
    private static final Map<String,Bitmap> art=new HashMap<>();
    private static SharedPreferences prefs;
    private static byte[] key;
    static String current(){return MoonGrant.id(Account.liveId());}
    static MoonGrant lookup(String uid){
        if(uid==null || entries.isEmpty())return null;
        String id=ids.get(uid);
        if(id==null){id=MoonGrant.ref(MoonGrant.id(uid));ids.put(uid,id);}
        MoonGrant value=entries.get(id);
        return value!=null && value.valid()?value:null;
    }
    static Frames.Frame frame(String uid){
        MoonGrant g=lookup(uid);
        return g==null||g.frame==0?null:RINGS[g.frame-1];
    }
    static final String DEFAULT="https://raw.githubusercontent.com/zmihasil-dev/Moontok/awards/v1/catalog";
    static boolean hasAwards(){return !entries.isEmpty();}
    static String url(){return prefs==null?DEFAULT:prefs.getString("url",DEFAULT);}
    private static final java.util.concurrent.atomic.AtomicBoolean syncing=new java.util.concurrent.atomic.AtomicBoolean();
    static void start(Context c){
        prefs=c.getSharedPreferences("moon_public_grants",Context.MODE_PRIVATE);
        Net.away("moon-load",()->{
            try(InputStream in=c.getAssets().open("moontok/owner.pub")){
                key=Base64.decode(read(in),Base64.DEFAULT);
                for(Map.Entry<String,?> entry:prefs.getAll().entrySet())
                    if(entry.getKey().startsWith("PUB-"))try{merge((String)entry.getValue(),false);}catch(Exception ignored){}
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable(){
                    boolean first=true;
                    public void run(){
                        if((first||Watch.here()!=null)&&!url().isEmpty())sync(url(),null);
                        first=false;
                        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this,300000L);
                    }
                });
            }catch(Exception e){Diary.note("Moon ID unavailable");}
        });
    }
    private static synchronized MoonGrant merge(String line,boolean save)throws Exception{
        if(line.length()>220||key==null)throw new IOException();
        MoonGrant item=new MoonGrant(line,key,Base64.decode(line.substring(line.lastIndexOf('.')+1),Base64.URL_SAFE|Base64.NO_WRAP));
        MoonGrant old=entries.get(item.id);
        if(old==null||old.revision<item.revision){
            entries.put(item.id,item);
            if(save)prefs.edit().putString(item.id,line).apply();
        }else if(save && old.revision>item.revision)throw new IOException();
        return item;
    }
    static String accept(String line){
        try{
            String id=MoonGrant.ref(current());
            if(id.isEmpty()||!line.startsWith("M1."+id+"."))return "Код не для текущего Moon ID";
            MoonGrant g=merge(line,true);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(Frames::refresh);
            if(!g.valid())return "Срок кода истёк";
            return g.badges==0&&g.frame==0?"Награды отозваны":"Коллекция обновлена";
        }catch(Exception e){return "Код устарел или подпись неверна";}
    }
    private static String read(InputStream in)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192]; int n;
        while((n=in.read(buffer))!=-1){if(out.size()+n>1000000)throw new IOException();out.write(buffer,0,n);}
        return out.toString("UTF-8").trim();
    }
    static void sync(String address,Runnable done){
        if(!syncing.compareAndSet(false,true)){if(done!=null)Screen.say("Обновление уже идёт");return;}
        Net.away("moon-sync",()->{
            HttpURLConnection conn=null;
            try{
                if(address.isEmpty()){prefs.edit().putString("url","").apply();return;}
                URL target=new URL(address);
                if(!"https".equals(target.getProtocol())||target.getUserInfo()!=null||!target.getPath().endsWith("/v1/catalog")
                    ||target.getQuery()!=null||target.getRef()!=null)throw new IOException();
                conn=(HttpURLConnection)target.openConnection();
                conn.setUseCaches(false);conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(8000);conn.setReadTimeout(10000);
                if(conn.getResponseCode()!=200)throw new IOException();
                String body;
                try(InputStream in=conn.getInputStream()){body=read(in);}
                if(!body.isEmpty())for(String line:body.split("\n")){
                    String code=line.trim();
                    if(code.equals("# Moon ID v1"))continue;
                    String[] fields=code.split("\\.");
                    MoonGrant old=fields.length>1?entries.get(fields[1]):null;
                    if(old!=null && (old.code.equals(code)||fields.length==7&&old.revision>=Long.parseLong(fields[2])))continue;
                    merge(code,true);
                }
                new android.os.Handler(android.os.Looper.getMainLooper()).post(Frames::refresh);
                prefs.edit().putString("url",address).apply();
                if(done!=null)Screen.say("Каталог обновлён");
            }catch(Exception e){if(done!=null)Screen.say("Не удалось проверить каталог");}
            finally{syncing.set(false);if(conn!=null)conn.disconnect();if(done!=null)done.run();}
        });
    }
    static synchronized Bitmap image(String name){
        if(art.containsKey(name))return art.get(name);
        if(!name.matches("moon:[br][012]"))return null;
        int n=name.charAt(6)-'0';
        Bitmap out=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        int color=MARKS[n].colour;
        p.setShader(new SweepGradient(128,128,new int[]{color,Color.WHITE,color,0xff653bb3,color},null));
        if(name.charAt(5)=='r'){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(10);c.drawCircle(128,128,109,p);
            p.setStrokeWidth(3);c.drawCircle(128,128,118,p);
            for(int i=0;i<4+n*2;i++){c.drawCircle(128,15,8,p);c.rotate(360f/(4+n*2),128,128);}
        }else{
            c.drawCircle(128,128,119,p);p.setShader(null);p.setColor(0xff1a1033);
            p.setTextAlign(Paint.Align.CENTER);p.setTextSize(155);p.setFakeBoldText(true);
            c.drawText(new String[]{"☾","M","★"}[n],128,180,p);
        }
        art.put(name,out);return out;
    }
}
