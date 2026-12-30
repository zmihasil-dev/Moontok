package cat.narezany.margyt;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.nio.charset.StandardCharsets;

final class MoonCatalog {
    static volatile MoonCatalog current=new MoonCatalog();
    final Badges.Badge[] badges=new Badges.Badge[MoonSpecial.END];
    final Frames.Frame[] frames=new Frames.Frame[MoonSpecial.END];
    final Map<String,Bitmap> images=new HashMap<>();
    private final Map<String,List<Integer>> awards=new HashMap<>();
    private final Map<String,Map<String,Integer>> layouts=new HashMap<>();
    Map<String,Integer> layout(MoonGrant grant){
        Map<String,Integer> places=layouts.get(grant.id+"."+grant.revision);
        return places==null?Collections.emptyMap():places;
    }
    private long revision;
    private int itemCount;
    private final Map<String,String> sources=new HashMap<>();
    static final int SUPPORT=41;
    static final String PRICE="Значок «Поддержавший» за 100 звёзд Telegram";
    private MoonCatalog(){
        MoonSpecial.register(badges);
        badges[SUPPORT]=new Badges.Badge("moon_custom41","moon:x41",0xffffbd32,"Поддержавший",
            PRICE+". Напиши @milerne и отправь свой Moon ID. После проверки оплаты Mihasil выдаст значок вручную.","");
    }
    List<Integer> held(MoonGrant grant){
        if(grant==null||!grant.valid())return Collections.emptyList();
        List<Integer> slots=awards.get(grant.id+"."+grant.revision);
        return slots==null?Collections.emptyList():slots;
    }
    static void install(String data,byte[] key)throws Exception{
        int split=data.indexOf('\n');
        if(split<1||split>128||data.length()>1000000)throw new SignatureException();
        String body=data.substring(split+1);
        Signature check=Signature.getInstance("SHA256withECDSA");
        check.initVerify(KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(key)));
        check.update(body.getBytes(StandardCharsets.UTF_8));
        if(!check.verify(Base64.decode(data.substring(0,split),Base64.DEFAULT)))throw new SignatureException();
        JSONObject json=new JSONObject(body);
        MoonCatalog next=new MoonCatalog();
        next.revision=json.getLong("revision");
        JSONArray items=json.getJSONArray("items");
        if(json.getInt("version")!=2||next.revision<current.revision||items.length()<current.itemCount||items.length()>40)throw new JSONException("version");
        next.itemCount=items.length();
        for(int i=0;i<items.length();i++){
            JSONObject d=items.getJSONObject(i);
            int slot=d.getInt("slot");
            String path="moon:x"+slot, title=d.getString("title"), note=d.getString("description"), image=d.getString("image");
            if(slot!=i+1||title.length()>42||note.length()>220||!image.startsWith("data:image/webp;base64,")||image.length()>22000)throw new JSONException("item");
            // Retired IDs remain in signed catalogs for older clients.
            if(d.optBoolean("removed",false)||title.trim().isEmpty())continue;
            next.sources.put(path,image);
            Bitmap bitmap=image.equals(current.sources.get(path))?current.images.get(path):null;
            if(bitmap==null){
                byte[] raw=Base64.decode(image.substring(image.indexOf(',')+1),Base64.DEFAULT);
                BitmapFactory.Options opts=new BitmapFactory.Options();
                opts.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(raw,0,raw.length,opts);
                if(!"image/webp".equals(opts.outMimeType)||opts.outWidth<1||opts.outWidth>256||opts.outWidth!=opts.outHeight)throw new JSONException("size");
                bitmap=BitmapFactory.decodeByteArray(raw,0,raw.length);
                if(bitmap==null)throw new JSONException("image");
            }
            next.images.put(path,bitmap);
            String kind=d.getString("kind");
            if("badge".equals(kind))next.badges[slot]=new Badges.Badge("moon_custom"+slot,path,0,title,note,"");
            else if("frame".equals(kind))next.frames[slot]=new Frames.Frame("moon_custom"+slot,path,1.21f,0f,title,note,Collections.emptyMap());
            else throw new JSONException("kind");
        }
        JSONArray rows=json.getJSONArray("awards");
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i), values=row.getJSONArray(2);
            List<Integer> slots=new ArrayList<>();
            for(int k=0;k<values.length();k++){
                int slot=values.getInt(k);
                if(slot<1||slot>items.length()||slots.contains(slot))throw new JSONException("slot");
                if(next.badges[slot]!=null||next.frames[slot]!=null)slots.add(slot);
            }
            next.awards.put(row.getString(0)+"."+row.getLong(1),slots);
        }
        JSONArray support=json.optJSONArray("supporters");
        if(support!=null)for(int i=0;i<support.length();i++){
            JSONArray row=support.getJSONArray(i);
            String uid=row.getString(0)+"."+row.getLong(1);
            List<Integer> slots=next.awards.get(uid);
            if(slots==null){slots=new ArrayList<>(); next.awards.put(uid,slots);}
            if(!slots.contains(SUPPORT))slots.add(SUPPORT);
        }
        JSONArray specials=json.optJSONArray("specials");
        if(specials!=null)for(int i=0;i<specials.length();i++){
            JSONArray row=specials.getJSONArray(i),ids=row.getJSONArray(2);
            String owner=row.getString(0)+"."+row.getLong(1);
            List<Integer> list=next.awards.get(owner);
            if(list==null){list=new ArrayList<>();next.awards.put(owner,list);}
            for(int k=0;k<ids.length();k++){
                int id=ids.getInt(k);
                if(id>=MoonSpecial.FIRST&&id<MoonSpecial.END&&!list.contains(id))list.add(id);
            }
        }
        JSONArray layouts=json.optJSONArray("layouts");
        if(layouts!=null)for(int i=0;i<layouts.length();i++){
            JSONArray row=layouts.getJSONArray(i),pairs=row.getJSONArray(2);
            Map<String,Integer> places=new HashMap<>();
            for(int j=0;j<pairs.length();j++){
                JSONArray pair=pairs.getJSONArray(j);
                int place=pair.getInt(1);
                if(place<0||place>108)throw new JSONException("position");
                places.put(pair.getString(0),place);
            }
            next.layouts.put(row.getString(0)+"."+row.getLong(1),places);
        }
        current=next;
    }
}
