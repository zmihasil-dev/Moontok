package cat.narezany.margyt;

import android.content.*;
import android.graphics.*;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.util.*;

final class MoonId {
    static final Badges.Badge[] MARKS={
        badge(0,MoonLang.ui("Основатель")),badge(1,MoonLang.ui("Команда")),badge(2,MoonLang.ui("Звезда"))};
    static final Frames.Frame[] RINGS={ring(0,MoonLang.ui("Затмение")),ring(1,MoonLang.ui("Аврора")),ring(2,MoonLang.ui("Солнце"))};
    private static Badges.Badge badge(int n,String name){
        return new Badges.Badge("moon_badge"+n,"moon:b"+n,new int[]{0xff62b1eb,0xff28cbbd,0xffffaa2b}[n],name,MoonLang.ui("Значок Moontok · выдан Mihasil"),"");
    }
    private static Frames.Frame ring(int n,String name){
        return new Frames.Frame("moon_ring"+n,"moon:r"+n,1.21f,0f,name,MoonLang.ui("Рамка Moontok"),Collections.emptyMap());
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
        MoonCatalog catalog=MoonCatalog.current;
        for(int slot:catalog.held(g))if(catalog.frames[slot]!=null)return catalog.frames[slot];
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
                try{MoonCatalog.install(prefs.getString("designs",""),key);}catch(Exception ignored){}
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
            if(id.isEmpty()||!line.startsWith("M1."+id+"."))return MoonLang.ui("Код не для текущего Moon ID");
            MoonGrant g=merge(line,true);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{Frames.refresh();Badges.tellNow();});
            if(!g.valid())return MoonLang.ui("Срок кода истёк");
            return MoonLang.ui("Коллекция обновлена");
        }catch(Exception e){return MoonLang.ui("Код устарел или подпись неверна");}
    }
    private static String read(InputStream in)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192]; int n;
        while((n=in.read(buffer))!=-1){if(out.size()+n>1000000)throw new IOException();out.write(buffer,0,n);}
        return out.toString("UTF-8").trim();
    }
    static void sync(String address,Runnable done){
        if(!syncing.compareAndSet(false,true)){if(done!=null)Screen.say(MoonLang.ui("Обновление уже идёт"));return;}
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
                new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{Frames.refresh();Badges.tellNow();});
                prefs.edit().putString("url",address).apply();
                conn.disconnect();
                conn=(HttpURLConnection)new URL(address.replace("/v1/catalog","/v2/catalog")).openConnection();
                conn.setUseCaches(false);conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(8000);conn.setReadTimeout(10000);
                int status=conn.getResponseCode();
                if(status==200){
                    try(InputStream in=conn.getInputStream()){body=read(in);}
                    if(!body.equals(prefs.getString("designs",""))){
                        MoonCatalog.install(body,key);
                        prefs.edit().putString("designs",body).apply();
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{Frames.refresh();Badges.tellNow();});
                    }
                }else if(status!=404||!MoonCatalog.current.images.isEmpty())throw new IOException();
                if(done!=null)Screen.say(MoonLang.ui("Каталог обновлён"));
            }catch(Exception e){if(done!=null)Screen.say(MoonLang.ui("Не удалось проверить каталог"));}
            finally{syncing.set(false);if(conn!=null)conn.disconnect();if(done!=null)done.run();}
        });
    }
    private static Path polygon(int[] points){
        Path path=new Path();
        path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);
        path.close();
        return path;
    }
    static synchronized Bitmap image(String name){
        if(art.containsKey(name))return art.get(name);
        if(name.matches("moon:x[45][0-9]")){
            int slot=Integer.parseInt(name.substring(6));
            if(slot>=MoonSpecial.FIRST && slot<MoonSpecial.END){
                Bitmap mark=MoonSpecial.icon(slot);
                art.put(name,mark);return mark;
            }
        }
        if("moon:x41".equals(name)){
            Bitmap bitmap=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);
            Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
            ink.setColor(0xffffbd32);
            canvas.scale(256f/24f,256f/24f);
            canvas.drawPath(Md3.glyph(0),ink);
            canvas.translate(12,11);
            canvas.scale(.4f,.4f);
            canvas.translate(-12,-12);
            ink.setColor(0xff563511);
            canvas.drawPath(MoonShapes.make(4,""),ink);
            art.put(name,bitmap);
            return bitmap;
        }
        if(name.startsWith("moon:x"))return MoonCatalog.current.images.get(name);
        if(!name.matches("moon:[br][012]"))return null;
        int n=name.charAt(6)-'0';
        Bitmap out=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        int color=new int[]{0xff62b1eb,0xff28cbbd,0xffffaa2b}[n];
        p.setColor(color);
        if(name.charAt(5)=='r'){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(10);c.drawCircle(128,128,109,p);
            p.setStrokeWidth(3);c.drawCircle(128,128,118,p);
            for(int i=0;i<4+n*2;i++){c.drawCircle(128,15,8,p);c.rotate(360f/(4+n*2),128,128);}
        }else{
            int[][] silhouettes={{16, 56, 77, 101, 128, 20, 179, 101, 240, 56, 211, 197, 192, 218, 64, 218, 45, 197}, {128, 12, 231, 51, 219, 153, 190, 199, 128, 244, 66, 199, 37, 153, 25, 51}, {128, 9, 161, 80, 243, 92, 184, 151, 201, 235, 128, 194, 55, 235, 72, 151, 13, 92, 95, 80}};
            int[][] gems={{128, 106, 158, 144, 128, 182, 98, 144}, {63, 124, 84, 104, 114, 134, 176, 70, 197, 91, 114, 178}, {128, 68, 143, 112, 182, 128, 143, 143, 128, 189, 113, 143, 74, 128, 113, 112}};
            Path shape=polygon(silhouettes[n]);
            p.setShader(null);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStyle(Paint.Style.FILL_AND_STROKE);
            p.setStrokeWidth(12);
            p.setColor(0xff14171a);
            c.save();c.translate(0,5);c.drawPath(shape,p);c.restore();
            p.setColor(color);
            p.setStrokeWidth(5);c.drawPath(shape,p);
            p.setShader(null);
            p.setColor(0xff14171a);
            c.drawPath(polygon(gems[n]),p);
        }
        art.put(name,out);return out;
    }
}
