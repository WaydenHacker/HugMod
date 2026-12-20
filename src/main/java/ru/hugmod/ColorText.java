package ru.hugmod;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Превращает строки с &-цветами (и &#RRGGBB) в Text. */
public final class ColorText {
    private ColorText() {}

    public static MutableText parse(String s) {
        MutableText out = Text.empty();
        StringBuilder buf = new StringBuilder();
        Style style = Style.EMPTY;

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                char n = s.charAt(i + 1);

                if (n == '#' && i + 8 <= s.length()) {
                    try {
                        int rgb = Integer.parseInt(s.substring(i + 2, i + 8), 16);
                        flush(out, buf, style);
                        style = Style.EMPTY.withColor(rgb);
                        i += 7;
                        continue;
                    } catch (NumberFormatException ignored) {
                        // не цвет - считаем обычным текстом
                    }
                }

                Formatting f = Formatting.byCode(Character.toLowerCase(n));
                if (f != null) {
                    flush(out, buf, style);
                    if (f == Formatting.RESET) {
                        style = Style.EMPTY;
                    } else if (f.isColor()) {
                        style = Style.EMPTY.withColor(f);
                    } else {
                        style = style.withFormatting(f);
                    }
                    i++;
                    continue;
                }
            }
            buf.append(c);
        }
        flush(out, buf, style);
        return out;
    }

    private static void flush(MutableText out, StringBuilder buf, Style style) {
        if (buf.length() == 0) return;
        out.append(Text.literal(buf.toString()).setStyle(style));
        buf.setLength(0);
    }
}
