package cat.narezany.margyt;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.text.InputFilter;
import android.widget.*;

final class MoonTabs {
    private static final String[] titles={MoonLang.ui("Главная"),MoonLang.ui("Друзья"),MoonLang.ui("Создать"),MoonLang.ui("Входящие"),MoonLang.ui("Профиль"),MoonLang.ui("Другая вкладка"),MoonLang.ui("Музыка")};
    private static final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private static final RectF bounds=new RectF();
    private static final String[] names=new String[titles.length];
    private static boolean loaded;
    private static String key(int k){return "moon.nav.label."+k;}
    static String title(int k,String fallback){
        if(!loaded&&Margy.context()!=null){
            SharedPreferences p=AccountAppearance.prefs(Margy.context());
            for(int i=0;i<names.length;i++)names[i]=p.getString(key(i),"");
            loaded=true;
        }
        return names[k]==null||names[k].isEmpty()?fallback:names[k];
    }
    static boolean custom(int k){return title(k,null)!=null||MoonIcons.get(MoonIcons.NAV+k)!=null;}
    static boolean draw(Canvas c,int k,float x,float y,float size,int ink){
        Bitmap b=MoonIcons.get(MoonIcons.NAV+k);
        if(b!=null){
            bounds.set(x,y,x+size,y+size);
            c.drawBitmap(b,null,bounds,brush);
            return true;
        }
        if(k!=2)return false;
        brush.setColor(ink);brush.setStrokeWidth(size*.11f);brush.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x+size*.12f,y+size/2,x+size*.88f,y+size/2,brush);
        c.drawLine(x+size/2,y+size*.12f,x+size/2,y+size*.88f,brush);
        brush.setColor(Color.WHITE);
        return true;
    }
    static void changed(){loaded=false;NavBar.reloadSettings();NavBar.setEnabled(true);}
    static void open(SettingsActivity a){
        String[] rows=titles.clone();
        for(int i=0;i<rows.length;i++){
            String label=title(i,null);
            if(label!=null)rows[i]+="  ·  "+label;
        }
        new AlertDialog.Builder(a).setTitle(MoonLang.ui("Нижняя панель")).setItems(rows,(d,i)->edit(a,i))
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    private static void edit(SettingsActivity a,int k){
        int id=MoonIcons.NAV+k;
        LinearLayout form=new LinearLayout(a);form.setOrientation(LinearLayout.VERTICAL);
        int u=Math.round(16*a.getResources().getDisplayMetrics().density);
        form.setPadding(u,u,u,0);
        ImageView image=new ImageView(a);
        image.setImageBitmap(MoonIcons.get(id));
        form.addView(image,-1,u*3);
        Button choose=new Button(a);choose.setText(MoonLang.ui("Выбрать иконку"));
        choose.setOnClickListener(v->MoonIcons.pick(a,id,()->image.setImageBitmap(MoonIcons.get(id))));
        form.addView(choose);
        EditText text=new EditText(a);text.setSingleLine();text.setHint(titles[k]);
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        text.setText(title(k,""));form.addView(text);
        new AlertDialog.Builder(a).setTitle(titles[k]).setView(form)
            .setPositiveButton(MoonLang.ui("Сохранить"),(d,w)->{
                AccountAppearance.prefs(a).edit().putString(key(k),text.getText().toString().trim()).apply();
                changed();open(a);
            }).setNeutralButton(MoonLang.ui("Сбросить"),(d,w)->{
                AccountAppearance.prefs(a).edit().remove(key(k)).apply();
                MoonIcons.clear(a,id);open(a);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
}
