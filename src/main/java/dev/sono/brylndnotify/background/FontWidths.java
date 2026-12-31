package dev.sono.brylndnotify.background;

public final class FontWidths {

    private static final int[] ASCII = new int[128];

    static {
        java.util.Arrays.fill(ASCII, 4);
        for (char c = 'A'; c <= 'Z'; c++) ASCII[c] = 5;
        for (char c = 'a'; c <= 'z'; c++) ASCII[c] = 5;
        for (char c = '0'; c <= '9'; c++) ASCII[c] = 5;
        ASCII[' '] = 3;
        ASCII['I'] = 3; ASCII['f'] = 4; ASCII['i'] = 1; ASCII['k'] = 4; ASCII['l'] = 1; ASCII['t'] = 4;
        ASCII['!'] = 1; ASCII['@'] = 6; ASCII['#'] = 5; ASCII['$'] = 5; ASCII['%'] = 5; ASCII['^'] = 5;
        ASCII['&'] = 5; ASCII['*'] = 5; ASCII['('] = 4; ASCII[')'] = 4; ASCII['-'] = 5; ASCII['_'] = 5;
        ASCII['+'] = 5; ASCII['='] = 5; ASCII['{'] = 4; ASCII['}'] = 4; ASCII['['] = 3; ASCII[']'] = 3;
        ASCII[':'] = 1; ASCII[';'] = 1; ASCII['"'] = 3; ASCII['\\'] = 1; ASCII['<'] = 4; ASCII['>'] = 4;
        ASCII['?'] = 5; ASCII['/'] = 5; ASCII['|'] = 1; ASCII['~'] = 5; ASCII['`'] = 2; ASCII['.'] = 1;
        ASCII[','] = 1; ASCII['\''] = 3;
    }

    private FontWidths() {}

    public static int widthOf(String text) {
        if (text == null || text.isEmpty()) return 0;
        int total = 0;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (cp < 128) {
                total += ASCII[cp];
            } else if (isWide(cp)) {
                total += 9;
            } else {
                total += 6;
            }
        }
        return total;
    }

    private static boolean isWide(int cp) {
        return (cp >= 0x4E00 && cp <= 0x9FFF)
                || (cp >= 0x3000 && cp <= 0x303F)
                || (cp >= 0x3040 && cp <= 0x30FF)
                || (cp >= 0xAC00 && cp <= 0xD7AF)
                || (cp >= 0xFF00 && cp <= 0xFFEF);
    }
}