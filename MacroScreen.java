package lavryx;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MacroScreen extends Screen {
    private static final int W = 200, H = 130;

    public MacroScreen() {
        super(Text.literal("Lavryx Macro"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int x = left(), y = top();
        Ui.panel(ctx, textRenderer, x, y, W, H, "LAVRYX MACRO");
        Ui.button(ctx, textRenderer, mx, my, x + 20, y + 38, 160, "\u25CF Record New Macro");
        Ui.button(ctx, textRenderer, mx, my, x + 20, y + 64, 160, "My Macros (" + LavryxMacro.data.macros.size() + ")");
        Ui.button(ctx, textRenderer, mx, my, x + 20, y + 90, 160, "\u25A0 Stop All");
        long on = LavryxMacro.data.macros.stream().filter(m -> m.running).count();
        ctx.drawCenteredTextWithShadow(textRenderer, on + " running", width / 2, y + 116, Ui.GREY);
    }

    private static boolean over(double mx, double my, int x, int y) {
        return Ui.over(mx, my, x, y, 160);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int x = left() + 20, y = top();
        if (over(click.x(), click.y(), x, y + 38)) {
            close();
            LavryxMacro.startRecording();
        } else if (over(click.x(), click.y(), x, y + 64)) {
            client.setScreen(new MacroListScreen());
        } else if (over(click.x(), click.y(), x, y + 90)) {
            LavryxMacro.stopAll();
        }
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
