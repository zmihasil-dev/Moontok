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
    private final Activity host;
    private final Picker picker;
    private final Dialog dialog;
    private final SharedPreferences prefs;
    private final String[] roles = {"background","text","accent","nickname","nav_icon","selected_tab"};
    private final String[] titles = {"Фон","Текст","Акцент","Ник","Навигация","Активная вкладка"};
    private final int[] draft = new int[6];
    private final LinearLayout body;
    private final LinearLayout shapes;

    MoonStudio(Activity activity, Picker editor, Runnable changed) {
        host = activity;
        picker = editor;
        prefs = AccountAppearance.prefs(host);
        int[] defaults = {Themes.backgroundInUse(), Themes.text(), Accent.colour(),
                Themes.text(), Themes.text(), Accent.colour()};
        for (int i=0;i<draft.length;i++) {
            int value = AppearanceColors.get(roles[i]);
            draft[i] = (value == 0 ? defaults[i] : value) | 0xff000000;
        }
        dialog = new Dialog(host, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ScrollView scroll = new ScrollView(host);
        scroll.setBackgroundColor(0xff111213);
        body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(40),dp(20),dp(42));
        scroll.addView(body);
        shapes=new LinearLayout(host);
        shapes.setOrientation(LinearLayout.VERTICAL);
        new MoonShapeEditor(host,prefs,shapes);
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
        label(body,"MoonStudio",27,0xfffafafa);
        label(body,"Профиль",16,0xff9fbbb7);
        TextView profile=label(body,"Аватар, шапка и статистика    ›",17,Color.WHITE);
        fill(profile,0xff242628);
        profile.setOnClickListener(v->new MoonProfileEditor(host,picker));
        TextView move=label(body,"Переместить элементы пальцем    ›",17,Color.WHITE);
        move.setOnClickListener(v->MoonArrange.menu(host));
        TextView walls=label(body,"Фоны профиля и комментариев    ›",17,Color.WHITE);
        walls.setOnClickListener(v->MoonWalls.open(host));
        label(body,"Нижняя панель",16,0xff9fbbb7);
        TextView navigation=label(body,"Линза при удержании    ›",17,Color.WHITE);
        navigation.setOnClickListener(v->MoonProfileEditor.navigation(host));
        TextView form=label(body,"Формы кнопок ленты   ＋",17,Color.WHITE);
        fill(form,0xff242628);
        if(!formsOpen)shapes.setVisibility(View.GONE);
        form.setText(formsOpen?"Формы кнопок ленты   −":"Формы кнопок ленты   ＋");
        form.setOnClickListener(v->{
            formsOpen=!formsOpen;
            shapes.setVisibility(formsOpen?View.VISIBLE:View.GONE);
            form.setText(formsOpen?"Формы кнопок ленты   −":"Формы кнопок ленты   ＋");
        });
        body.addView(shapes,new LinearLayout.LayoutParams(-1,-2));
        label(body,"Палитра ленты",19,Color.WHITE);
        LinearLayout preview = new LinearLayout(host);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(8),dp(12),dp(8),dp(12));
        fill(preview,draft[0]);
        body.addView(preview);
        edit(preview,0,changed);
        edit(label(preview,"Подписки     •     Для тебя",16,draft[5]),5,changed);
        TextView plus = label(preview,"＋ Подписаться",15,draft[2]);
        plus.setGravity(Gravity.END);
        edit(plus,2,changed);
        edit(label(preview,"@Mihasil_rbx",19,draft[3]),3,changed);
        edit(label(preview,"Лунная ночь  #moontok",15,draft[1]),1,changed);
        edit(label(preview,"⌂ Главная       ✉ Входящие       ♙ Профиль",13,draft[4]),4,changed);
        label(body,"Палитра",19,Color.WHITE);
        for (int i=0;i<draft.length;i++) {
            TextView row = label(body,titles[i]+String.format(Locale.ROOT,"    #%06X",draft[i]&0xffffff),16,0xffeeeeee);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(draft[i]);
            dot.setStroke(dp(1),0xff77797d);
            dot.setBounds(0,0,dp(22),dp(22));
            row.setCompoundDrawables(null,null,dot,null);
            edit(row,i,changed);
        }
        if (MoonCode.contrast(draft[0],draft[1]) < 4.5)
            label(body,"Текст может сливаться с фоном",14,0xffffba85);
        label(body,"Мои палитры · удерживай для сохранения",14,0xffbabdc1);
        LinearLayout slots = new LinearLayout(host);
        body.addView(slots);
        for(int i=1;i<=3;i++) {
            String key="moon.slot."+i+".";
            TextView slot=label(slots,"  "+i+(prefs.contains(key+0)?"  ●":"  ○"),17,0xfff7f7f7);
            slot.setMinimumWidth(dp(78));
            slot.setOnLongClickListener(v -> {
                SharedPreferences.Editor store=prefs.edit();
                for(int k=0;k<draft.length;k++) store.putInt(key+k,draft[k]);
                store.apply();
                Toast.makeText(host,"Палитра сохранена",Toast.LENGTH_SHORT).show();
                render(changed);
                return true;
            });
            slot.setOnClickListener(v -> {
                if(!prefs.contains(key+0)) {
                    Toast.makeText(host,"Удерживай номер для сохранения",Toast.LENGTH_SHORT).show();
                    return;
                }
                for(int k=0;k<draft.length;k++) draft[k]=prefs.getInt(key+k,draft[k]);
                render(changed);
            });
        }
        LinearLayout share = new LinearLayout(host);
        body.addView(share);
        label(share,"Копировать код",15,0xfff7f7f7).setOnClickListener(v -> {
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                    host.getSystemService(Activity.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MoonStudio",MoonCode.encode(draft)));
            Toast.makeText(host,"Код палитры скопирован",Toast.LENGTH_SHORT).show();
        });
        label(share,"Ввести код",15,0xfff7f7f7).setOnClickListener(v -> {
            EditText field = new EditText(host);
            field.setHint("MOON1-…");
            field.setMaxLines(4);
            android.app.AlertDialog input = new android.app.AlertDialog.Builder(host)
                    .setTitle("Код палитры").setView(field)
                    .setPositiveButton("Просмотр",null).setNegativeButton("Отмена",null).show();
            input.getButton(-1).setOnClickListener(button -> {
                int[] decoded = MoonCode.decode(field.getText().toString());
                if (decoded == null) {
                    field.setError("Нужен код MOON1 с шестью цветами");
                    return;
                }
                System.arraycopy(decoded,0,draft,0,draft.length);
                input.dismiss();
                render(changed);
            });
        });
        TextView apply = label(body,"Применить палитру",17,Color.BLACK);
        apply.setGravity(Gravity.CENTER);
        fill(apply,0xfff4f4f4);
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
        label(body,"Закрыть MoonStudio",15,0xffbabdc1).setOnClickListener(v -> dialog.dismiss());
    }
}
