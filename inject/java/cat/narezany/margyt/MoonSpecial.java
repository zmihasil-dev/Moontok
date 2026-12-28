package cat.narezany.margyt;

import android.graphics.*;

final class MoonSpecial {
    static final int FIRST=42;
    static final String[][] DATA={
  {
    "Лунный баг-хантер",
    "Нашёл и помог воспроизвести ошибку в Moontok.",
    "a6db62",
    "8 3 10 5 14 5 16 3 18 5 16 8 17 10 21 8 22 11 18 12 18 14 22 15 21 18 17 16 15 20 12 22 9 20 7 16 3 18 2 15 6 14 6 12 2 11 3 8 7 10 8 8 6 5",
    "11 10 13 10 13 18 11 18"
  },
  {
    "Друг создателя",
    "Личный знак дружбы от Mihasil.",
    "ff7894",
    "12 22 2 12 1 7 4 3 9 3 12 6 15 3 20 3 23 7 22 12",
    "12 7 13 11 17 12 13 13 12 17 11 13 7 12 11 11"
  },
  {
    "Мун Ток",
    "Фирменный значок сообщества Moontok.",
    "65b7ff",
    "2 21 2 3 6 3 12 11 18 3 22 3 22 21 17 21 17 12 12 18 7 12 7 21",
    ""
  },
  {
    "Первый экипаж",
    "Был с проектом в первых версиях.",
    "ffbf58",
    "2 20 5 13 4 9 9 8 16 2 22 2 22 8 16 15 15 20 11 19 4 22 8 16",
    "15 6 18 7 18 10 15 11 13 9"
  },
  {
    "Хранитель Луны",
    "Помогает поддерживать порядок в сообществе.",
    "90dcff",
    "12 1 22 5 21 14 18 19 12 23 6 19 3 14 2 5",
    "14 5 11 9 11 13 14 16 18 15 15 18 10 18 6 14 6 10 9 6"
  },
  {
    "Дизайнер",
    "Создаёт оформление для Moontok.",
    "ef8acf",
    "3 21 6 8 21 2 16 16",
    "9 10 13 10 14 13 12 15 9 14"
  },
  {
    "Разработчик",
    "За вклад в код и инструменты проекта.",
    "61dec8",
    "8 4 11 7 6 12 11 17 8 20 1 12;16 4 23 12 16 20 13 17 18 12 13 7",
    ""
  },
  {
    "Переводчик",
    "Помогает Moontok заговорить на других языках.",
    "ff9e58",
    "2 3 22 3 22 17 14 17 7 22 7 17 2 17",
    "6 14 10 6 14 6 18 14 15 14 14 12 10 12 9 14"
  },
  {
    "Лунный автор",
    "Делится роликами и обзорами Moontok.",
    "ff7072",
    "1 6 4 3 20 3 23 6 23 18 20 21 4 21 1 18",
    "9 7 17 12 9 17"
  },
  {
    "Душа сообщества",
    "Объединяет людей и помогает новичкам.",
    "ffd562",
    "12 1 15 8 23 9 17 14 19 22 12 18 5 22 7 14 1 9 9 8",
    "8 11 12 14 16 11 15 15 12 16 9 15"
  },
  {
    "Снежный барс",
    "Особая награда маскота Moontok.",
    "c9d6e5",
    "2 2 9 6 15 6 22 2 21 15 17 20 12 23 7 20 3 15",
    "5 9 10 11 9 14 6 13;19 9 14 11 15 14 18 13;9 16 15 16 12 19"
  },
  {
    "Легенда Moontok",
    "За исключительный вклад в жизнь проекта.",
    "f4b550",
    "1 8 6 2 18 2 23 8 12 23",
    "5 8 10 8 12 4 14 8 19 8 14 11 12 17 10 11"
  }
};
    static final int END=FIRST+DATA.length;
    static void register(Badges.Badge[] all){
        for(int i=FIRST;i<END;i++){
            String[] d=DATA[i-FIRST];
            all[i]=new Badges.Badge("moon_custom"+i,"moon:x"+i,(0xff000000|Integer.parseInt(d[2],16)),d[0],d[1],"");
        }
    }
    static Bitmap icon(int slot){
        String[] d=DATA[slot-FIRST];
        Bitmap result=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(result);c.scale(8,8);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.FILL_AND_STROKE);
        for(int layer=3;layer<=4;layer++){
            if(d[layer].isEmpty())continue;
            p.setStrokeWidth(layer==3?.6f:.2f);
            p.setColor(layer==3?(0xff000000|Integer.parseInt(d[2],16)):0xff14171a);
            for(String part:d[layer].split(";")){
                String[] xy=part.split(" ");
                Path path=new Path();
                path.moveTo(Float.parseFloat(xy[0]),Float.parseFloat(xy[1]));
                for(int i=2;i<xy.length;i+=2)path.lineTo(Float.parseFloat(xy[i]),Float.parseFloat(xy[i+1]));
                path.close();c.drawPath(path,p);
            }
        }
        return result;
    }
}
