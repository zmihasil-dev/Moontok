package cat.narezany.margyt;

import java.util.Locale;

final class MoonCode {
    static String encode(int[] colours) {
        StringBuilder text = new StringBuilder("MOON1");
        for (int c : colours) text.append(String.format(Locale.ROOT, "-%06X", c & 0xffffff));
        return text.toString();
    }

    static int[] decode(String text) {
        String code = text.trim();
        if (!code.matches("(?i)MOON1(-[0-9A-F]{6}){6}")) return null;
        String[] parts = code.split("-");
        int[] values = new int[6];
        for (int i=0;i<6;i++) values[i] = 0xff000000 | Integer.parseInt(parts[i+1],16);
        return values;
    }

    private static double channel(int value) {
        double n = (value & 255) / 255.0;
        return n <= 0.04045 ? n / 12.92 : Math.pow((n+0.055)/1.055,2.4);
    }

    private static double brightness(int c) {
        return .2126*channel(c>>16)+.7152*channel(c>>8)+.0722*channel(c);
    }

    static double contrast(int a, int b) {
        double x = brightness(a), y = brightness(b);
        return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }
}
