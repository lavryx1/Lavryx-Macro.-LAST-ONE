package lavryx;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class LavryxMacro implements ClientModInitializer {
    static class Frame {
        String type;           // "tick", "click", "command", "chat", "close"
        String text;
        double x, y;           // mouse position relative to screen centre
        int button, mods, keys, slot;
        float yaw, pitch;
    }
    static class Macro {
        String name;
        List<Frame> frames = new ArrayList<>();
        int repeatSeconds = 300;
        transient boolean running;
        transient long lastStart, nextRun;
    }
    static class Data {
        List<Macro> macros = new ArrayList<>();
        int made;
        List<Frame> frames;    // only used to import a macro saved by the old version
        int repeatSeconds = 300;
    }

    static Data data = new Data();
    static boolean recording;
    private static Macro draft, current;
    private static int index, waited, lastKeys;
    private static long tick;
    private static boolean hadScreen;

    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lavryx-macro.json");

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.lavryx.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G,
            KeyBinding.Category.create(Identifier.of("lavryx", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tick++;
            while (menu.wasPressed()) {
                finishRecording();
                client.setScreen(new MacroScreen());
            }
            if (client.player == null) return;
            if (recording) record(client);
            else play(client);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
            ScreenMouseEvents.beforeMouseClick(screen).register((s, click) -> {
                if (!recording || ignored(s)) return;
                Frame f = frame("click");
                f.x = click.x() - s.width / 2.0;
                f.y = click.y() - s.height / 2.0;
                f.button = click.buttonInfo().button();
                f.mods = click.buttonInfo().modifiers();
                draft.frames.add(f);
            }));

        ClientSendMessageEvents.COMMAND.register(c -> message("command", c));
        ClientSendMessageEvents.CHAT.register(c -> message("chat", c));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            finishRecording();
            stopAll();
        });
    }

    private static void load() {
        try {
            if (Files.exists(FILE)) data = GSON.fromJson(Files.readString(FILE), Data.class);
            if (data.frames != null && !data.frames.isEmpty()) {
                Macro m = new Macro();
                m.name = "Macro " + (++data.made);
                m.frames = data.frames;
                m.repeatSeconds = data.repeatSeconds;
                data.macros.add(m);
                data.frames = null;
                save();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(data));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void start(Macro m) {
        if (m.running) return;
        MinecraftClient.getInstance().options.pauseOnLostFocus = false;
        m.running = true;
        m.nextRun = tick;
    }

    static void stop(Macro m) {
        m.running = false;
        if (current == m) {
            current = null;
            release(MinecraftClient.getInstance());
        }
    }

    static void stopAll() {
        for (Macro m : data.macros) stop(m);
    }

    static void delete(Macro m) {
        stop(m);
        data.macros.remove(m);
        save();
    }

    static void changeTime(Macro m, int seconds) {
        m.repeatSeconds = Math.max(0, m.repeatSeconds + seconds);
        if (m.running && current != m) m.nextRun = m.lastStart == 0 ? tick : m.lastStart + m.repeatSeconds * 20L;
        save();
    }

    static void startRecording() {
        if (current != null) {
            release(MinecraftClient.getInstance());
            index = 0;
            current = null;
        }
        draft = new Macro();
        hadScreen = false;
        recording = true;
    }

    private static void finishRecording() {
        if (!recording) return;
        recording = false;
        if (draft.frames.isEmpty()) return;
        draft.name = "Macro " + (++data.made);
        data.macros.add(draft);
        save();
    }

    private static boolean ignored(Screen s) {
        return s instanceof MacroScreen || s instanceof MacroListScreen || s instanceof RenameScreen || s instanceof ChatScreen;
    }

    private static Frame frame(String type) {
        Frame f = new Frame();
        f.type = type;
        return f;
    }

    private static void message(String type, String text) {
        if (!recording) return;
        Frame f = frame(type);
        f.text = text;
        draft.frames.add(f);
    }

    private static KeyBinding[] keys(MinecraftClient c) {
        var o = c.options;
        return new KeyBinding[] { o.forwardKey, o.backKey, o.leftKey, o.rightKey, o.jumpKey, o.sneakKey,
            o.sprintKey, o.attackKey, o.useKey, o.inventoryKey, o.dropKey, o.swapHandsKey };
    }

    private static void release(MinecraftClient c) {
        for (KeyBinding k : keys(c)) k.setPressed(false);
        lastKeys = 0;
    }

    private static void record(MinecraftClient client) {
        Screen s = client.currentScreen;
        if (s != null && ignored(s)) return;
        if (s == null && hadScreen) draft.frames.add(frame("close"));
        hadScreen = s != null;

        Frame f = frame("tick");
        if (s == null) {
            KeyBinding[] k = keys(client);
            for (int i = 0; i < k.length; i++) if (k[i].isPressed()) f.keys |= 1 << i;
        }
        f.yaw = client.player.getYaw();
        f.pitch = client.player.getPitch();
        f.slot = client.player.getInventory().getSelectedSlot();
        draft.frames.add(f);
    }

    // all macros share one player, so only one plays at a time and the rest wait their turn
    private static void play(MinecraftClient client) {
        Screen open = client.currentScreen;
        if (open != null && ignored(open)) return;   // paused while our menus or chat are open

        if (current == null) {
            for (Macro m : data.macros) {
                if (m.running && m.nextRun <= tick && (current == null || m.nextRun < current.nextRun)) current = m;
            }
            if (current == null) return;
            current.lastStart = tick;
            index = 0;
            waited = 0;
            if (open instanceof HandledScreen) client.player.closeHandledScreen();
        }

        while (index < current.frames.size()) {
            Frame f = current.frames.get(index);
            Screen s = client.currentScreen;
            switch (f.type) {
                case "click" -> {
                    if (s == null) {
                        if (++waited < 100) return;   // give a slow server 5s to open the menu
                    } else {
                        Click click = new Click(f.x + s.width / 2.0, f.y + s.height / 2.0,
                            new MouseInput(f.button, f.mods));
                        s.mouseClicked(click, false);
                        s.mouseReleased(click);
                    }
                    waited = 0;
                }
                case "command" -> client.player.networkHandler.sendChatCommand(f.text);
                case "chat" -> client.player.networkHandler.sendChatMessage(f.text);
                case "close" -> {
                    if (s instanceof HandledScreen) client.player.closeHandledScreen();
                }
                default -> {
                    if (s == null) apply(client, f);
                    index++;
                    return;
                }
            }
            index++;
        }

        release(client);
        if (current.repeatSeconds <= 0) current.running = false;
        else current.nextRun = current.lastStart + current.repeatSeconds * 20L;
        current = null;
    }

    private static void apply(MinecraftClient client, Frame f) {
        client.player.setYaw(f.yaw);
        client.player.setPitch(f.pitch);
        client.player.getInventory().setSelectedSlot(f.slot);
        KeyBinding[] k = keys(client);
        for (int i = 0; i < k.length; i++) {
            boolean down = (f.keys & 1 << i) != 0;
            if (down && (lastKeys & 1 << i) == 0) {
                KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(k[i].getBoundKeyTranslationKey()));
            }
            k[i].setPressed(down);
        }
        lastKeys = f.keys;
    }
}
