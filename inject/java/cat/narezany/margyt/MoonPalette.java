package cat.narezany.margyt;

/** Preset IDs 0..2 are reserved for the original themes. */
final class MoonPalette {
    private static final int[][] COLORS = {
        // Accent, dark and light backgrounds, dark and light mode text
        {0xFF5395BA, 0xFF131517, 0xFFF7F8F9, 0xFFF3F4F5, 0xFF17191B},
        {0xFFACB5CC, 0xFF000000, 0xFFF6F7FA, 0xFFFFFFFF, 0xFF111219},
        {0xFFFF80B6, 0xFF210E19, 0xFFFFF1F6, 0xFFFFE9F3, 0xFF48152C},
        {0xFF47BDFC, 0xFF051824, 0xFFEAF8FF, 0xFFE2F7FF, 0xFF072639},
        {0xFFFF405F, 0xFF190509, 0xFFFFEFEF, 0xFFFFEEEE, 0xFF38040D},
        {0xFF7EC79D, 0xFF091A12, 0xFFEFF9E9, 0xFFE8FFED, 0xFF12321F},
        {0xFF498BCE, 0xFF0B1119, 0xFFEFF5FA, 0xFFECF4FF, 0xFF152537}
    };

    static boolean has(int id) { return id >= 3 && id - 3 < COLORS.length; }
    static int color(int id, int column) { return COLORS[id - 3][column]; }
}
