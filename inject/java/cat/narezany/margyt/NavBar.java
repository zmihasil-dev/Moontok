package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * The bottom bar as one rounded capsule: icons in a row, and the tab you are
 * on opened out into a pill with its name beside the icon.
 *
 * TikTok's bar is not replaced. Its tabs stay where they are and go on doing
 * everything they do -- the double tap that refreshes the feed, the hold that
 * switches accounts, the hold the mod adds to the inbox. What changes is what
 * is seen: the bar draws this over itself, its own tabs are clipped down to
 * nothing, and the strip of colour it lay on is put away for as long as the
 * capsule is worn, so the capsule floats on whatever is behind the bar. And
 * because a tab that is open is wider than one that is not, each of
 * TikTok's tabs is moved and stretched, out of sight, to lie under the place
 * its icon is drawn, so a touch lands on the tab it looks like it lands on.
 *
 * Nothing here is known by a name of TikTok's. The bar is the row of equal,
 * clickable groups at the bottom of the screen with one of them selected; a
 * tab's name, its number and its dot are read off the views TikTok puts in
 * it, in whatever language they are in. The first tab is home, the last is
 * the profile, the one before it the inbox and the one in the middle with no
 * name is the button that makes a video. A tab that is none of those keeps
 * the icon TikTok gave it.
 */
final class NavBar {

    private NavBar() {}

    static final String KEY = "nav_capsule";
    /** Whether the bar stays in sight, dimmed like the rest, while the screen saver is on. */
    static final String KEY_KEEP = "nav_keep_dimmed";
    /** How long a touch where the bar was brings it back for. */
    private static final long PEEK = 5000L;

    static final String KEY_CLASSIC = "nav_classic";
    private static volatile Boolean classic;

    static boolean isClassic() {
        Boolean known = classic;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null) return false;
        boolean value = prefs.getBoolean(KEY_CLASSIC, false);
        classic = value;
        return value;
    }

    static void setClassic(boolean value) {
        classic = value;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_CLASSIC, value).apply();
    }

    private static boolean classicBar() {
        return !Design.frosted() && !Design.fluent() && isClassic();
    }

    static boolean isKept() {
        SharedPreferences prefs = prefs();
        return prefs != null && prefs.getBoolean(KEY_KEEP, false);
    }

    static void setKept(boolean kept) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_KEEP, kept).apply();
    }

    private static final int HOME = 0, FRIENDS = 1, CREATE = 2, INBOX = 3, PROFILE = 4, OTHER = 5, MUSIC = 6;
    private static final String[] MUSIC_WORDS = {"музыка", "music", "музика"};
    private static final String MUSIC_OFF = "M486-333q41 0 70-28.42T585-431v-252h86q12.75 0 21.38-8.68 8.62-8.67 8.62-21.5 0-12.82-8.62-21.32-8.63-8.5-21.38-8.5h-96q-12.75 0-21.37 8.62Q545-725.75 545-713v207q-11-9-26.32-14T486-525q-39.06 0-66.03 27.37-26.97 27.36-26.97 67Q393-391 419.97-362q26.97 29 66.03 29ZM260-200q-24 0-42-18t-18-42v-560q0-24 18-42t42-18h560q24 0 42 18t18 42v560q0 24-18 42t-42 18H260Zm0-60h560v-560H260v560ZM140-80q-24 0-42-18t-18-42v-590q0-12.75 8.68-21.38 8.67-8.62 21.5-8.62 12.82 0 21.32 8.62 8.5 8.63 8.5 21.38v590h590q12.75 0 21.38 8.68 8.62 8.67 8.62 21.5 0 12.82-8.62 21.32Q742.75-80 730-80H140Zm120-740v560-560Z";
    private static final String MUSIC_ON = "M486-333q41 0 70-28.42T585-431v-252h86q12.75 0 21.38-8.68 8.62-8.67 8.62-21.5 0-12.82-8.62-21.32-8.63-8.5-21.38-8.5h-96q-12.75 0-21.37 8.62Q545-725.75 545-713v207q-11-9-26.32-14T486-525q-39.06 0-66.03 27.37-26.97 27.36-26.97 67Q393-391 419.97-362q26.97 29 66.03 29ZM260-200q-24 0-42-18t-18-42v-560q0-24 18-42t42-18h560q24 0 42 18t18 42v560q0 24-18 42t-42 18H260ZM140-80q-24 0-42-18t-18-42v-590q0-12.75 8.68-21.38 8.67-8.62 21.5-8.62 12.82 0 21.32 8.62 8.5 8.63 8.5 21.38v590h590q12.75 0 21.38 8.68 8.62 8.67 8.62 21.5 0 12.82-8.62 21.32Q742.75-80 730-80H140Z";
    private static final String[] FRIEND_WORDS = {"друзья", "friends", "друзі"};

    // Google's Material Symbols, the rounded set, as they are published: a square of 960 with its top at -960.
    private static final String HOME_ON = "M160-200v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23"
            + ".5 56.5T720-120H600q-17 0-28.5-11.5T560-160v-200q0-17-11.5-28.5T520-400h-80q-17 0-28.5 11.5T400-360v"
            + "200q0 17-11.5 28.5T360-120H240q-33 0-56.5-23.5T160-200Z";
    private static final String HOME_OFF = "M240-200h120v-200q0-17 11.5-28.5T400-440h160q17 0 28.5 11.5T600-400v200h120v-360L480-740 240-560v360"
            + "Zm-80 0v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23."
            + "5 56.5T720-120H560q-17 0-28.5-11.5T520-160v-200h-80v200q0 17-11.5 28.5T400-120H240q-33 0-56.5-23.5T1"
            + "60-200Zm320-270Z";
    private static final String FRIENDS_ON = "M40-272q0-34 17.5-62.5T104-378q62-31 126-46.5T360-440q66 0 130 15.5T616-378q29 15 46.5 43.5T680-272v"
            + "32q0 33-23.5 56.5T600-160H120q-33 0-56.5-23.5T40-240v-32Zm698 112q11-18 16.5-38.5T760-240v-40q0-44-2"
            + "4.5-84.5T666-434q51 6 96 20.5t84 35.5q36 20 55 44.5t19 53.5v40q0 33-23.5 56.5T840-160H738ZM360-480q-"
            + "66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47Zm400-160q0 66-47 113t-"
            + "113 47q-11 0-28-2.5t-28-5.5q27-32 41.5-71t14.5-81q0-42-14.5-81T544-792q14-5 28-6.5t28-1.5q66 0 113 4"
            + "7t47 113Z";
    private static final String FRIENDS_OFF = "M40-272q0-34 17.5-62.5T104-378q62-31 126-46.5T360-440q66 0 130 15.5T616-378q29 15 46.5 43.5T680-272v"
            + "32q0 33-23.5 56.5T600-160H120q-33 0-56.5-23.5T40-240v-32Zm800 112H738q11-18 16.5-38.5T760-240v-40q0-"
            + "44-24.5-84.5T666-434q51 6 96 20.5t84 35.5q36 20 55 44.5t19 53.5v40q0 33-23.5 56.5T840-160ZM360-480q-"
            + "66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47Zm400-160q0 66-47 113t-"
            + "113 47q-11 0-28-2.5t-28-5.5q27-32 41.5-71t14.5-81q0-42-14.5-81T544-792q14-5 28-6.5t28-1.5q66 0 113 4"
            + "7t47 113ZM120-240h480v-32q0-11-5.5-20T580-306q-54-27-109-40.5T360-360q-56 0-111 13.5T140-306q-9 5-14"
            + ".5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T440-640q0-33-23.5-56.5T360-720q-33 0-56.5 23.5T280-640q0 33"
            + " 23.5 56.5T360-560Zm0 320Zm0-400Z";
    private static final String INBOX_ON = "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5"
            + " 56.5T800-160H160Zm320-287q5 0 10.5-1.5T501-453l283-177q8-5 12-12.5t4-16.5q0-20-17-30t-35 1L480-520 "
            + "212-688q-18-11-35-.5T160-659q0 10 4 17.5t12 11.5l283 177q5 3 10.5 4.5T480-447Z";
    private static final String INBOX_OFF = "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5"
            + " 56.5T800-160H160Zm640-480L501-453q-5 3-10.5 4.5T480-447q-5 0-10.5-1.5T459-453L160-640v400h640v-400Z"
            + "M480-520l320-200H160l320 200ZM160-640v10-59 1-32 32-.5 58.5-10 400-400Z";
    private static final String PROFILE_ON = "M480-480q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM160-240v-32"
            + "q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-272v32q0 33"
            + "-23.5 56.5T720-160H240q-33 0-56.5-23.5T160-240Z";
    private static final String PROFILE_OFF = "M480-480q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM160-240v-32"
            + "q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-272v32q0 33"
            + "-23.5 56.5T720-160H240q-33 0-56.5-23.5T160-240Zm80 0h480v-32q0-11-5.5-20T700-306q-54-27-109-40.5T480"
            + "-360q-56 0-111 13.5T260-306q-9 5-14.5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T560-640q0-33-23.5-56.5T4"
            + "80-720q-33 0-56.5 23.5T400-640q0 33 23.5 56.5T480-560Zm0-80Zm0 400Z";
    private static final String TRAY = "M203 -112Q165 -112 138 -138Q112 -165 112 -203V-757Q112 -795 138 -822Q165 -848 203 -848H757Q795 -848 822 -822Q848 -795 848 -757V-203Q848 -165 822 -138Q795 -112 757 -112Z"
            + "M203 -203H757V-321H640Q610 -283 568 -262Q527 -241 480 -241Q433 -241 392 -262Q350 -283 320 -321H203Z"
            + "M480 -321Q511 -321 538 -337Q565 -353 581 -380Q588 -389 598 -395Q607 -401 619 -401H757V-757H203V-401H341Q353 -401 362 -395Q372 -389 379 -380Q395 -353 422 -337Q449 -321 480 -321Z";
    private static final String TRAY_ON = "M203 -112Q165 -112 138 -138Q112 -165 112 -203V-757Q112 -795 138 -822Q165 -848 203 -848H757Q795 -848 822 -822Q848 -795 848 -757V-203Q848 -165 822 -138Q795 -112 757 -112Z"
            + "M480 -321Q511 -321 538 -337Q565 -353 581 -380Q588 -389 598 -395Q607 -401 619 -401H757V-757H203V-401H341Q353 -401 362 -395Q372 -389 379 -380Q395 -353 422 -337Q449 -321 480 -321Z";
    private static final Path[] TRAYS = new Path[2];

    /** The icon of each kind of tab, open and not. */
    private static final String[][] OUTLINES = {
            {HOME_OFF, HOME_ON}, {FRIENDS_OFF, FRIENDS_ON}, null, {INBOX_OFF, INBOX_ON}, {PROFILE_OFF, PROFILE_ON}, null, {MUSIC_OFF, MUSIC_ON}};
    private static final Path[][] DRAWN = new Path[OUTLINES.length][2];

    /** How long a tab takes to open, in milliseconds. */
    private static final long OPENING = 350L;
    /** How often the colour under the bar is looked at again. */
    private static final long LOOK_AGAIN = 400L;
    private static final int TRIES = 20;
    private static final long BETWEEN = 600L;

    // -------------------------------------------------------------- the switch

    /** Asked on every frame: read from the preferences once, then kept until it is changed here. */
    private static volatile Boolean enabled;

    static boolean isEnabled() {
        if (Version.LITE) return false;
        Boolean known = enabled;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null) return true;
        boolean value = prefs.getBoolean(KEY, true);
        enabled = value;
        return value;
    }

    /** After a backup is restored: read the setting again. */
    private static volatile int length=-1;
    static int lengthPercent(){
        if(length<0){
            SharedPreferences p=prefs();
            if(p==null)return 0;
            length=p.getInt("moon.nav.heldLens",0);
        }
        return length;
    }
    static void lengthPercent(int percent){
        length=percent==0?0:Math.min(190,Math.max(65,percent));
        SharedPreferences p=prefs();
        if(p!=null)p.edit().putInt("moon.nav.heldLens",length).apply();
        for(View bar:new java.util.ArrayList<>(BARS.keySet()))if(bar!=null)bar.invalidate();
    }

    static void reloadSettings() {
        length=-1;

        enabled = null;
        classic = null;
    }

    static void setEnabled(boolean on) {
        enabled = on;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY, on).apply();
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        if (context == null) return null;
        try {
            return context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static int feedRevision(View view){
        Capsule capsule=capsuleOf(view);
        return capsule==null?-1:capsule.revision;
    }

    static boolean overFeed(View view){
        Capsule capsule=capsuleOf(view);
        return capsule!=null&&capsule.worn&&capsule.feed;
    }

    static boolean glassOverFeed(){
        for(View bar:BARS.keySet().toArray(new View[0])){
            Capsule capsule=capsuleOf(bar);
            if(capsule!=null&&capsule.worn&&capsule.feed&&bar.isAttachedToWindow())return true;
        }
        return false;
    }

    static void feedChanged(){
        for(View bar:BARS.keySet().toArray(new View[0])){
            Capsule capsule=capsuleOf(bar);
            if(capsule==null||!capsule.worn||!capsule.feed||!bar.isAttachedToWindow())continue;
            capsule.revision++;
            capsule.refreshLens();
        }
    }

    /** Whether this is a bar the capsule is on, and so one whose background is not to be put back. */
    static boolean wears(View view) {
        Capsule capsule = capsuleOf(view);
        return capsule != null && capsule.worn;
    }

    // ----------------------------------------------------------- finding the bar

    /**
     * The bars the capsule is on. The capsule itself is on the bar, as a tag:
     * it is a drawable, and a drawable keeps the view it is drawn on, so as a
     * value here it kept every bar and its screen alive for good.
     */
    private static final java.util.Map<View, Boolean> BARS = new ViewMap<>();
    private static final int CAPSULE = 0x4D41634E;  // "MAcN"

    private static Capsule capsuleOf(View bar) {
        Object held = bar == null ? null : bar.getTag(CAPSULE);
        return held instanceof Capsule ? (Capsule) held : null;
    }
    private static WeakReference<ViewTreeObserver> watched = new WeakReference<ViewTreeObserver>(null);
    private static WeakReference<View> screen = new WeakReference<View>(null);
    private static long looked;

    private static final ViewTreeObserver.OnPreDrawListener EVERY_FRAME = () -> {
        try {
            boolean on = isEnabled(), any = false;
            for (View bar : BARS.keySet().toArray(new View[0])) {
                Capsule capsule = capsuleOf(bar);
                if (capsule == null || !bar.isAttachedToWindow()) continue;
                any = true;
                if (on) capsule.settle((ViewGroup) bar);
                else capsule.leave((ViewGroup) bar);
            }
            // TikTok builds the bar again now and then without the screen changing
            View root = screen.get();
            long now = SystemClock.uptimeMillis();
            if (on && !any && root != null && now - looked > 2000L) {
                looked = now;
                look(root, TRIES);
            }
        } catch (Throwable ignored) {
            // a bar taken apart in the middle of a frame is looked at again on the next
        }
        return true;
    };

    /** A screen came up. The bar is put together after it, so it is looked for more than once. */
    static void attach(Activity activity) {
        try {
            if (isEnabled()) look(activity.getWindow().getDecorView(), 0);
        } catch (Throwable error) {
            Diary.detail("nav bar: " + error);
        }
    }

    private static void look(final View root, final int attempt) {
        try {
            ViewGroup bar = find(root, root, 0);
            if (bar != null) {
                if (capsuleOf(bar) == null) {
                    bar.setTag(CAPSULE, new Capsule(bar.getResources().getDisplayMetrics().density));
                    BARS.put(bar, Boolean.TRUE);
                    Diary.detail("nav bar: " + bar.getChildCount() + " tabs");
                }
                screen = new WeakReference<View>(root);
                ViewTreeObserver next = root.getViewTreeObserver(), old = watched.get();
                if (next != old && next.isAlive()) {
                    if (old != null && old.isAlive()) old.removeOnPreDrawListener(EVERY_FRAME);
                    next.addOnPreDrawListener(EVERY_FRAME);
                    watched = new WeakReference<ViewTreeObserver>(next);
                }
                bar.invalidate();
            } else if (attempt < TRIES) {
                // No asking whether the window is up: on a cold start it is not
                // yet when the screen says it has come, and a wait posted to a
                // view is kept until it is.
                root.postDelayed(() -> look(root, attempt + 1), BETWEEN);
            }
        } catch (Throwable error) {
            Diary.detail("nav bar: " + error);
        }
    }

    static ViewGroup bar(View root) { return find(root, root, 0); }

    private static Capsule shown(View root) {
        for (View bar : BARS.keySet().toArray(new View[0])) if (bar != null && bar.isAttachedToWindow() && bar.getRootView() == root) return capsuleOf(bar);
        return null;
    }

    // Claim a sequence only if DOWN landed on a real feed tab. A seek that
    // starts above the pill must keep the entire sequence, even across the bar.
    static boolean glassBacking(View view){
        if(!Design.glass())return false;
        Capsule c=shown(view.getRootView());
        if(c==null||!c.worn||!c.feed)return false;
        View bar=c.glassHost.get();
        if(bar==null||view.getHeight()>bar.getHeight()*2)return false;
        for(int i=0;i<5&&bar.getParent() instanceof View;i++){
            bar=(View)bar.getParent();
            if(bar==view)return true;
        }
        return false;
    }

    static final class FeedTouch {
        private Capsule owner;
        private ViewGroup host;
        private Tab start;

        private void clear(){
            if(owner!=null&&owner.dragFrom==start)owner.cancelPress(host);
            owner=null;host=null;start=null;
        }

        boolean dispatch(View root,android.view.MotionEvent event){
            int action=event.getActionMasked();
            if(action!=android.view.MotionEvent.ACTION_DOWN)WavySeek.motion(root,event);
            if(action==android.view.MotionEvent.ACTION_DOWN){
                clear();
                if(!Design.glass()||!root.hasWindowFocus()||CommentStyle.anyOpen())return false;
                Capsule current=shown(root);
                if(current==null||!current.worn||!current.feed||current.awayTo>0f||current.away>.05f)return false;
                View view=current.glassHost.get();
                if(!(view instanceof ViewGroup)||!view.isShown()||view.getAlpha()<.5f)return false;
                view.getLocationOnScreen(current.touchPosition);
                float x=event.getRawX()-current.touchPosition[0],y=event.getRawY()-current.touchPosition[1];
                if(!current.body.contains(x,y)){WavySeek.motion(root,event);return false;}
                float r=current.body.height()*.5f;
                float cx=Math.max(current.body.left+r,Math.min(current.body.right-r,x));
                float dx=x-cx,dy=y-current.body.centerY();
                if(dx*dx+dy*dy>r*r)return false;
                Tab tab=current.tabAt(x);
                if(tab==null||tab.kind==CREATE||tab.kind==MUSIC||!tab.view.isEnabled()||!tab.view.isShown())return false;
                host=(ViewGroup)view;owner=current;start=tab;
            }
            if(owner==null)return false;
            try{
                if(!host.isAttachedToWindow()||!host.isShown()||!owner.worn||!root.hasWindowFocus()
                        ||!Design.glass()||start.view.getParent()!=host){
                    if(owner.dragFrom==start)owner.cancelPress(host);
                }else if(action==android.view.MotionEvent.ACTION_DOWN||owner.dragFrom==start){
                    owner.gesture(start,host,event,true);
                }
                return true;
            }finally{
                if(action==android.view.MotionEvent.ACTION_UP||action==android.view.MotionEvent.ACTION_CANCEL)clear();
            }
        }
    }

    static boolean home(View root) {
        ViewGroup bar = bar(root);
        if (bar == null || !bar.isShown()) return false;
        for (int i = 0; i < bar.getChildCount(); i++) if (bar.getChildAt(i) instanceof ViewGroup) return MusicTab.chosen((ViewGroup) bar.getChildAt(i));
        return false;
    }

    private static ViewGroup find(View view, View root, int depth) {
        if (!(view instanceof ViewGroup) || depth > 30 || view.getVisibility() != View.VISIBLE) return null;
        ViewGroup group = (ViewGroup) view;
        if (isBar(group, root)) return group;
        for (int i = 0; i < group.getChildCount(); i++) {
            ViewGroup found = find(group.getChildAt(i), root, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    /** A row of equal clickable groups across the bottom of the screen, one of them selected. */
    private static boolean isBar(ViewGroup group, View root) {
        int wide = group.getWidth(), tall = group.getHeight();
        if (tall <= 0 || wide < root.getWidth() * 0.9f || tall > root.getHeight() * 0.15f) return false;
        int[] at = new int[2], origin = new int[2];
        group.getLocationOnScreen(at);
        root.getLocationOnScreen(origin);
        if (at[1] - origin[1] < root.getHeight() * 0.8f) return false;
        int tabs = 0, named = 0, selected = 0, width = -1;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            if (!(child instanceof ViewGroup) || !child.isClickable()) return false;
            if (width < 0) width = child.getWidth();
            else if (Math.abs(child.getWidth() - width) > 2) return false;
            tabs++;
            if (name((ViewGroup) child) != null) named++;
            if (child.isSelected()) selected++;
        }
        return tabs >= 3 && tabs <= 6 && named >= 2 && selected == 1 && width > 0;
    }

    // ------------------------------------------------------- reading a tab

    /** What a tab is called: the first text in it that is not a number. */
    private static String name(ViewGroup tab) {
        for (int i = 0; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof TextView)) continue;
            CharSequence text = ((TextView) child).getText();
            if (text == null || text.length() == 0 || text.length() > 24) continue;
            if (TabCount.of(text) == 0) return text.toString();
        }
        return null;
    }

    private static TextView nameView(ViewGroup tab) {
        for (int i = 0; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof TextView)) continue;
            CharSequence text = ((TextView) child).getText();
            if (text != null && text.length() > 0 && TabCount.of(text) == 0) return (TextView) child;
        }
        return null;
    }

    /** The number on a tab, while it is one that is being shown. */
    private static String count(ViewGroup tab) {
        for (int i = 0; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof TextView) || child.getVisibility() != View.VISIBLE) continue;
            if (child.getAlpha() < 0.05f || child.getWidth() == 0) continue;
            CharSequence text = ((TextView) child).getText();
            if (TabCount.of(text) > 0) return text.toString().trim();
        }
        return null;
    }

    /** The small dot TikTok puts on a tab for something new that has no number. */
    private static boolean dot(ViewGroup tab, float unit) {
        for (int i = 1; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof ImageView) || child.getVisibility() != View.VISIBLE) continue;
            if (child.getAlpha() < 0.05f) continue;
            if (child.getWidth() > 0 && child.getWidth() <= 16 * unit && child.getHeight() <= 16 * unit) return true;
        }
        return false;
    }

    private static int kind(ViewGroup tab, int index, int count) {
        String name = name(tab);
        if (name == null && count % 2 == 1 && index == count / 2) return CREATE;
        if (index == 0) return HOME;
        if (index == count - 1) return PROFILE;
        if (index == count - 2 && count >= 4) return INBOX;
        if (MusicTab.isTab(tab)) return MUSIC;
        if (name != null) {
            String said = name.trim().toLowerCase(Locale.ROOT);
            for (String word : MUSIC_WORDS) if (word.equals(said)) return MUSIC;
            for (String word : FRIEND_WORDS) if (word.equals(said)) return FRIENDS;
        }
        return OTHER;
    }

    private static volatile Bitmap portrait;
    private static volatile String portraitOf;
    private static String asked;
    private static long askedAt;

    /**
     * The signed-in person's avatar, small. TikTok's own address for it, which
     * the mod remembers from the profile; fetched once, away from the main
     * thread, and again when the address changes. Null until it is here.
     */
    private static Bitmap face(final View bar) {
        final String address = Account.profileAvatar();
        if (address == null || !address.startsWith("https://")) return null;
        if (address.equals(portraitOf)) return portrait;
        long now = SystemClock.uptimeMillis();
        if (address.equals(asked) && now - askedAt < 60000L) return portrait;
        asked = address;
        askedAt = now;
        Net.away("nav avatar", () -> {
            try {
                byte[] raw = Net.bytes(address);
                if (raw == null) return;
                android.graphics.BitmapFactory.Options how = new android.graphics.BitmapFactory.Options();
                how.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, how);
                how.inSampleSize = 1;
                while (Math.max(how.outWidth, how.outHeight) / how.inSampleSize > 256) how.inSampleSize *= 2;
                how.inJustDecodeBounds = false;
                Bitmap decoded = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, how);
                if (decoded == null) return;
                portrait = decoded;
                portraitOf = address;
                bar.postInvalidate();
            } catch (Throwable error) {
                Diary.detail("nav bar: avatar: " + error);
            }
        });
        return portrait;
    }

    private static Path outline(int kind, boolean open) {
        if (OUTLINES[kind] == null) return null;
        Path known = DRAWN[kind][open ? 1 : 0];
        if (known != null) return known;
        Path path = traced(OUTLINES[kind][open ? 1 : 0]);
        DRAWN[kind][open ? 1 : 0] = path;
        return path;
    }

    private static Path traced(String data) {
        final Path path = new Path();
        NavPlan.trace(data, new NavPlan.Pen() {
            @Override public void move(float x, float y) { path.moveTo(x, y); }
            @Override public void line(float x, float y) { path.lineTo(x, y); }
            @Override public void curve(float x1, float y1, float x2, float y2, float x, float y) {
                path.cubicTo(x1, y1, x2, y2, x, y);
            }
            @Override public void close() { path.close(); }
        });
        return path;
    }

    // ----------------------------------------------------------- one tab, drawn

    private static final class Tab {
        ViewGroup view;
        int kind;
        String name;
        float nameWide;
        String count;
        boolean dot;
        /** How far open it is, nought to one, and where that is heading. */
        float open, from, to;
        long since;
        /** How faint the screen saver has made it. */
        float shown = 1f;
        float left, right;
    }

    // ----------------------------------------------------------- the capsule

    private static final class Capsule extends Drawable {
        private WeakReference<View> glassHost=new WeakReference<View>(null);
        /** Liquid glass: the drop under the chosen tab is held and dragged to another one. */
        private boolean dragging, dragMoved;
        private boolean lensFailed;
        private float dragX, dragDownX;
        private Tab dragFrom;
        /** While the drop is held: the bar recorded on its own, and the glass of the bubble over it. */
        private android.graphics.RenderNode barNode;
        private TabLens bubbleGlass;
        /** Where the drop is along the bar, and how far it has grown into the held lens (0 to 1). */
        private float dropX = Float.NaN, hold;
        private final GlassRail rail=new GlassRail();
        private boolean wasGlass,feed;
        private final Overflow overflow=new Overflow();
        private final int[] parentAt=new int[2],barAt=new int[2];
        private ViewGroup layer;
        private int extra;

        private final class Overflow extends Drawable implements View.OnAttachStateChangeListener {
            @Override public void draw(Canvas canvas){
                View host=glassHost.get();
                if(host==null||layer==null||!worn||!host.isShown()||host.getAlpha()<=.01f)return;
                int saved=canvas.save();
                try{
                    canvas.translate(getBounds().left,getBounds().top+extra);
                    if(host.getAlpha()<1)canvas.saveLayerAlpha(0,-extra,wide,tall+extra,Math.round(255*host.getAlpha()));
                    paintBar(canvas);
                }finally{canvas.restoreToCount(saved);}
            }
            @Override public void onViewAttachedToWindow(View view){}
            @Override public void onViewDetachedFromWindow(View view){lower(view);}
            @Override public void setAlpha(int alpha){}
            @Override public void setColorFilter(ColorFilter filter){}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        }

        private void lower(View bar){
            if(layer==null)return;
            layer.getOverlay().remove(overflow);
            bar.removeOnAttachStateChangeListener(overflow);
            layer=null;
            extra=0;
            bar.invalidate();
        }

        private void positionLens(ViewGroup bar){
            if(!wasGlass||away>=1||!bar.isShown()||(!dragging&&(!animates||hold<=.006f&&motion.rise<=.01f))){
                lower(bar);
                return;
            }
            int pad=Math.round(16*unit);
            ViewGroup outer=bar;
            while(outer.getHeight()<tall+pad&&outer.getParent() instanceof ViewGroup){
                outer=(ViewGroup)outer.getParent();
            }
            if(outer==bar){lower(bar);return;}
            if(layer!=outer){
                lower(bar);
                layer=outer;
                extra=pad;
                bar.addOnAttachStateChangeListener(overflow);
                layer.getOverlay().add(overflow);
                bar.invalidate();
            }
            bar.getLocationInWindow(barAt);
            layer.getLocationInWindow(parentAt);
            int x=barAt[0]-parentAt[0],y=barAt[1]-parentAt[1];
            overflow.setBounds(x,y-pad,x+wide,y+tall+pad);
            if(bar.isDirty()||!dragging||hold<1)overflow.invalidateSelf();
        }
        private int lastTint=-1,lastVideo=-1,videoX,videoY,videoWidth,videoHeight,revision;
        private final int[] videoAt=new int[2];
        private int tabTop,tabBottom;
        private final android.graphics.Rect clip=new android.graphics.Rect();
        private int activeColour,lastBase,lastAccent;
        private final float unit;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint words = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final RectF box = new RectF(), body = new RectF();
        private final android.graphics.Rect NOTHING = new android.graphics.Rect(-2, -2, -1, -1);
        private final PathInterpolator ease = new PathInterpolator(0.2f, 0f, 0f, 1f);
        private Tab[] tabs = new Tab[0];
        private boolean worn;
        private int ground = Color.BLACK, accent;
        private Drawable sampledFrom;
        private long sampledAt;
        /** Until when the bar is back in sight after a touch where it was. */
        private long peekUntil;
        private boolean listening;
        /** How far out of sight the screen saver has put the bar, nought to one, and where that is heading. */
        private float away, awayFrom, awayTo;
        private long awaySince;
        /** The background TikTok gave the bar, kept while the capsule is worn. */
        private Drawable own;
        private boolean ownKept;
        private Bitmap face;
        private android.graphics.BitmapShader faceShader;
        private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final android.graphics.Matrix faceFit = new android.graphics.Matrix();
        private Bitmap pixel;
        private Canvas pixelCanvas;
        private int wide, tall;

        Capsule(float unit) {
            this.unit = unit;
            line.setStyle(Paint.Style.STROKE);
            words.setTextSize(12f * unit);
            small.setTextSize(11f * unit);
            small.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            small.setTextAlign(Paint.Align.CENTER);
        }

        /** Before every frame: what TikTok's bar says now, and whether that is what is drawn. */
        private long readAt;
        private boolean animates = true;
        private static final long READ_EVERY = 250L;

        void settle(ViewGroup bar) {
            if(glassHost.get()!=bar)glassHost=new WeakReference<View>(bar);
            long now = SystemClock.uptimeMillis();
            boolean changed = gather(bar);
            boolean moving = false;
            if(wasGlass!=Design.glass()){
                wasGlass=Design.glass();
                changed=true;
                cancelPress(bar);
                motion.reset();
                bubbleGlass=null;
                barNode=null;
            }
            boolean read = changed || now - readAt >= READ_EVERY;
            if (read) {
                readAt = now;
                animates = Motion.enabled(bar.getContext());
            }
            boolean animated = animates;
            int selected=-1,slot=0;
            for (Tab tab : tabs) {
                float target = MusicTab.chosen(tab.view) ? 1f : 0f;
                if(target>0)selected=slot;
                slot++;
                if (target != tab.to) {
                    tab.from = tab.open;
                    tab.to = target;
                    tab.since = now;
                }
                if (tab.open != tab.to) {
                    float passed = animated && worn ? (now - tab.since) / (float) OPENING : 1f;
                    float curved = Design.frosted() || classicBar()
                            ? ease.getInterpolation(Math.max(0f, passed))
                            : M3Type.spatialSpring(Math.max(0f, passed));
                    tab.open = passed >= 1f ? tab.to : tab.from + (tab.to - tab.from) * curved;
                    changed = true;
                    if (tab.open != tab.to) moving = true;
                }
                // What a tab says is read four times a second rather than on
                // every frame: each reading walks the tab and makes a string or
                // two, and at 120 frames a second that was thousands of them a
                // second for words that change a few times a day.
                if (!read) {
                    float shown = Math.max(0f, Math.min(1f, tab.view.getAlpha()));
                    if (Math.abs(shown - tab.shown) > 0.004f) {
                        tab.shown = shown;
                        changed = true;
                    }
                    continue;
                }
                String name = MoonTabs.title(tab.kind,name(tab.view));
                if (name == null && tab.kind != CREATE) {
                    CharSequence said = tab.view.getContentDescription();
                    if (said != null && said.length() > 0 && said.length() <= 24) name = said.toString();
                }
                if (name == null ? tab.name != null : !name.equals(tab.name)) {
                    tab.name = name;
                    TextView from = nameView(tab.view);
                    words.setTypeface(from != null && from.getTypeface() != null ? from.getTypeface()
                            : Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    tab.nameWide = name == null ? 0f : words.measureText(name);
                    changed = true;
                }
                String count = count(tab.view);
                if (count == null ? tab.count != null : !count.equals(tab.count)) {
                    tab.count = count;
                    changed = true;
                }
                boolean dot = count == null && dot(tab.view, unit);
                if (dot != tab.dot) {
                    tab.dot = dot;
                    changed = true;
                }
                float shown = Math.max(0f, Math.min(1f, tab.view.getAlpha()));
                if (Math.abs(shown - tab.shown) > 0.004f) {
                    tab.shown = shown;
                    changed = true;
                }
            }
            // With the screen saver's eye shut the bar is not dimmed like the
            // rest: it goes altogether, and cannot be touched where it was.
            boolean dimmed = false;
            for (Tab tab : tabs) if (tab.shown < 0.99f) dimmed = true;
            // ...unless it is kept, or the place it was has just been touched
            float out = dimmed && Dim.isEnabled() && !isKept() && now >= peekUntil ? 1f : 0f;
            if (!listening) {
                listening = true;
                bar.setOnTouchListener((touched, event) -> {
                    // its tabs are off the screen while it is away, so a touch
                    // where it was comes here: it brings the bar back for a while
                    if (awayTo < 1f || event.getActionMasked() != android.view.MotionEvent.ACTION_DOWN) return false;
                    peekUntil = SystemClock.uptimeMillis() + PEEK;
                    touched.invalidate();
                    touched.postDelayed(touched::invalidate, PEEK + 50L);
                    return true;
                });
            }
            if (out != awayTo) {
                awayFrom = away;
                awayTo = out;
                awaySince = now;
            }
            if (away != awayTo) {
                float passed = animated && worn ? (now - awaySince) / 200f : 1f;
                away = passed >= 1f ? awayTo : awayFrom + (awayTo - awayFrom) * Math.max(0f, passed);
                changed = true;
                if (away != awayTo) moving = true;
            }
            // whatever TikTok or the theme has painted behind the tabs since the last frame is put away
            Drawable painted = bar.getBackground();
            if (painted != null) {
                own = painted;
                ownKept = true;
                bar.setBackground(null);
                changed = true;
            }
            boolean home=wasGlass&&selected>=0&&tabs[selected].kind==HOME&&away<1;
            int level=wasGlass?GlassTint.get():-1;
            if(home!=feed||lastTint!=level){
                feed=home;
                revision++;
                lastTint=level;
                changed=true;
            }
            if(home&&android.os.Build.VERSION.SDK_INT>=31&&LiveGlass.available()){
                View video=GlassVideo.current(bar.getRootView());
                int generation=video==null?-1:GlassVideo.generation();
                if(generation!=lastVideo){
                    lastVideo=generation;
                    revision++;
                    changed=true;
                }
                if(video!=null){
                    video.getLocationInWindow(videoAt);
                    if(videoX!=videoAt[0]||videoY!=videoAt[1]||videoWidth!=video.getWidth()||videoHeight!=video.getHeight()){
                        revision++;
                        videoX=videoAt[0];videoY=videoAt[1];videoWidth=video.getWidth();videoHeight=video.getHeight();
                        bar.invalidate();
                    }
                }
            }
            if(wasGlass&&tabs.length>=3&&away<1)rail.sync(bar,unit,selected,now,home);
            else rail.restore();
            Bitmap picture = read ? face(bar) : face;
            if (picture != face) {
                face = picture;
                faceShader = picture == null ? null : new android.graphics.BitmapShader(picture,
                        android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
                changed = true;
            }
            int under = under(bar, now), tint = Accent.colour();
            if (under != ground || tint != accent) {
                ground = under;
                accent = tint;
                changed = true;
            }
            if (bar.getWidth() != wide || bar.getHeight() != tall) {
                wide = bar.getWidth();
                tall = bar.getHeight();
                setBounds(0, 0, wide, tall);
                changed = true;
            }
            if (!worn) {
                bar.getOverlay().add(this);
                worn = true;
                changed = true;
            }
            if(tabs.length>0&&(tabTop!=tabs[0].view.getTop()||tabBottom!=tabs[0].view.getBottom())){
                tabTop=tabs[0].view.getTop();
                tabBottom=tabs[0].view.getBottom();
                changed=true;
            }
            if(changed){
                arrange(bar);
                if(wasGlass&&(activeColour==0||lastBase!=ground||lastAccent!=accent)){
                    lastBase=ground;
                    lastAccent=accent;
                    activeColour=readable(accent|0xff000000,ground,Md3.ink(ground),4.5f);
                }
            }
            place();
            positionLens(bar);
            if (moving) bar.postInvalidateOnAnimation();
            else if (changed) bar.invalidate();
        }

        /** The mod's bar was switched off: TikTok's is given back as it was. */
        void leave(ViewGroup bar) {
            if (!worn) return;
            worn = false;
            lower(bar);
            rail.restore();
            cancelPress(bar);
            motion.reset();
            bubbleGlass=null;
            barNode=null;
            bar.getOverlay().remove(this);
            for (Tab tab : tabs) release(tab.view);
            tabs = new Tab[0];
            if (listening) bar.setOnTouchListener(null);
            listening = false;
            if (ownKept && bar.getBackground() == null) bar.setBackground(own);
            own = null;
            ownKept = false;
            sampledFrom = null;
            bar.invalidate();
        }

        private void release(View tab) {
            tab.setTranslationX(0f);
            tab.setScaleX(1f);
            tab.setClipBounds(null);
            tab.setOnTouchListener(null);
        }

        private final GlassMotion motion=new GlassMotion();
        private final int[] touchPosition=new int[2];
        private boolean longFired;
        private void refreshLens(){
            if(layer!=null)overflow.invalidateSelf();
            View host=glassHost.get();
            if(host!=null)host.postInvalidateOnAnimation();
        }
        private final Runnable raise=()->{
            if(dragFrom==null||longFired)return;
            dragging=true;
            refreshLens();
        };
        private final Runnable longPress=()->{
            if(dragFrom==null||dragMoved)return;
            if(dragFrom.view.performLongClick()){
                longFired=true;
                dragging=false;
                refreshLens();
            }
        };

        private void cancelPress(ViewGroup bar){
            bar.removeCallbacks(raise);
            bar.removeCallbacks(longPress);
            dragFrom=null;
            longFired=dragging=dragMoved=false;
            refreshLens();
        }

        private void hold(final Tab tab,final ViewGroup bar){
            tab.view.setOnTouchListener((v,event)->gesture(tab,bar,event,false));
        }

        private boolean gesture(Tab tab,ViewGroup bar,android.view.MotionEvent event,boolean feedCapture){
            final int slop=android.view.ViewConfiguration.get(bar.getContext()).getScaledTouchSlop();
                if(!Design.glass()||tab.kind==CREATE)return false;
                int action=event.getActionMasked();
                if(action==android.view.MotionEvent.ACTION_DOWN){
                    cancelPress(bar);
                    bar.getLocationOnScreen(touchPosition);
                    dragFrom=tab;
                    dragDownX=event.getRawX()-touchPosition[0];
                    dragX=(tab.left+tab.right)*.5f;
                    bar.postDelayed(raise,80);
                    if(!feedCapture&&!MusicTab.isTab(tab.view)&&(tab.view.isLongClickable()||tab.kind==HOME))
                        bar.postDelayed(longPress,android.view.ViewConfiguration.getLongPressTimeout());
                }
                if(tab!=dragFrom)return false;
                if(action==android.view.MotionEvent.ACTION_CANCEL||action==android.view.MotionEvent.ACTION_POINTER_DOWN){
                    cancelPress(bar);
                    return true;
                }
                float x=event.getRawX()-touchPosition[0];
                if(!longFired&&(action==android.view.MotionEvent.ACTION_MOVE||action==android.view.MotionEvent.ACTION_UP)){
                    if(Math.abs(x-dragDownX)>slop){
                        if(!dragMoved){
                            bar.removeCallbacks(longPress);
                            bar.removeCallbacks(raise);
                            bar.requestDisallowInterceptTouchEvent(true);
                        }
                        dragMoved=dragging=true;
                    }
                    if(dragMoved)dragX=GlassMotion.center(x,body.left,body.right,tabs.length);
                    refreshLens();
                }
                if(action==android.view.MotionEvent.ACTION_UP){
                    Tab target=dragMoved?tabAt(dragX):dragFrom;
                    boolean choose=!longFired&&target!=null&&target.kind!=CREATE&&(!dragMoved||target!=dragFrom||!MusicTab.chosen(target.view));
                    cancelPress(bar);
                    if(choose)MusicTab.click(target.view);
                }
                return true;
        }

        private boolean settleDrop(){
            float goal=Float.NaN;
            for(Tab one:tabs)if(one.to>0&&one.kind!=CREATE)goal=(one.left+one.right)*.5f;
            View host=glassHost.get();
            if(host!=null&&dragFrom!=null&&!host.hasWindowFocus())cancelPress((ViewGroup)host);
            boolean moving=motion.advance(SystemClock.uptimeMillis(),dragging?dragX:goal,dragging,animates,unit);
            float edge=body.width()/(tabs.length*2)-3*unit;
            dropX=Float.isNaN(motion.x)?Float.NaN:Math.max(body.left+edge,Math.min(body.right-edge,motion.x));
            hold=Math.max(0,Math.min(1,motion.lift));
            return moving;
        }

        private Tab tabAt(float x) {
            for (Tab one : tabs) if (x >= one.left && x < one.right) return one;
            return null;
        }

        /** The tabs TikTok has in the bar at the moment. True when they are not the ones known. */
        private boolean gather(ViewGroup bar) {
            int count = 0;
            boolean same = true;
            for (int i = 0; i < bar.getChildCount(); i++) {
                View child = bar.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || !(child instanceof ViewGroup)) continue;
                if (count >= tabs.length || tabs[count].view != child) same = false;
                count++;
            }
            if (same && count == tabs.length) return false;
            cancelPress(bar);
            motion.reset();
            for (Tab old : tabs) release(old.view);
            Tab[] next = new Tab[count];
            int at = 0;
            for (int i = 0; i < bar.getChildCount(); i++) {
                View child = bar.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || !(child instanceof ViewGroup)) continue;
                Tab tab = new Tab();
                tab.view = (ViewGroup) child;
                // by its place in the whole bar: a tab TikTok or the mod hides (NoFeed) must not shift the others' icons
                tab.kind = kind(tab.view, i, bar.getChildCount());
                tab.open = tab.from = tab.to = MusicTab.chosen(child) ? 1f : 0f;
                hold(tab, bar);
                next[at++] = tab;
            }
            tabs = next;
            return true;
        }

        /**
         * The colour the capsule's own colours are mixed from: whatever is
         * painted under the bar on the page now showing, so that a light
         * page has a light capsule and a dark one a dark, and the black strip
         * TikTok keeps under a video has a dark one whatever the theme.
         *
         * It used to be the colour TikTok gave the bar, and then the colour
         * of the bar's own ancestors; but the bar is not part of the page it
         * is seen over, and both were dark on a light profile.
         */
        private int under(View bar, long now) {
            if (now - sampledAt < LOOK_AGAIN) return ground;
            sampledAt = now;
            return Md3.under(bar) | 0xFF000000;
        }

        /** Where everything goes along the bar, for how far open each tab is now. */
        private void arrange(ViewGroup bar) {
            if (tabs.length == 0) return;
            float top = tabs[0].view.getTop(), bottom = tabs[0].view.getBottom();
            if (bottom <= top) {
                top = 0f;
                bottom = tall;
            }
            if (Design.fluent()) {
                body.set(0f, top, wide, bottom);
                float cell = 48f * unit, gap = 2f * unit;
                float group = cell * tabs.length + gap * (tabs.length - 1);
                float left = (wide - group) / 2f;
                for (int i = 0; i < tabs.length; i++) {
                    tabs[i].left = left + (cell + gap) * i;
                    tabs[i].right = tabs[i].left + cell;
                }
                return;
            }
            boolean glass = Design.glass();
            if (glass) {
                float available=Math.min(tall,Math.min(47f*unit,bottom-top));
                float height=Math.max(1,available-8f*unit);
                float mid=top+available*.5f+Math.min(3f*unit,Math.max(0f,(bottom-top-available)*.5f+unit));
                float side=Math.min(14*unit,wide*.06f);
                body.set(side,mid-height*.5f,wide-side,mid+height*.5f);
                float left=body.left;
                float each=body.width()/tabs.length;
                for (int i = 0; i < tabs.length; i++) {
                    tabs[i].left = left + each * i;
                    tabs[i].right = left + each * (i + 1);
                }
                return;
            }
            if (classicBar()) {
                float room = Math.min(bottom - top - 6f * unit, 52f * unit);
                float middle = (top + bottom) / 2f;
                float side = 8f * unit;
                body.set(side, middle - room / 2f, wide - side, middle + room / 2f);
                float inside = 4f * unit, left = body.left + inside, right = body.right - inside;
                int centre = tabs.length / 2;
                if (tabs.length % 2 == 1 && tabs[centre].kind == CREATE) {
                    float half = Math.min(32f * unit, (right - left) / tabs.length / 2f);
                    tabs[centre].left = body.centerX() - half;
                    tabs[centre].right = body.centerX() + half;
                    share(0, centre, left, tabs[centre].left);
                    share(centre + 1, tabs.length, tabs[centre].right, right);
                } else {
                    share(0, tabs.length, left, right);
                }
                return;
            }
            body.set(0f, top, wide, bottom);
            float side = 8f * unit;
            float each = (wide - side * 2f) / tabs.length;
            for (int i = 0; i < tabs.length; i++) {
                tabs[i].left = side + each * i;
                tabs[i].right = tabs[i].left + each;
            }
        }

        /** The tabs from one to another, side by side between two places on the bar. */
        private void share(int from, int to, float left, float right) {
            float[] open = new float[to - from], extra = new float[to - from];
            for (int i = from; i < to; i++) {
                open[i - from] = tabs[i].open;
                extra[i - from] = tabs[i].name == null || tabs[i].kind == CREATE ? 0f
                        : tabs[i].nameWide + 8f * unit + badge(tabs[i]);
            }
            float[] edges = NavPlan.edges(right - left, open, extra, 36f * unit);
            for (int i = from; i < to; i++) {
                tabs[i].left = left + edges[i - from];
                tabs[i].right = left + edges[i - from + 1];
            }
        }

        /** Each of TikTok's tabs goes under the place its icon is drawn, so that is where it is touched. */
        private void place() {
            for (int i = 0; i < tabs.length; i++) {
                Tab tab = tabs[i];
                View view = tab.view;
                if (view.getWidth() <= 0) continue;
                // the margins of the bar belong to the tabs at its ends
                float left = i == 0 ? 0f : tab.left, right = i == tabs.length - 1 ? wide : tab.right;
                float shift = (left + right) / 2f - (view.getLeft() + view.getWidth() / 2f);
                // a bar that is out of sight has its tabs off the side of the screen, where no finger is
                if (awayTo >= 1f) shift += wide * 3f;
                float stretch = (right - left) / view.getWidth();
                if (Math.abs(view.getPivotX() - view.getWidth() / 2f) > 0.5f) view.setPivotX(view.getWidth() / 2f);
                if (Math.abs(view.getTranslationX() - shift) > 0.5f) view.setTranslationX(shift);
                if (Math.abs(view.getScaleX() - stretch) > 0.002f) view.setScaleX(stretch);
                // still there and still touched, and not drawn
                if (!view.getClipBounds(clip)||!NOTHING.equals(clip)) view.setClipBounds(NOTHING);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            if(layer==null)paintBar(canvas);
        }

        private void paintBar(Canvas canvas){
            if(GlassBackdrop.capturing)return;
            if (tabs.length == 0 || body.isEmpty() || away >= 1f) return;
            int veil = away > 0f ? canvas.saveLayerAlpha(body.left - unit, body.top - 8f * unit-extra, body.right + unit,
                    body.bottom + unit+extra, Math.round(255f * (1f - away))) : -1;
            int ink = Md3.ink(ground);
            int shell = mix(ground, ink, 0.07f), edge = mix(ground, ink, 0.15f);
            int pill = mix(shell, accent | 0xFF000000, 0.30f);
            int lit = mix(accent | 0xFF000000, ink, 0.40f);
            int quiet = mix(shell, ink, 0.80f);

            if (Design.glass()) {
                if(body.width()<tabs.length*10*unit||body.height()<10*unit){
                    if(veil>=0)canvas.restoreToCount(veil);
                    return;
                }
                if(feed&&android.os.Build.VERSION.SDK_INT>=31)LiveGlass.underRail(canvas,glassHost.get());
                boolean moving=settleDrop();
                float radius=body.height()*.5f;
                fill.setColor(0x10000000);
                box.set(body);
                box.offset(0,unit*2);
                box.inset(-unit,-unit);
                canvas.drawRoundRect(box,radius+unit,radius+unit,fill);
                float amount=Math.max(hold,Math.min(.8f,motion.stretch*3.2f));
                boolean raised=amount>.006f&&!Float.isNaN(dropX);
                boolean lens=raised&&!lensFailed&&android.os.Build.VERSION.SDK_INT>=33&&canvas.isHardwareAccelerated();
                float halfW=motion.lensHalfWidth(body.width()/tabs.length,unit);
                float halfH=motion.lensHalfHeight(radius,unit);
                float cy=body.centerY();
                halfH=Math.min(halfH,Math.min(cy,tall-cy)+extra-unit*.65f);
                if(lengthPercent()>0)halfW*=1f+(lengthPercent()/100f-1f)*hold;
                halfW=Math.min(halfW,wide*.5f-unit);
                float lensX=Math.max(halfW+unit,Math.min(wide-halfW-unit,dropX));
                if(lens){
                    try{
                        if(barNode==null)barNode=new android.graphics.RenderNode("margyt-nav");
                        if(bubbleGlass==null)bubbleGlass=new TabLens();
                        barNode.setPosition(0,-extra,wide,tall+extra);
                        android.graphics.RecordingCanvas inside=barNode.beginRecording(wide,tall+2*extra);
                        try{
                            inside.translate(0,extra);
                            glassBar(inside,ink,shell,lit);
                        }finally{barNode.endRecording();}
                        bubbleGlass.apply(barNode,lensX,cy+extra,halfW,halfH,amount,motion.direction,unit,bright(ground)>.5f);
                        canvas.drawRenderNode(barNode);
                    }catch(RuntimeException|LinkageError error){
                        Diary.note("Tab lens: "+error);
                        lensFailed=true;
                        lens=false;
                    }
                }
                if(!lens){
                    glassBar(canvas,ink,shell,lit);
                    if(raised){
                        box.set(lensX-halfW,cy-halfH,lensX+halfW,cy+halfH);
                        fill.setColor(bright(ground)>.5f?0xff000000:0xffffffff);
                        fill.setAlpha(Math.round(26*amount));
                        canvas.drawRoundRect(box,halfH,halfH,fill);
                        line.setColor(0xffffffff);
                        line.setAlpha(Math.round(84*amount));
                        line.setStrokeWidth(Math.max(1,unit*.7f));
                        canvas.drawRoundRect(box,halfH,halfH,line);
                        line.setAlpha(255);
                    }
                }
                if(moving){
                    if(layer!=null)layer.postInvalidateOnAnimation();
                    View owner=glassHost.get();
                    if(owner!=null)owner.postInvalidateOnAnimation();
                }
                if(veil>=0)canvas.restoreToCount(veil);
                return;
            }
            if (Design.fluent()) {
                taskbar(canvas, ink, shell);
                if (veil >= 0) canvas.restoreToCount(veil);
                return;
            }
            if (classicBar()) {
                drawClassic(canvas, ink, shell, edge, pill, lit, quiet);
                if (veil >= 0) canvas.restoreToCount(veil);
                return;
            }
            boolean dark = bright(ground) < 0.5f;
            int barSurface = Design.m3SurfaceContainer(dark);
            int activePill = Design.m3TonalContainer(dark);
            int activeIcon = Design.m3OnTonalContainer(dark);
            int activeText = Design.m3OnSurface(dark);
            int inactiveColor = Design.m3OnSurfaceVariant(dark);
            int primaryFill = Design.m3Primary(dark);
            int onPrimaryInk = Design.m3OnPrimary(dark);
            int badgeBg = Accent.colour() | 0xFF000000;
            int badgeFg = bright(badgeBg) < 0.6f ? 0xFFFFFFFF : 0xFF161823;

            fill.setColor(barSurface);
            canvas.drawRect(0f, body.top, wide, Math.max(tall, body.bottom), fill);

            float rowH = body.height();
            boolean compact = rowH < 54f * unit;
            float icon = (compact ? 22f : 24f) * unit;
            float pillH = Math.min(32f * unit, Math.max(26f * unit, rowH - 18f * unit));
            float labelSize = (compact ? 11f : 12f) * unit;
            float gap = (compact ? 2f : 3f) * unit;
            float contentH = pillH + gap + labelSize;
            float pillTop = Math.max(body.top + 3f * unit, body.centerY() - contentH / 2f);
            float pillCenterY = pillTop + pillH / 2f;

            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) {
                    saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom,
                            Math.round(seen * 255f));
                }
                float slotW = tab.right - tab.left;
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE && !MoonTabs.custom(CREATE)) {
                    m3Create(canvas, centre, body.centerY(), primaryFill, onPrimaryInk);
                } else {
                    float clamped = Math.max(0f, Math.min(1f, tab.open));
                    if (tab.open > 0.01f) {
                        float fullW = Math.min(56f * unit, Math.max(40f * unit, slotW - 12f * unit));
                        float scale = tab.to > 0.5f
                                ? Math.max(0.25f, 0.25f + 0.75f * tab.open)
                                : Math.max(0.5f, 0.5f + 0.5f * tab.open);
                        float halfW = (fullW / 2f) * scale;
                        box.set(centre - halfW, pillTop, centre + halfW, pillTop + pillH);
                        fill.setColor(activePill);
                        float pillAlpha = tab.to > 0.5f ? Math.min(1f, clamped * 2.2f) : clamped;
                        fill.setAlpha(Math.round(255f * pillAlpha));
                        canvas.drawRoundRect(box, pillH / 2f, pillH / 2f, fill);
                        fill.setAlpha(255);
                    }
                    int iconColor = mix(inactiveColor, activeIcon, clamped);
                    float pop = tab.to > 0.5f && clamped > 0.01f && clamped < 0.99f
                            ? 1f + 0.12f * (float) Math.sin(clamped * Math.PI) : 1f;
                    float iconLeft = centre - icon / 2f;
                    float iconTop = pillCenterY - icon / 2f;
                    if (pop != 1f) {
                        int popSave = canvas.save();
                        canvas.scale(pop, pop, centre, pillCenterY);
                        emblem(canvas, tab, iconLeft, iconTop, icon, iconColor);
                        canvas.restoreToCount(popSave);
                    } else {
                        emblem(canvas, tab, iconLeft, iconTop, icon, iconColor);
                    }
                    if (tab.name != null) {
                        words.setTextSize(labelSize);
                        words.setTypeface(Typeface.create("sans-serif-medium", clamped > 0.5f ? Typeface.BOLD : Typeface.NORMAL));
                        words.setColor(mix(inactiveColor, activeText, clamped));
                        words.setTextAlign(Paint.Align.CENTER);
                        float maxTextW = Math.max(16f * unit, slotW - 6f * unit);
                        String drawn = android.text.TextUtils.ellipsize(tab.name, words, maxTextW, android.text.TextUtils.TruncateAt.END).toString();
                        Paint.FontMetrics fm = words.getFontMetrics();
                        float baseline = pillTop + pillH + gap - fm.ascent;
                        if (baseline + fm.descent > body.bottom - unit) baseline = body.bottom - unit - fm.descent;
                        canvas.drawText(drawn, centre, baseline, words);
                        words.setTextAlign(Paint.Align.LEFT);
                    }
                    if (tab.count != null) {
                        float high = 16f * unit;
                        float across = Math.max(high, small.measureText(tab.count) + 8f * unit);
                        float bLeft = Math.min(tab.right - across - 2f * unit, centre + 4f * unit);
                        float bTop = Math.max(body.top + unit, iconTop - 3f * unit);
                        m3BadgeNumber(canvas, tab.count, bLeft, bTop, badgeBg, badgeFg);
                    } else if (tab.dot) {
                        float dx = Math.min(tab.right - 4f * unit, centre + icon / 2f - 1f * unit);
                        float dy = Math.max(body.top + 4f * unit, iconTop + 3f * unit);
                        m3BadgeDot(canvas, dx, dy, badgeBg);
                    }
                }
                if (saved >= 0) canvas.restoreToCount(saved);
            }
            if (veil >= 0) canvas.restoreToCount(veil);
        }

        private void drawClassic(Canvas canvas, int ink, int shell, int edge, int pill, int lit, int quiet) {
            float round = body.height() / 2f;
            fill.setColor(shell);
            canvas.drawRoundRect(body, round, round, fill);
            line.setStrokeWidth(unit);
            line.setColor(edge);
            box.set(body);
            box.inset(unit / 2f, unit / 2f);
            canvas.drawRoundRect(box, round, round, line);
            float middle = body.centerY(), icon = 24f * unit, gap = 6f * unit;
            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) {
                    saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom, Math.round(seen * 255f));
                }
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE && !MoonTabs.custom(CREATE)) {
                    classicCreate(canvas, centre, middle, ink, lit);
                } else {
                    if (tab.open > 0.01f) {
                        float half = (tab.right - tab.left) / 2f * (0.6f + 0.4f * tab.open);
                        box.set(centre - half, body.top + 4f * unit, centre + half, body.bottom - 4f * unit);
                        fill.setColor(pill);
                        fill.setAlpha(Math.round(255f * Math.min(1f, tab.open * 1.5f)));
                        canvas.drawRoundRect(box, box.height() / 2f, box.height() / 2f, fill);
                        fill.setAlpha(255);
                    }
                    float badge = badge(tab);
                    float room = Math.max(0f, tab.right - tab.left - 2f * 8f * unit - icon - gap - badge);
                    float shrink = tab.name == null || tab.nameWide <= room ? 1f : Math.max(0.82f, room / tab.nameWide);
                    float text = tab.name == null ? 0f : Math.min(tab.nameWide * shrink, room);
                    float content = icon + tab.open * (gap + text + badge);
                    float start = centre - content / 2f;
                    int colour = mix(quiet, lit, tab.open);
                    emblem(canvas, tab, start, middle - icon / 2f, icon, colour);
                    if (tab.name != null && tab.open > 0.05f && text > 0f) {
                        int clip = canvas.save();
                        canvas.clipRect(start + icon, body.top, Math.min(start + icon + gap + text, tab.right), body.bottom);
                        words.setTextSize(13f * unit * shrink);
                        words.setTypeface(Typeface.DEFAULT);
                        words.setTextAlign(Paint.Align.LEFT);
                        words.setColor(colour);
                        words.setAlpha(Math.round(255f * tab.open));
                        Paint.FontMetrics metrics = words.getFontMetrics();
                        canvas.drawText(tab.name, start + icon + gap, middle - (metrics.ascent + metrics.descent) / 2f, words);
                        canvas.restoreToCount(clip);
                    }
                    if (tab.count != null) {
                        float high = 16f * unit;
                        float shutLeft = start + icon - 9f * unit, shutUp = Math.max(body.top + unit, middle - icon / 2f - 5f * unit);
                        float openLeft = start + icon + gap + text + 4f * unit, openUp = middle - high / 2f;
                        classicNumber(canvas, tab.count, shutLeft + (openLeft - shutLeft) * tab.open,
                                shutUp + (openUp - shutUp) * tab.open, mix(shell, pill, tab.open));
                    } else if (tab.dot) {
                        float x = start + icon - 2f * unit, y = middle - icon / 2f + 3f * unit;
                        fill.setColor(shell);
                        canvas.drawCircle(x, y, 5.5f * unit, fill);
                        fill.setColor(accent | 0xFF000000);
                        canvas.drawCircle(x, y, 4f * unit, fill);
                    }
                }
                if (saved >= 0) canvas.restoreToCount(saved);
            }
        }

        private void classicCreate(Canvas canvas, float centre, float middle, int ink, int lit) {
            float half = 15f * unit, round = 11f * unit;
            fill.setColor(lit);
            box.set(centre - 24f * unit, middle - half, centre + 24f * unit, middle + half);
            canvas.drawRoundRect(box, round, round, fill);
            fill.setColor(ink);
            box.set(centre - 20f * unit, middle - half, centre + 20f * unit, middle + half);
            canvas.drawRoundRect(box, round, round, fill);
            line.setStrokeWidth(2.4f * unit);
            line.setColor(bright(ink) < 0.5f ? 0xFFFFFFFF : 0xFF161823);
            line.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(centre - 6.5f * unit, middle, centre + 6.5f * unit, middle, line);
            canvas.drawLine(centre, middle - 6.5f * unit, centre, middle + 6.5f * unit, line);
            line.setStrokeCap(Paint.Cap.BUTT);
        }

        private void classicNumber(Canvas canvas, String count, float left, float up, int around) {
            float high = 16f * unit, across = Math.max(high, small.measureText(count) + 8f * unit);
            box.set(left - 1.5f * unit, up - 1.5f * unit, left + across + 1.5f * unit, up + high + 1.5f * unit);
            fill.setColor(around);
            canvas.drawRoundRect(box, box.height() / 2f, box.height() / 2f, fill);
            box.set(left, up, left + across, up + high);
            fill.setColor(accent | 0xFF000000);
            canvas.drawRoundRect(box, high / 2f, high / 2f, fill);
            small.setColor(bright(accent) < 0.6f ? 0xFFFFFFFF : 0xFF161823);
            Paint.FontMetrics metrics = small.getFontMetrics();
            canvas.drawText(count, box.centerX(), box.centerY() - (metrics.ascent + metrics.descent) / 2f, small);
        }

        private void taskbar(Canvas canvas, int ink, int shell) {
            fill.setColor(shell);
            if (!Design.draw(canvas, this, glassHost.get(), body, 0f, 0f, shell, 0)) {
                fill.setColor((shell & 0xffffff) | 0xE6000000);
                canvas.drawRect(body, fill);
            }
            boolean dark = NavBar.bright(ground) < .5f;
            fill.setColor(dark ? 0x1FFFFFFF : 0x14000000);
            canvas.drawRect(body.left, body.top, body.right, body.top + Math.max(1f, unit * .6f), fill);
            float middle = body.centerY(), icon = 24f * unit, tile = 40f * unit;
            int quiet = mix(ground, ink, 0.86f);
            int indicator = readable(accent | 0xFF000000, ground, ink, 2.2f);
            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom, Math.round(seen * 255f));
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE && !MoonTabs.custom(CREATE)) {
                    float half = 15f * unit;
                    box.set(centre - half, middle - half, centre + half, middle + half);
                    fill.setColor(accent | 0xFF000000);
                    canvas.drawRoundRect(box, 4f * unit, 4f * unit, fill);
                    line.setColor(Md3.ink(accent | 0xFF000000));
                    line.setStrokeWidth(2f * unit);
                    line.setStrokeCap(Paint.Cap.ROUND);
                    float arm = 6f * unit;
                    canvas.drawLine(centre - arm, middle, centre + arm, middle, line);
                    canvas.drawLine(centre, middle - arm, centre, middle + arm, line);
                    line.setStrokeCap(Paint.Cap.BUTT);
                } else {
                    if (tab.open > 0.01f) {
                        box.set(centre - tile / 2f, middle - tile / 2f, centre + tile / 2f, middle + tile / 2f);
                        fill.setColor(dark ? 0xFFFFFFFF : 0xFF000000);
                        fill.setAlpha(Math.round((dark ? 22f : 14f) * Math.min(1f, tab.open * 1.4f)));
                        canvas.drawRoundRect(box, 4f * unit, 4f * unit, fill);
                        float pill = (6f + 10f * tab.open) * unit, thick = 3f * unit;
                        box.set(centre - pill / 2f, middle + tile / 2f - thick - unit, centre + pill / 2f, middle + tile / 2f - unit);
                        fill.setColor(indicator);
                        fill.setAlpha(Math.round(255f * Math.min(1f, tab.open * 1.6f)));
                        canvas.drawRoundRect(box, thick / 2f, thick / 2f, fill);
                    }
                    int colour = mix(quiet, ink, tab.open);
                    emblem(canvas, tab, centre - icon / 2f, middle - icon / 2f - 2f * unit * tab.open, icon, colour);
                    if (tab.count != null) number(canvas, tab.count, centre + icon / 2f - 9f * unit, middle - icon / 2f - 5f * unit, shell);
                    else if (tab.dot) spot(canvas, centre + icon / 2f - 2f * unit, middle - icon / 2f + 3f * unit, shell);
                }
                if (saved >= 0) canvas.restoreToCount(saved);
            }
        }

        /**
         * The bar as Apple's liquid glass tab bar: a capsule of glass, each tab an icon with its
         * name under it, and the chosen one in a lighter drop of glass, in the accent colour.
         */
        private void glassBar(Canvas canvas, int ink, int shell, int lit) {
            float round = body.height() / 2f;
            fill.setColor(shell);
            if (!Design.draw(canvas, this, glassHost.get(), body, round, round, shell, 0)) {
                fill.setColor(GlassTint.fallback(bright(shell)<.5f,GlassTint.get()));
                canvas.drawRoundRect(body, round, round, fill);
            }
            boolean dark = NavBar.bright(ground) < .5f;

            lit=activeColour;
            int quiet=mix(ground,ink,.93f);
            float icon=Math.min(21f*unit,body.height()*.52f),label=Math.min(10f*unit,body.height()*.25f);
            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            if (!Float.isNaN(dropX) && tabs.length > 0 && hold < 0.99f) {
                // the drop: always on the chosen tab, sliding to the next one, fading as it grows into the lens
                float each=body.width()/tabs.length;
                float halfW=(each*.5f-3*unit)*(1+motion.stretch),halfH=(body.height()*.5f-3*unit)*(1-.55f*motion.stretch);
                box.set(dropX - halfW, body.centerY() - halfH, dropX + halfW, body.centerY() + halfH);
                fill.setColor(dark ? 0xFFFFFFFF : 0xFF000000);
                fill.setAlpha(Math.round((dark ? 34f : 20f) * (1f - hold)));
                canvas.drawRoundRect(box,halfH,halfH,fill);
                line.setColor(0xffffffff);
                line.setAlpha(Math.round(42*(1-hold)));
                line.setStrokeWidth(Math.max(1,unit*.65f));
                canvas.drawRoundRect(box,halfH,halfH,line);
                line.setAlpha(255);
            }
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom, Math.round(seen * 255f));
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE && !MoonTabs.custom(CREATE)) {
                    glassCreate(canvas,centre,body.centerY(),ink);
                    if (saved >= 0) canvas.restoreToCount(saved);
                    continue;
                }
                float lift = Float.isNaN(dropX) ? tab.open
                        : Math.max(0f, 1f - Math.abs(centre - dropX) / Math.max(1f, tab.right - tab.left));
                int colour=mix(quiet,lit,lift);
                boolean named = tab.name != null && tab.name.length() > 0;
                float iconTop = named ? body.centerY() - (icon + unit + label) / 2f : body.centerY() - icon / 2f;
                if(hold>0&&lift>0){
                    int iconSave=canvas.save();
                    float zoom=1+.12f*hold*lift;
                    canvas.scale(zoom,zoom,centre,iconTop+icon*.5f);
                    emblem(canvas,tab,centre-icon/2f,iconTop,icon,colour);
                    canvas.restoreToCount(iconSave);
                }else emblem(canvas,tab,centre-icon/2f,iconTop,icon,colour);
                if (named) {
                    words.setTextSize(label);
                    words.setColor(colour);
                    words.setAlpha(255);
                    String name = tab.name;
                    float room = tab.right - tab.left - 4f * unit;
                    if (words.measureText(name) > room) {
                        int keep = words.breakText(name, true, room - words.measureText("…"), null);
                        name = name.substring(0, Math.max(0, keep)) + "…";
                    }
                    canvas.drawText(name,centre-words.measureText(name)*.5f,iconTop+icon+unit-words.ascent(),words);
                    words.setTextSize(13f * unit);
                }
                if (tab.count != null) number(canvas, tab.count, centre + icon / 2f - 6f * unit, iconTop - 4f * unit, shell);
                else if (tab.dot) spot(canvas, centre + icon / 2f - 2f * unit, iconTop + 3f * unit, shell);
                if (saved >= 0) canvas.restoreToCount(saved);
            }
        }

        /** The icon of a tab: one of the mod's, or TikTok's own for a tab the mod has none for. */
        private void emblem(Canvas canvas, Tab tab, float left, float top, float size, int colour) {
            if(MoonTabs.draw(canvas,tab.kind,left,top,size,colour))return;
            Path path = outline(tab.kind, tab.open > 0.5f);
            int saved = canvas.save();
            if (tab.kind == PROFILE && faceShader != null) {
                // the person whose profile it is, in the shape their avatars are in
                float half = size * 0.56f;
                Path shape = AvatarShape.chosenUnit();
                canvas.translate(left + size / 2f, top + size / 2f);
                if (tab.open > 0.01f) {
                    canvas.save();
                    canvas.scale(half + 2f * unit * tab.open, half + 2f * unit * tab.open);
                    fill.setColor(colour);
                    canvas.drawPath(shape, fill);
                    canvas.restore();
                }
                canvas.scale(half, half);
                float side = Math.min(face.getWidth(), face.getHeight());
                faceFit.setTranslate(-face.getWidth() / 2f, -face.getHeight() / 2f);
                faceFit.postScale(2f / side, 2f / side);
                faceShader.setLocalMatrix(faceFit);
                facePaint.setShader(faceShader);
                canvas.drawPath(shape, facePaint);
            } else if (path != null) {
                canvas.translate(left, top);
                canvas.scale(size / 960f, size / 960f);
                canvas.translate(0f, 960f);
                fill.setColor(colour);
                canvas.drawPath(path, fill);
            } else if (tab.view.getChildCount() > 0) {
                View own = tab.view.getChildAt(0);
                if (own.getWidth() > 0 && own.getHeight() > 0) {
                    float scale = size * 1.25f / own.getHeight();
                    canvas.translate(left + size / 2f - own.getWidth() * scale / 2f,
                            top + size / 2f - own.getHeight() * scale / 2f);
                    canvas.scale(scale, scale);
                    try {
                        own.draw(canvas);
                    } catch (Throwable ignored) {
                        // a view that will not draw anywhere but its own place leaves a gap, not a crash
                    }
                }
            }
            canvas.restoreToCount(saved);
        }

        /** The button that makes a video: TikTok's two-coloured lozenge, in the colours of the theme. */
        private void glassCreate(Canvas canvas,float x,float y,int ink){
            float r=7*unit;
            box.set(x-16*unit,y-11.5f*unit,x+16*unit,y+11.5f*unit);
            box.offset(-3*unit,0);
            fill.setColor(0xff73eef1);
            canvas.drawRoundRect(box,r,r,fill);
            box.offset(6*unit,0);
            fill.setColor(0xffff4168);
            canvas.drawRoundRect(box,r,r,fill);
            box.offset(-3*unit,0);
            fill.setColor(ink);
            canvas.drawRoundRect(box,r,r,fill);
            line.setStrokeWidth(2.4f*unit);
            line.setColor(bright(ink)<.5f?0xffffffff:0xff161823);
            line.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(x-6*unit,y,x+6*unit,y,line);
            canvas.drawLine(x,y-6*unit,x,y+6*unit,line);
            line.setStrokeCap(Paint.Cap.BUTT);
        }

        /** The number of unread things, on the corner of an icon. */
        /** The room a tab's number takes beside its name: nothing for a tab with no number. */
        private float badge(Tab tab) {
            return tab.count == null ? 0f : Math.max(16f * unit, small.measureText(tab.count) + 8f * unit) + 4f * unit;
        }

        private void m3Create(Canvas canvas, float centre, float middle, int bg, int fg) {
            float halfW = 24f * unit, halfH = 17f * unit, round = 12f * unit;
            fill.setColor(bg);
            box.set(centre - halfW, middle - halfH, centre + halfW, middle + halfH);
            canvas.drawRoundRect(box, round, round, fill);
            line.setStrokeWidth(2.2f * unit);
            line.setColor(fg);
            line.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(centre - 6.5f * unit, middle, centre + 6.5f * unit, middle, line);
            canvas.drawLine(centre, middle - 6.5f * unit, centre, middle + 6.5f * unit, line);
            line.setStrokeCap(Paint.Cap.BUTT);
        }

        private void m3BadgeNumber(Canvas canvas, String count, float left, float up, int bg, int fg) {
            float high = 16f * unit, across = Math.max(high, small.measureText(count) + 8f * unit);
            box.set(left, up, left + across, up + high);
            fill.setColor(bg);
            canvas.drawRoundRect(box, high / 2f, high / 2f, fill);
            small.setColor(fg);
            Paint.FontMetrics metrics = small.getFontMetrics();
            canvas.drawText(count, box.centerX(), box.centerY() - (metrics.ascent + metrics.descent) / 2f, small);
        }

        private void m3BadgeDot(Canvas canvas, float x, float y, int bg) {
            fill.setColor(bg);
            canvas.drawCircle(x, y, 3f * unit, fill);
        }

        private void number(Canvas canvas, String count, float left, float up, int around) {
            int bg = accent | 0xFF000000;
            int fg = bright(accent) < 0.6f ? 0xFFFFFFFF : 0xFF161823;
            m3BadgeNumber(canvas, count, left, up, bg, fg);
        }

        private void spot(Canvas canvas, float x, float y, int around) {
            m3BadgeDot(canvas, x, y, accent | 0xFF000000);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // From LotusTok (pikmis): contrast as WCAG measures it, for the MD3 chat's colours.
    private static float luminance(int colour) {
        float[] channel = {Color.red(colour) / 255f, Color.green(colour) / 255f, Color.blue(colour) / 255f};
        for (int i = 0; i < 3; i++) {
            channel[i] = channel[i] <= 0.03928f ? channel[i] / 12.92f : (float) Math.pow((channel[i] + 0.055f) / 1.055f, 2.4f);
        }
        return 0.2126f * channel[0] + 0.7152f * channel[1] + 0.0722f * channel[2];
    }

    static float contrast(int one, int other) {
        float a = luminance(one), b = luminance(other);
        return (Math.max(a, b) + 0.05f) / (Math.min(a, b) + 0.05f);
    }

    /** A colour moved toward another, a tenth at a time, until it reads on what it lies on at least as well as is asked. */
    static int readable(int colour, int on, int toward, float least) {
        for (int step = 0; step < 10 && contrast(colour, on) < least; step++) colour = mix(colour, toward, 0.1f);
        return colour;
    }

    static float bright(int colour) {
        return (0.299f * Color.red(colour) + 0.587f * Color.green(colour) + 0.114f * Color.blue(colour)) / 255f;
    }

    static int mix(int from, int to, float how) {
        if (how <= 0f) return from;
        if (how >= 1f) return to;
        return Color.argb(255,
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * how),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * how),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * how));
    }
}
