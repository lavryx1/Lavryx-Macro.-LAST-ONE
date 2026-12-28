package lavryx;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MacroListScreen extends Screen {
    private static final int W = 320, H = 204, ROWS = 5;
    private int page;
    private LavryxMacro.Macro confirmDelete;

    public MacroListScreen() {
        super(Text.literal("My Macros"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int pages() { return Math.max(1, (LavryxMacro.data.macros.size() + ROWS - 1) / ROWS); }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int x = left(), y = top();
        var list = LavryxMacro.data.macros;
        page = Math.min(page, pages() - 1);
        Ui.panel(ctx, textRenderer, x, y, W, H, "MY MACROS");
        if (list.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "No macros yet", width / 2, y + 80, 0xFFFF9999);
        }
        for (int row = 0; row < ROWS && page * ROWS + row < list.size(); row++) {
            var m = list.get(page * ROWS + row);
            int ry = y + 34 + row * 27;
            ctx.fill(x + 6, ry - 3, x + W - 6, ry + 23, 0x30FF4450);
            ctx.fill(x + 6, ry - 3, x + 9, ry + 23, m.running ? 0xFF4CFF6A : 0xFF6B5558);
            boolean hover = Ui.over(mx, my, x + 12, ry, 86);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, 84), x + 14, ry + 6,
                hover ? 0xFFFF8A92 : Ui.WHITE);
            button(ctx, mx, my, x + 102, ry, 18, "-");
            int s = m.repeatSeconds;
            ctx.drawCenteredTextWithShadow(textRenderer, s <= 0 ? "Once" : s / 60 + "m " + s % 60 + "s",
                x + 148, ry + 6, Ui.WHITE);
            button(ctx, mx, my, x + 176, ry, 18, "+");
            button(ctx, mx, my, x + 204, ry, 50, m.running ? "Stop" : "Start");
            button(ctx, mx, my, x + 260, ry, 50, confirmDelete == m ? "Sure?" : "\uD83D\uDDD1");
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Click a name to rename it", x + 130, y + 180, Ui.GREY);
        button(ctx, mx, my, x + 8, y + 176, 46, "Back");
        button(ctx, mx, my, x + 228, y + 176, 20, "<");
        ctx.drawCenteredTextWithShadow(textRenderer, (page + 1) + "/" + pages(), x + 270, y + 182, Ui.WHITE);
        button(ctx, mx, my, x + 292, y + 176, 20, ">");
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, String label) {
        Ui.button(ctx, textRenderer, mx, my, x, y, w, label);
    }

    private static boolean over(double mx, double my, int x, int y, int w) {
        return Ui.over(mx, my, x, y, w);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        var list = LavryxMacro.data.macros;
        if (over(mx, my, x + 8, y + 176, 46)) client.setScreen(new MacroScreen());
        if (over(mx, my, x + 228, y + 176, 20)) page = Math.max(0, page - 1);
        if (over(mx, my, x + 292, y + 176, 20)) page = Math.min(pages() - 1, page + 1);
        for (int row = 0; row < ROWS && page * ROWS + row < list.size(); row++) {
            var m = list.get(page * ROWS + row);
            int ry = y + 34 + row * 27;
            if (over(mx, my, x + 12, ry, 86)) client.setScreen(new RenameScreen(m));
            else if (over(mx, my, x + 102, ry, 18)) LavryxMacro.changeTime(m, -30);
            else if (over(mx, my, x + 176, ry, 18)) LavryxMacro.changeTime(m, 30);
            else if (over(mx, my, x + 204, ry, 50)) {
                if (m.running) LavryxMacro.stop(m);
                else LavryxMacro.start(m);
            } else if (over(mx, my, x + 260, ry, 50)) {
                if (confirmDelete == m) LavryxMacro.delete(m);
                else confirmDelete = m;
                return true;
            } else continue;
            break;
        }
        confirmDelete = null;
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
