package lavryx;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

final class Ui {
    static final int RED = 0xFFE0252F, DARK = 0xFF7A1018, WHITE = 0xFFFFFFFF, GREY = 0xFFB9A0A3;

    static void panel(DrawContext ctx, TextRenderer font, int x, int y, int w, int h, String title) {
        ctx.fill(x + 4, y + 4, x + w + 4, y + h + 4, 0x80000000);       // shadow
        ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, RED);              // border
        ctx.fillGradient(x, y, x + w, y + h, 0xFA24090C, 0xFA0E0405);
        ctx.fillGradient(x, y, x + w, y + 26, 0xFFD11F29, 0xFF6E0B12);
        ctx.fill(x, y + 26, x + w, y + 27, 0xFFFF6B73);
        ctx.drawCenteredTextWithShadow(font, title, x + w / 2, y + 9, WHITE);
    }

    static void button(DrawContext ctx, TextRenderer font, int mx, int my, int x, int y, int w, String label) {
        boolean hover = over(mx, my, x, y, w);
        ctx.fill(x, y, x + w, y + 20, hover ? 0xFFFF7A82 : 0xFFA3202A);
        ctx.fillGradient(x + 1, y + 1, x + w - 1, y + 19, hover ? RED : 0xFF8E141D, hover ? 0xFFA3121B : 0xFF4F090F);
        ctx.drawCenteredTextWithShadow(font, label, x + w / 2, y + 6, WHITE);
    }

    static boolean over(double mx, double my, int x, int y, int w) {
        return mx >= x && mx < x + w && my >= y && my < y + 20;
    }
}
