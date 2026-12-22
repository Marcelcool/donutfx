package dev.donutfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small pixel art for each theme. */
final class Art {
    private static final String[][] ART = {
        {},
        {".....y.....", "....yyy....", ".....g.....", "....ggg....", "...gggrg...", "....ggg....", "...gbggg...",
         "..ggggggg..", "...ggrgg...", "..gggggbg..", ".grggggggg.", ".....n.....", "....nnn...."},
        {".....g.....", "....gg.....", "..ooooooo..", ".ooooooooo.", "oookoookooo", "ookkkokkkoo", "ooooooooooo",
         "okoooooooko", "ookkkkkkkoo", ".ookokokoo.", "..ooooooo.."},
        {"....ppp....", "...ppppp...", "..ppppppp..", "..yyyyyyy..", ".ppppppppp.", ".bbbbbbbbb.", "ppppppppppp",
         "pyppypppypp", "ppppppppppp", ".bbbbbbbbb.", "..ppppppp..", "...ppppp..."},
        {"...fffff...", ".ffbffyfff.", ".fffffffbf.", "ffyff.fffff", "fff...ffyff", "fbf...fffff", "tffff.ffbft",
         "ttffffffftt", ".ttttttttt.", "..ttttttt.."}
    };

    static void draw(GuiGraphicsExtractor g, int theme, int cx, int cy, int size) {
        String[] rows = ART[theme];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < 11; x++) {
                int color = switch (rows[y].charAt(x)) {
                    case 'g' -> 0xFF2E9E4F; case 'y' -> 0xFFFFD84A; case 'r' -> 0xFFE5393F; case 'b' -> 0xFF4FB8FF;
                    case 'n' -> 0xFF8A5A30; case 'o' -> 0xFFF5821F; case 'k' -> 0xFF2A1400; case 'p' -> 0xFFF7A8D0;
                    case 'f' -> 0xFFFF6FAE; case 't' -> 0xFFD99A55; default -> 0;
                };
                if (color == 0) continue;
                int px = cx - size * 11 / 2 + x * size, py = cy - size * rows.length / 2 + y * size;
                g.fill(px, py, px + size, py + size, color);
            }
        }
    }
}
