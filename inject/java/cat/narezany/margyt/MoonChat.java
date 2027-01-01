// Derived from Speech.java, MargyT 1bf0114, narezany (GPL-3.0).
// https://git.narez.xyz/narezany/MargyT
// Moontok keeps the choice on this device and never registers it with MargyT.
package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import com.ss.android.ugc.aweme.models.MessageBubbleStyle;
import java.lang.reflect.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class MoonChat {
    private MoonChat(){}
    static final String PRESET="moon.chat.preset";
    private static final String ENABLED="moon.chat.bubbles", GROUP="moontok";
    private static final int PHOTO=6, RECEIVED=7;
    private static final String[] IDS={"7700310000000000001","7700310000000000002","7700310000000000003",
        "7700310000000000004","7700310000000000005","7700310000000000006","7700310000000000101","7700310000000000102"};
    private static final String[] NAMES={"Нефть","Тилкайо","Клякса","Вайс-Сити","Чернила","Стекло","Своё фото","Входящие"};
    private static final String[] EN={"Oil","Tilcayo","Blot","Vice City","Ink","Glass","My photo","Incoming"};
    private static final String[] INK={"#FFEEF6EE","#FF2B1503","#FFF4F0FF","#FFFFFFFF","#FF15110A","#FFFFFFFF"};
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static volatile Object helper;
    private static SharedPreferences prefs(){
        Context c=Margy.context();
        return c==null?null:AccountAppearance.prefs(c);
    }
    static int kind(Object style){
        return style instanceof MessageBubbleStyle?kindOf(((MessageBubbleStyle)style).resourceId):-1;
    }
    static int kindOf(String id){return id==null?-1:Arrays.asList(IDS).indexOf(id);}
    static MessageBubbleStyle style(int k){
        if(k<0||k>=IDS.length)return null;
        SharedPreferences p=prefs();
        float[] out=k<PHOTO?SpeechArt.ROOM[k]:new float[4];
        String ink=k<PHOTO?INK[k]:p==null?"#FFFFFFFF":String.format(java.util.Locale.ROOT,"#%08X",MoonBubbles.ink(p,k==PHOTO?1:0));
        String title=Text.pick(NAMES[k],NAMES[k],EN[k]);
        MessageBubbleStyle.MessageBubbleStyleData data=new MessageBubbleStyle.MessageBubbleStyleData("moontok","moontok","moontok",
            new MessageBubbleStyle.MessageBubbleStyleData.ImageSize(48f+out[0]+out[2],38f+out[1]+out[3]),
            new MessageBubbleStyle.MessageBubbleStyleData.StretchPosition(0f,0f,0f,0f),false,true,
            new MessageBubbleStyle.MessageBubbleStyleData.MessageBubbleInsetsData(out[1]+9,out[0]+14,out[3]+9,out[2]+14),
            ink,null,null,"","",false);
        return new MessageBubbleStyle(title,IDS[k],"",data,"",0L);
    }
    private static int selected(boolean mine){
        SharedPreferences p=prefs();
        if(p==null)return -1;
        int choice=p.getInt(PRESET,-1);
        if(mine&&choice>=0&&choice<PHOTO)return choice;
        return p.getBoolean(ENABLED,false)?(mine?PHOTO:RECEIVED):-1;
    }

    private static Object wrapped(Object from, String face, InvocationHandler how) throws Exception {
        Class<?> type = Class.forName(face, false, from.getClass().getClassLoader());
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, how);
    }

    private static Object pass(Object to, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(to, args);
        } catch (InvocationTargetException wrong) {
            throw wrong.getTargetException();
        }
    }

    private static final Object[][] KEPT = new Object[3][];

    private static Object kept(int which, Object from, String face, Made made) {
        if (from == null || Proxy.isProxyClass(from.getClass())) return from;
        Object[] had = KEPT[which];
        if (had != null && had[0] == from) return had[1];
        try {
            Object out = wrapped(from, face, made.of(from));
            KEPT[which] = new Object[] {from, out};
            return out;
        } catch (Throwable error) {
            Diary.note("bubbles: " + error);
            return from;
        }
    }

    private interface Made { InvocationHandler of(Object from); }

    public static Object shelf(Object from) {

        return kept(0, from, "com.ss.android.ugc.aweme.utils.IChatCustomizeResourceHelper", to -> (self, method, args) -> {
            String name = method.getName();
            if (args != null && args.length > 0) {
                if (name.equals("getBubbleStyleForMessage")) {
                    MessageBubbleStyle own = spoken(args[0]);
                    if (own != null) return own;
                } else if (args[0] instanceof String) {
                    int kind = kindOf((String) args[0]);
                    if (kind >= 0 && name.equals("getLoadedBubbleStyle")) return style(kind);
                    if (kind >= 0 && name.equals("isBubbleStyleSettable")) return true;
                    if (name.equals("getCategoryFromId") && GROUP.equals(args[0])) return group();
                }
            } else if (name.equals("getBubbleStyles")) {
                Object theirs = pass(to, method, args);
                return theirs instanceof Map ? new Both((Map<?, ?>) theirs) : theirs;
            } else if (name.equals("getCategories")) {
                List<Object> all = new ArrayList<>();
                Object own = group();
                if (own != null) all.add(own);
                Object theirs = pass(to, method, args);
                if (theirs instanceof List) all.addAll((List<?>) theirs);
                return all;
            }
            return pass(to, method, args);
        });
    }

    private static final class Both extends java.util.concurrent.ConcurrentHashMap<Object, Object> {
        Both(Map<?, ?> theirs) { super(theirs); }

        @Override public Object get(Object id) {
            int kind = id instanceof String ? kindOf((String) id) : -1;
            return kind >= 0 ? style(kind) : super.get(id);
        }

        @Override public boolean containsKey(Object id) { return id instanceof String && kindOf((String) id) >= 0 || super.containsKey(id); }
    }

    private static Object group() {
        try {
            for (java.lang.reflect.Constructor<?> one : Class.forName("X.0knB", false, MoonChat.class.getClassLoader()).getConstructors())
                if (one.getParameterTypes().length == 5) return one.newInstance(GROUP, "Moontok", new ArrayList<>(Arrays.asList(IDS).subList(0,PHOTO+1)), 0, null);
        } catch (Throwable error) {
            Diary.note("bubble group: " + error);
        }
        return null;
    }

    static MessageBubbleStyle spoken(Object message) {
        Object ext = NativeRead.get(message, "getLocalExt");
        if (ext instanceof Map && "1".equals(((Map<?, ?>) ext).get("is_mock"))) {
            Object id = ((Map<?, ?>) ext).get("customizeId");
            return id instanceof String ? style(kindOf((String) id)) : null;
        }
        long sender=NativeRead.number(NativeRead.get(message,"getSender"));
        String me=Account.liveId();
        if(me==null||me.isEmpty())me=Account.id();
        if(sender<=0||me==null||me.isEmpty())return null;
        return style(selected(me.equals(Long.toString(sender))));
    }

    private static Drawable art(int k,Context c,float density,boolean mini){
        if(k<PHOTO)return new SpeechArt(k,density,mini);
        if(mini)return MoonBubbles.thumbnail(c);
        return MoonBubbles.saved(c,k==PHOTO?1:0);
    }
    public static Object pictures(Object from) {
        return kept(1, from, "com.ss.android.ugc.aweme.utils.IChatCustomizeImageLoadHelper", to -> (self, method, args) -> {
            if(method.getName().equals("loadPreviewImage") && args!=null && args[0] instanceof ImageView)
                MoonBubbles.prepareTile((ImageView)args[0],args[1]!=null && kind(args[1])==PHOTO);
            int kind = -1;
            if (args != null) for (Object one : args) kind = Math.max(kind, kind(one));
            if (kind >= 0) {
                Context context = Margy.context();
                if(context==null)return pass(to,method,args);
                float density = context == null ? 3f : context.getResources().getDisplayMetrics().density;
                String name = method.getName();
                if (name.equals("canSkipDefaultLoad")) return true;
                if (name.equals("getLoadedDrawable") || name.equals("getImageDrawable")) return art(kind,context,density,false);
                if (name.equals("loadPreviewImage")) {
                    ImageView into = (ImageView) args[0];
                    Drawable small = art(kind,context,density,true);
                    if (Looper.myLooper() == Looper.getMainLooper()) into.setImageDrawable(small); else MAIN.post(() -> into.setImageDrawable(small));
                    return unit();
                }
            }
            return pass(to, method, args);
        });
    }

    private static Object unit() throws Exception {
        Class<?> type = Class.forName("kotlin.Unit", false, MoonChat.class.getClassLoader());
        for (java.lang.reflect.Field one : type.getDeclaredFields())
            if (one.getType() == type) { one.setAccessible(true); return one.get(null); }
        return null;
    }

    public static Object helper(Object from){
        helper=from;
        return kept(2,from,"com.ss.android.ugc.aweme.utils.IChatCustomizeHelper",to->(self,method,args)->{
            if(method.getName().equals("getUserCurrentBubbleStyle")){
                MessageBubbleStyle local=style(selected(true));
                if(local!=null)return local;
            }
            if(method.getName().equals("updateUserBubbleStyleAfterSaving")){
                int k=kind(args[0]);
                SharedPreferences p=prefs();
                if(k==PHOTO||k==RECEIVED){
                    MAIN.post(MoonBubbles::editor);
                    return null;
                }
                if(p!=null)p.edit().putInt(PRESET,k).putBoolean(ENABLED,false).apply();
                if(k>=0) return pass(to,method,new Object[]{NativeRead.get(to,"getUserCurrentBubbleStyle")});
            }
            return pass(to,method,args);
        });
    }

    // Only the original TikTok choice belongs in IMUserSettings.
    public static void sending(Object settings){
        if(settings==null)return;
        try{
            Field field=settings.getClass().getField("chatBubbleId");
            if(kindOf(String.valueOf(field.get(settings)))<0)return;
            Object before=NativeRead.get(helper,"getUserCurrentBubbleStyle");
            long fallback=0;
            if(before instanceof MessageBubbleStyle && kind(before)<0){
                try{fallback=Long.parseLong(((MessageBubbleStyle)before).resourceId);}
                catch(NumberFormatException ignored){}
            }
            field.set(settings,fallback);
        }catch(ReflectiveOperationException error){
            throw new IllegalStateException("Moontok bubble settings",error);
        }
    }
}
