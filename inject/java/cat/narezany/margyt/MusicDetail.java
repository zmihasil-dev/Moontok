package cat.narezany.margyt;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.view.Gravity;
import android.widget.TextView;

final class MusicDetail {
    private MusicDetail() {}

    private static final int TAG = 0x7e0c0a20;
    private static final String SCREEN = "com.ss.android.ugc.aweme.music.ui.MusicDetailActivity";
    private static final String[] SAVE_WORDS = {"Сохранить звук", "В избранное", "Добавить в избранное", "Add to Favorites", "Save sound", "Сохранить", "Save", "Зберегти", "Сохранено", "Saved", "Збережено", "Добавлено в избранное", "Added to Favorites"};

    static boolean on() {
        return !Version.LITE;
    }

    static TextView blockButton(Activity a){
        View v=a.getWindow().getDecorView().findViewWithTag(TAG);
        if(v instanceof Controls)return ((Controls)v).block;
        return v instanceof TextView?(TextView)v:null;
    }

    static void resumed(final Activity activity) {
        if (!on() || activity == null || !SCREEN.equals(activity.getClass().getName())) return;
        final String id = TikMusic.musicIdOf(activity);
        if (id == null) {
            activity.getWindow().getDecorView().postDelayed(()->{
                if(activity.isDestroyed()||activity.isFinishing())return;
                String resolved=TikMusic.musicIdOf(activity);
                if(resolved!=null){MoonSoundScreen.refresh(activity,resolved,null);if(!MoonSounds.blocked(activity,resolved))place(activity,resolved,0);}
            },600);
            return;
        }
        MoonSoundScreen.refresh(activity,id,null);
        if(!MoonSounds.blocked(activity,id))place(activity, id, 0);
    }

    private static void place(final Activity activity, final String id, final int attempt) {
        if (activity.isFinishing() || activity.isDestroyed() || MoonSounds.blocked(activity,id)) return;
        View root = activity.getWindow().getDecorView();
        View had = root.findViewWithTag(TAG);
        if (had != null) {
            if(id.equals(had.getTag(0x7e0c0a21))){
                if(had instanceof Controls)MoonSoundScreen.refresh(activity,id,((Controls)had).block);
                else if(had instanceof TextView)MoonSoundScreen.refresh(activity,id,(TextView)had);
                return;
            }
            if(had.getParent() instanceof ViewGroup)((ViewGroup)had.getParent()).removeView(had);
        }
        View save = anchor(root);
        if (save == null || !(save.getParent() instanceof LinearLayout)
                || ((LinearLayout)save.getParent()).getOrientation()!=LinearLayout.VERTICAL) {
            if (attempt < 6) root.postDelayed(() -> place(activity, id, attempt + 1), 240);
            else {
                View content=activity.findViewById(android.R.id.content);
                if(!(content instanceof android.widget.FrameLayout))return;
                TextView button=TuneViews.pill(activity,MoonSounds.label(activity,id),"block",0xffffffff,0xef28282d,
                    v->MoonSounds.confirm(activity,id,null,()->MoonSoundScreen.refresh(activity,id,(TextView)v)));
                button.setTag(TAG);
                button.setSingleLine(false);
                button.setMaxLines(2);
                button.setTag(0x7e0c0a21,id);
                android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                lp.bottomMargin=TuneParts.dp(activity,106);
                ((ViewGroup)content).addView(button,lp);
            }
            return;
        }
        ViewGroup column = (ViewGroup) save.getParent();
        Skin skin = Skin.onPage(activity, Md3.behind(save));
        final Controls controls = new Controls(activity, skin,id);
        controls.setTag(TAG);
        controls.setTag(0x7e0c0a21,id);
        ViewGroup.MarginLayoutParams where = column instanceof LinearLayout
                ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                : new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int side = TuneParts.dp(activity, 14);
        where.setMargins(side, TuneParts.dp(activity, 6), side, TuneParts.dp(activity, 2));
        column.addView(controls, column.indexOfChild(save) + 1, where);
        Net.away("music detail", () -> {
            try {
                final Tune tune = TikMusic.detail(id);
                activity.runOnUiThread(() -> controls.tune(tune));
            } catch (Throwable error) {
                Diary.note("music detail " + id + ": " + error);
                activity.runOnUiThread(controls::failed);
            }
        });
    }

    private static final class Controls extends LinearLayout implements TunePlayer.Listener, Tunes.Watcher {
        private final Activity activity;
        private final TuneParts.Wave wave;
        private final TuneParts.Button back10, play, ahead10;
        private final TextView like, profile, block;
        private final int ink, primary, onPrimary, tonal, onTonal, soft;
        private Tune tune;
        private boolean broken;

        Controls(Activity activity, Skin skin,String id) {
            super(activity);
            this.activity = activity;
            setOrientation(VERTICAL);
            boolean dark = skin.dark();
            ink = dark ? 0xFFF2F2F2 : 0xFF151515;
            soft = dark ? 0xFFB0B0B0 : 0xFF5E5E5E;
            primary = Design.m3Primary(skin);
            onPrimary = Design.m3OnPrimary(skin);
            tonal = Design.m3TonalContainer(skin);
            onTonal = Design.m3OnTonalContainer(skin);
            wave = new TuneParts.Wave(activity);
            wave.colours(primary, TuneParts.alpha(primary, 0.28f), soft);
            wave.listener(new TuneParts.Wave.Listener() {
                @Override
                public void moved(float progress) {
                }

                @Override
                public void ended(float progress) {
                    if (tune == null) return;
                    if (!TunePlayer.isCurrent(tune)) {
                        TunePlayer.play(tune);
                        return;
                    }
                    long end = TunePlayer.duration();
                    if (end > 0) TunePlayer.seek((long) (end * progress));
                }
            });
            addView(wave, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER);
            back10 = new TuneParts.Button(activity, 28);
            back10.colours(0, ink);
            back10.glyph("replay_10");
            back10.setOnClickListener(v -> {
                if (tune != null && TunePlayer.isCurrent(tune)) TunePlayer.skip(-10000);
            });
            play = new TuneParts.Button(activity, 34);
            play.colours(primary, onPrimary);
            play.glyph("play_arrow_fill");
            play.pressScale(0.9f);
            play.setOnClickListener(v -> {
                if (tune != null) TunePlayer.toggle(tune);
            });
            ahead10 = new TuneParts.Button(activity, 28);
            ahead10.colours(0, ink);
            ahead10.glyph("forward_10");
            ahead10.setOnClickListener(v -> {
                if (tune != null && TunePlayer.isCurrent(tune)) TunePlayer.skip(10000);
            });
            int d = TuneParts.dp(activity, 1);
            row.addView(back10, new LayoutParams(52 * d, 52 * d));
            LayoutParams playAt = new LayoutParams(72 * d, 72 * d);
            playAt.setMargins(28 * d, 0, 28 * d, 0);
            row.addView(play, playAt);
            row.addView(ahead10, new LayoutParams(52 * d, 52 * d));
            addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            LinearLayout buttons = new LinearLayout(activity);
            buttons.setGravity(Gravity.CENTER);
            like = TuneViews.pill(activity, Local.of("В мою музыку"), "favorite", onTonal, tonal, v -> {
                if (tune == null) return;
                Tunes.toggle(tune);
                v.setScaleX(0.9f);
                v.setScaleY(0.9f);
                v.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
            });
            profile = TuneViews.pill(activity, Local.of("В профиль"), "account_circle", onTonal, tonal, v -> {
                if (tune != null) ProfileTrack.add(activity, tune);
            });
            LayoutParams likeAt = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            likeAt.rightMargin = 4 * d;
            buttons.addView(like, likeAt);
            LayoutParams profileAt = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            profileAt.leftMargin = 4 * d;
            buttons.addView(profile, profileAt);
            LayoutParams buttonsAt = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            buttonsAt.topMargin = 10 * d;
            addView(buttons, buttonsAt);
            block=TuneViews.pill(activity,MoonSounds.label(activity,id),"block",onTonal,tonal,
                v->MoonSounds.confirm(activity,id,tune==null?null:tune.title,()->MoonSoundScreen.refresh(activity,id,(TextView)v)));
            LayoutParams blockAt=new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT);
            block.setSingleLine(false);
            block.setMaxLines(2);
            blockAt.topMargin=8*d;
            addView(block,blockAt);
            fill();
        }

        void tune(Tune tune) {
            this.tune = tune;
            broken = false;
            fill();
        }

        void failed() {
            broken = true;
            fill();
        }

        private void fill() {
            boolean ready = tune != null;
            boolean mine = ready && TunePlayer.isCurrent(tune);
            boolean waiting = (!ready && !broken) || (mine && TunePlayer.loading());
            boolean playing = mine && TunePlayer.playing();
            play.loading(waiting);
            play.glyph(playing ? "pause_fill" : "play_arrow_fill");
            play.shape(playing ? 0.3f : 0.5f, 0.2f, true);
            play.setAlpha(broken ? 0.4f : 1f);
            back10.setAlpha(mine ? 1f : 0.4f);
            ahead10.setAlpha(mine ? 1f : 0.4f);
            long length = mine ? TunePlayer.duration() : ready ? tune.duration : 0;
            long pos = mine ? TunePlayer.position() : 0;
            wave.duration(length);
            if (!wave.dragging()) wave.progress(length > 0 ? pos / (float) length : 0f);
            wave.playing(playing);
            boolean liked = ready && Tunes.isLiked(tune);
            like.setText(liked ? Local.of("В моей музыке") : Local.of("В мою музыку"));
            android.graphics.drawable.Drawable heart = SettingsGlyph.make(liked ? "favorite_fill" : "favorite", liked ? primary : onTonal);
            if (heart != null) {
                int s = TuneParts.dp(activity, 18);
                heart.setBounds(0, 0, s, s);
                like.setCompoundDrawables(heart, null, null, null);
            }
            like.setAlpha(ready ? 1f : 0.5f);
            profile.setAlpha(ready ? 1f : 0.5f);
        }

        @Override
        public void changed() {
            fill();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            TunePlayer.listen(this);
            Tunes.watch(this);
            fill();
        }

        @Override
        protected void onDetachedFromWindow() {
            TunePlayer.unlisten(this);
            Tunes.forget(this);
            super.onDetachedFromWindow();
        }
    }

    private static View anchor(View root) {
        int id = root.getResources().getIdentifier("g_v", "id", root.getContext().getPackageName());
        if (id != 0) {
            View found = root.findViewById(id);
            if (found != null && found.getVisibility() == View.VISIBLE && found.getParent() instanceof LinearLayout) return found;
        }
        View button = byWords(root, 0);
        if (button == null) return null;
        View up = button;
        while (up.getParent() instanceof View && !(up.getParent() instanceof LinearLayout && ((View) up.getParent()).getHeight() > up.getHeight() * 2)) {
            up = (View) up.getParent();
        }
        return up;
    }

    private static View byWords(View view, int depth) {
        if (view == null || depth > 40 || view.getVisibility() != View.VISIBLE) return null;
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            CharSequence said = view.getContentDescription();
            for (String word : SAVE_WORDS) {
                if ((text != null && word.contentEquals(text.toString().trim())) || (said != null && word.contentEquals(said.toString().trim()))) return view;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = byWords(group.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }
}
