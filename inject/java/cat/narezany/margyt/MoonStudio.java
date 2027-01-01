package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

final class MoonStudio {
    interface Pick { void accept(int value); }
    interface Picker { void edit(String name, int colour, Pick done); }
    private final SettingsActivity host;
    private final Picker picker;
    private final Dialog dialog;
    private final SharedPreferences prefs;
    private final String[] roles = {"background","text","accent","nickname","nav_icon","selected_tab"};
    private final String[] titles = {MoonLang.ui("Фон"),MoonLang.ui("Текст"),MoonLang.ui("Акцент"),MoonLang.ui("Ник"),MoonLang.ui("Навигация"),MoonLang.ui("Активная вкладка")};
    private final int[] draft = new int[6];
    private final LinearLayout body;
    private final LinearLayout shapes;

    MoonStudio(SettingsActivity activity, Picker editor, Runnable changed) {
        host = activity;
        picker = editor;
        prefs = AccountAppearance.prefs(host);
        int[] defaults = {Themes.backgroundInUse(), Themes.text(), Accent.colour(),
                Themes.text(), Themes.text(), Accent.colour()};
        for (int i=0;i<draft.length;i++) {
            int value = AppearanceColors.get(roles[i]);
            draft[i] = (value == 0 ? defaults[i] : value) | 0xff000000;
        }
        dialog = new Dialog(host, android.R.style.Theme_DeviceDefault_NoActionBar);
        ScrollView scroll = new ScrollView(host);
        dialog.getWindow().setStatusBarColor(host.studioSkin().page);
        dialog.getWindow().setNavigationBarColor(host.studioSkin().page);
        if(Design.glass())scroll.setBackground(GlassBackdrop.page(host.studioSkin().page));
        else scroll.setBackgroundColor(host.studioSkin().page);
        body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0,dp(8),0,dp(42));
        scroll.addView(body);
        shapes=new LinearLayout(host);
        shapes.setPadding(dp(16),0,dp(16),dp(12));
        shapes.setOrientation(LinearLayout.VERTICAL);
        new MoonShapeEditor(host,prefs,shapes,picker);
        dialog.setContentView(scroll);
        render(changed);
        dialog.show();
    }

    private int dp(int n) { return Math.round(n*host.getResources().getDisplayMetrics().density); }
    private void fill(View v,int colour) {
        GradientDrawable bg = new Design.FixedGradient();
        bg.setColor(colour);
        bg.setCornerRadius(dp(8));
        v.setBackground(bg);
    }
    private TextView label(LinearLayout parent,String text,int size,int colour) {
        TextView v = new TextView(host);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(colour);
        v.setPadding(dp(12),dp(12),dp(12),dp(12));
        parent.addView(v);
        return v;
    }
    private void edit(View v,int id,Runnable changed) {
        v.setOnClickListener(t -> picker.edit(titles[id],draft[id],value -> {
            draft[id] = value | 0xff000000;
            render(changed);
        }));
    }
    private boolean formsOpen;
    private void render(Runnable changed) {
        body.removeAllViews();
        Skin skin=host.studioSkin();
        body.addView(host.studioTop(dialog::dismiss));
        body.addView(host.header(MoonLang.ui("Профиль")));
        LinearLayout group=host.card();
        group.addView(host.actionRow("account_circle",MoonLang.ui("Стиль профиля"),MoonLang.ui("Шапка, аватар и статистика"),()->new MoonProfileEditor(host,picker)));
        group.addView(host.line());
        group.addView(host.actionRow("view_compact",MoonLang.ui("Положение аватара"),MoonDock.description(host),()->MoonDock.menu(host,()->render(changed))));
        group.addView(host.line());
        group.addView(host.actionRow("animation",MoonLang.ui("Расстановка в профиле"),MoonLang.ui("Двигай элементы пальцем"),()->MoonArrange.menu(host)));
        group.addView(host.line());
        group.addView(host.actionRow("image",MoonLang.ui("Фоны профиля и комментариев"),MoonLang.ui("Галерея и общие фоны"),()->MoonWalls.open(host)));
        body.addView(host.wrap(group));
        body.addView(host.header(MoonLang.ui("Лента и навигация")));
        body.addView(host.actionRow("view_compact",MoonLang.ui("Нижняя панель"),MoonLang.ui("Иконки и подписи вкладок"),()->MoonTabs.open(host)));
        body.addView(host.actionRow("chat",MoonLang.ui("Пузыри сообщений"),Text.pick("Фото, форма и цвета сообщений","Фото, форма й кольори повідомлень","Message photos, shapes and colors"),()->MoonBubbles.open(host,picker)));
        group=host.card();
        group.addView(host.actionRow("animation",MoonLang.ui("Линза при удержании"),MoonLang.ui("Длина стекла под пальцем"),()->MoonProfileEditor.navigation(host)));
        group.addView(host.line());
        group.addView(host.moonGlassTint());
        group.addView(host.line());
        group.addView(host.moonRefraction());
        group.addView(host.line());
        group.addView(host.liveToggleRow("volume_up",MoonLang.ui("Стеклянная громкость"),MoonVolume.enabled(host),on->MoonVolume.enable(host,on)));
        group.addView(host.volumePosition(dialog.getWindow()));
        group.addView(host.line());
        group.addView(host.actionRow("image",MoonLang.ui("Лайк двойным тапом"),MoonIcons.get(MoonIcons.DOUBLE_TAP)==null?MoonLang.ui("Обычное сердце"):MoonLang.ui("Своя картинка"),()->MoonHeart.choose(host,()->render(changed))));
        group.addView(host.line());
        group.addView(host.actionRow("palette",MoonLang.ui("Кнопки ленты"),formsOpen?MoonLang.ui("Свернуть"):MoonLang.ui("Картинки, формы и эффекты нажатия"),()->{
            formsOpen=!formsOpen;render(changed);
        }));
        body.addView(host.wrap(group));
        if(formsOpen)body.addView(shapes,new LinearLayout.LayoutParams(-1,-2));
        body.addView(host.header(MoonLang.ui("Палитра ленты")));
        LinearLayout preview = new LinearLayout(host);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(8),dp(12),dp(8),dp(12));
        fill(preview,draft[0]);
        LinearLayout.LayoutParams frame=new LinearLayout.LayoutParams(-1,-2);
        frame.setMargins(dp(16),0,dp(16),dp(8));
        body.addView(preview,frame);
        edit(preview,0,changed);
        edit(label(preview,MoonLang.ui("Подписки     •     Для тебя"),16,draft[5]),5,changed);
        TextView plus = label(preview,MoonLang.ui("＋ Подписаться"),15,draft[2]);
        plus.setGravity(Gravity.END);
        edit(plus,2,changed);
        edit(label(preview,"@Mihasil_rbx",19,draft[3]),3,changed);
        edit(label(preview,MoonLang.ui("Лунная ночь  #moontok"),15,draft[1]),1,changed);
        edit(label(preview,MoonLang.ui("⌂ Главная       ✉ Входящие       ♙ Профиль"),13,draft[4]),4,changed);
        group=host.card();
        for (int i=0;i<draft.length;i++) {
            if(i>0)group.addView(host.line());
            TextView row = label(group,titles[i]+String.format(Locale.ROOT,"    #%06X",draft[i]&0xffffff),16,skin.text);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(draft[i]);
            dot.setStroke(dp(1),0xff77797d);
            dot.setBounds(0,0,dp(22),dp(22));
            row.setCompoundDrawables(null,null,dot,null);
            edit(row,i,changed);
        }
        body.addView(host.wrap(group));
        if (MoonCode.contrast(draft[0],draft[1]) < 4.5)
            label(body,MoonLang.ui("Текст может сливаться с фоном"),14,skin.text);
        body.addView(host.header(MoonLang.ui("Мои палитры · удерживай для сохранения")));
        LinearLayout slots = new LinearLayout(host);
        body.addView(host.wrap(slots));
        for(int i=1;i<=3;i++) {
            String key="moon.slot."+i+".";
            TextView slot=label(slots,"  "+i+(prefs.contains(key+0)?"  ●":"  ○"),17,skin.text);
            slot.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
            slot.setGravity(Gravity.CENTER);
            slot.setOnLongClickListener(v -> {
                SharedPreferences.Editor store=prefs.edit();
                for(int k=0;k<draft.length;k++) store.putInt(key+k,draft[k]);
                store.apply();
                Toast.makeText(host,MoonLang.ui("Палитра сохранена"),Toast.LENGTH_SHORT).show();
                render(changed);
                return true;
            });
            slot.setOnClickListener(v -> {
                if(!prefs.contains(key+0)) {
                    Toast.makeText(host,MoonLang.ui("Удерживай номер для сохранения"),Toast.LENGTH_SHORT).show();
                    return;
                }
                for(int k=0;k<draft.length;k++) draft[k]=prefs.getInt(key+k,draft[k]);
                render(changed);
            });
        }
        LinearLayout share = host.card();
        label(share,MoonLang.ui("Копировать код"),15,skin.text).setOnClickListener(v -> {
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                    host.getSystemService(Activity.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MoonStudio",MoonCode.encode(draft)));
            Toast.makeText(host,MoonLang.ui("Код палитры скопирован"),Toast.LENGTH_SHORT).show();
        });
        share.addView(host.line());
        label(share,MoonLang.ui("Ввести код"),15,skin.text).setOnClickListener(v -> {
            EditText field = new EditText(host);
            field.setHint("MOON1-…");
            field.setMaxLines(4);
            android.app.AlertDialog input = new android.app.AlertDialog.Builder(host)
                    .setTitle(MoonLang.ui("Код палитры")).setView(field)
                    .setPositiveButton(MoonLang.ui("Просмотр"),null).setNegativeButton(MoonLang.ui("Отмена"),null).show();
            input.getButton(-1).setOnClickListener(button -> {
                int[] decoded = MoonCode.decode(field.getText().toString());
                if (decoded == null) {
                    field.setError(MoonLang.ui("Нужен код MOON1 с шестью цветами"));
                    return;
                }
                System.arraycopy(decoded,0,draft,0,draft.length);
                input.dismiss();
                render(changed);
            });
        });
        body.addView(host.wrap(share));
        TextView apply = label(body,MoonLang.ui("Применить палитру"),17,skin.page);
        apply.setLayoutParams(new LinearLayout.LayoutParams(frame));
        apply.setGravity(Gravity.CENTER);
        if(Design.glass())apply.setBackground(new MoonGlass(apply,null,skin.text,skin.page,dp(22)));
        else fill(apply,skin.text);
        apply.setOnClickListener(v -> {
            Themes.setMaterial(false);
            Themes.setEnabled(true);
            Themes.setStrength(100);
            Themes.setBackground(draft[0]);
            Themes.setText(draft[1]);
            for(int i=0;i<draft.length;i++) AppearanceColors.set(roles[i],draft[i]);
            dialog.dismiss();
            changed.run();
        });
        label(body,MoonLang.ui("Закрыть MoonStudio"),15,skin.muted()).setOnClickListener(v -> dialog.dismiss());
    }
}
