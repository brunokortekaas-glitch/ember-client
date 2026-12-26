package ember;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Ember implements ClientModInitializer {
    public enum Mod {
        ARMOR("Armor HUD"), FPS("FPS"), COORDS("Coordinates"), KEYS("Keystrokes"),
        HEALTH("Target health"), NO_HURTCAM("No hurtcam"), ZOOM("Zoom (hold key)");
        public final String label;
        public boolean on = true;
        KeyBinding key;
        Mod(String label) { this.label = label; }
    }

    static final int RED = 0xFFFF3040, BG = 0xB0101014;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ember.properties");
    private static KeyBinding zoomKey;

    public static boolean zooming() { return Mod.ZOOM.on && zoomKey != null && zoomKey.isPressed(); }

    static KeyBinding bind(String id, int code, KeyBinding.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ember." + id, code, cat));
    }

    @Override
    public void onInitializeClient() {
        load();
        var cat = KeyBinding.Category.create(Identifier.of("ember", "main"));
        var menu = bind("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        zoomKey = bind("zoom_hold", GLFW.GLFW_KEY_C, cat);
        for (Mod m : Mod.values()) m.key = bind(m.name().toLowerCase(), GLFW.GLFW_KEY_UNKNOWN, cat);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
            for (Mod m : Mod.values()) while (m.key.wasPressed()) { m.on = !m.on; save(); }
        });
        HudElementRegistry.addLast(Identifier.of("ember", "hud"), (ctx, tick) -> hud(ctx));
    }

    private static void text(DrawContext c, String s, int x, int y) {
        var font = MinecraftClient.getInstance().textRenderer;
        c.fill(x - 2, y - 2, x + font.getWidth(s) + 2, y + 10, BG);
        c.drawTextWithShadow(font, s, x, y, RED);
    }

    private static void hud(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getDebugHud().shouldShowDebugHud()) return;
        int y = 6;
        if (Mod.FPS.on) { text(c, "FPS " + mc.getCurrentFps(), 6, y); y += 14; }
        if (Mod.COORDS.on) {
            text(c, String.format("XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), 6, y);
            y += 14;
        }
        if (Mod.KEYS.on) {
            var o = mc.options;
            KeyBinding[] keys = {o.forwardKey, o.leftKey, o.backKey, o.rightKey, o.jumpKey, o.attackKey, o.useKey};
            String[] names = {"W", "A", "S", "D", "SPACE", "LMB", "RMB"};
            int x = 6;
            for (int i = 0; i < keys.length; i++) {
                text(c, keys[i].isPressed() ? "[" + names[i] + "]" : " " + names[i] + " ", x, y);
                x += mc.textRenderer.getWidth("[" + names[i] + "]") + 6;
            }
        }
        if (Mod.ARMOR.on) {
            int ay = c.getScaledWindowHeight() - 90;
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                ItemStack s = mc.player.getEquippedStack(slot);
                if (s.isEmpty()) continue;
                c.drawItem(s, 6, ay);
                c.drawStackOverlay(mc.textRenderer, s, 6, ay);
                if (s.isDamageable()) text(c, "" + (s.getMaxDamage() - s.getDamage()), 26, ay + 4);
                ay += 17;
            }
        }
        // Visible players only: nothing is shown for invisible targets.
        if (Mod.HEALTH.on && mc.targetedEntity instanceof PlayerEntity p && !p.isInvisible()) {
            text(c, String.format("%.1f HP", p.getHealth() + p.getAbsorptionAmount()),
                c.getScaledWindowWidth() / 2 + 10, c.getScaledWindowHeight() / 2 + 6);
        }
    }

    static void load() {
        var p = new Properties();
        try (var in = Files.newInputStream(FILE)) { p.load(in); } catch (IOException ignored) {}
        for (Mod m : Mod.values()) m.on = Boolean.parseBoolean(p.getProperty(m.name(), "true"));
    }

    static void save() {
        var p = new Properties();
        for (Mod m : Mod.values()) p.setProperty(m.name(), "" + m.on);
        try (var out = Files.newOutputStream(FILE)) { p.store(out, "Ember"); } catch (IOException ignored) {}
    }
}
