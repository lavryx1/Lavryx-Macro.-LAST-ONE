package lavryx;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class RenameScreen extends Screen {
    private static final int W = 220, H = 100;
    private final LavryxMacro.Macro macro;
    private TextFieldWidget field;

    RenameScreen(LavryxMacro.Macro macro) {
        super(Text.literal("Rename Macro"));
        this.macro = macro;
    }

    @Override
    protected void init() {
        String typed = field == null ? macro.name : field.getText();
        field = new TextFieldWidget(textRenderer, width / 2 - 90, height / 2 - 14, 180, 20, Text.literal("Name"));
        field.setMaxLength(24);
        field.setText(typed);
        addDrawableChild(field);
        setInitialFocus(field);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int x = (width - W) / 2, y = (height - H) / 2;
        Ui.panel(ctx, textRenderer, x, y, W, H, "RENAME MACRO");
        Ui.button(ctx, textRenderer, mx, my, x + 20, y + 68, 85, "Save");
        Ui.button(ctx, textRenderer, mx, my, x + 115, y + 68, 85, "Cancel");
        super.render(ctx, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int x = (width - W) / 2, y = (height - H) / 2;
        if (Ui.over(click.x(), click.y(), x + 20, y + 68, 85)) {
            String name = field.getText().trim();
            if (!name.isEmpty()) {
                macro.name = name;
                LavryxMacro.save();
            }
            client.setScreen(new MacroListScreen());
            return true;
        }
        if (Ui.over(click.x(), click.y(), x + 115, y + 68, 85)) {
            client.setScreen(new MacroListScreen());
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
