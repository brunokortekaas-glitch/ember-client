package ember;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

public class Ember implements ClientModInitializer {
    public enum Mod {
        FPS("FPS", "HUD", 6, 6), COORDS("Coordinates", "HUD", 6, 22), DIRECTION("Direction", "HUD", 6, 38),
        PING("Ping", "HUD", 6, 54), KEYS("Keystrokes", "HUD", 6, 72),
        HEALTH("Target health", "PvP", 220, 140), NO_HURTCAM("No hurtcam", "PvP", -1, -1),
        ZOOM("Scroll zoom", "Visual", -1, -1);
        final String label, section;
        final int defX, defY;
        public boolean on = true;
        boolean bg = true;
        int x, y, color = 0, key = -1, w = 40, h = 12;
        float scale = 1;
        boolean held;
        Mod(String label, String section, int x, int y) {
            this.label = label; this.section = section; defX = x; defY = y; this.x = x; this.y = y;
            if (name().equals("ZOOM")) key = 67; // C
        }
        boolean hud() { return defX >= 0; }
    }

    static final int RED = 0xFFFF3040;
    static final int[] COLORS = {RED, 0xFFFFFFFF, 0xFFFF8A20, 0xFFB050FF, 0xFF40D0FF, 0xFF50E070};
    static int menuKey = 75; // K
    public static float zoom = 4;
    private static boolean menuHeld;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ember.properties");

    static boolean down(int key) {
        return key > 0 && InputUtil.isKeyPressed(MinecraftClient.getInstance().getWindow(), key);
    }

    public static boolean zooming() {
        return Mod.ZOOM.on && MinecraftClient.getInstance().currentScreen == null && down(Mod.ZOOM.key);
    }

    @Override
    public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean free = mc.currentScreen == null;
            boolean m = down(menuKey);
            if (m && !menuHeld && free) mc.setScreen(new MenuScreen());
            menuHeld = m;
            for (Mod mod : Mod.values()) {
                if (mod == Mod.ZOOM) continue;
                boolean d = down(mod.key);
                if (d && !mod.held && free) { mod.on = !mod.on; save(); }
                mod.held = d;
            }
        });
        HudElementRegistry.addLast(Identifier.of("ember", "hud"), (ctx, tick) -> {
            var mc = MinecraftClient.getInstance();
            if (mc.currentScreen instanceof EditScreen || mc.getDebugHud().shouldShowDebugHud()) return;
            for (Mod mod : Mod.values()) if (mod.on && mod.hud()) draw(ctx, mod, false);
        });
    }

    private static LivingEntity target(MinecraftClient mc) {
        var from = mc.player.getCameraPosVec(1f);
        var to = from.add(mc.player.getRotationVec(1f).multiply(20));
        LivingEntity best = null;
        double dist = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity l) || l.isInvisible() || !mc.player.canSee(l)) continue;
            var hit = l.getBoundingBox().raycast(from, to);
            if (hit.isPresent() && from.squaredDistanceTo(hit.get()) < dist) {
                best = l;
                dist = from.squaredDistanceTo(hit.get());
            }
        }
        return best;
    }

    static void draw(DrawContext c, Mod m, boolean preview) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        String s = switch (m) {
            case FPS -> "FPS " + mc.getCurrentFps();
            case COORDS -> String.format("XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            case DIRECTION -> "Facing " + mc.player.getHorizontalFacing().asString();
            case PING -> {
                var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                yield "Ping " + (e == null ? 0 : e.getLatency()) + " ms";
            }
            case HEALTH -> {
                var t = target(mc);
                if (t != null) yield String.format("%s  %.1f HP", t.getName().getString(), t.getHealth() + t.getAbsorptionAmount());
                yield preview ? "Target  20.0 HP" : null;
            }
            default -> null;
        };
        if (s == null && m != Mod.KEYS) return;
        var mat = c.getMatrices();
        mat.pushMatrix();
        mat.translate((float) m.x, (float) m.y);
        mat.scale(m.scale, m.scale);
        if (m == Mod.KEYS) {
            var o = mc.options;
            key(c, m, "W", o.forwardKey.isPressed(), 20, 0, 18);
            key(c, m, "A", o.leftKey.isPressed(), 0, 20, 18);
            key(c, m, "S", o.backKey.isPressed(), 20, 20, 18);
            key(c, m, "D", o.rightKey.isPressed(), 40, 20, 18);
            key(c, m, "LMB", o.attackKey.isPressed(), 0, 40, 28);
            key(c, m, "RMB", o.useKey.isPressed(), 30, 40, 28);
            key(c, m, "SPACE", o.jumpKey.isPressed(), 0, 60, 58);
            m.w = 58; m.h = 78;
        } else {
            m.w = mc.textRenderer.getWidth(s) + 6;
            m.h = 13;
            if (m.bg) c.fill(0, 0, m.w, m.h, 0xB0101014);
            c.drawTextWithShadow(mc.textRenderer, s, 3, 3, COLORS[m.color]);
        }
        mat.popMatrix();
    }

    private static void key(DrawContext c, Mod m, String s, boolean pressed, int x, int y, int w) {
        var font = MinecraftClient.getInstance().textRenderer;
        if (pressed || m.bg) c.fill(x, y, x + w, y + 18, pressed ? COLORS[m.color] : 0xB0101014);
        c.drawCenteredTextWithShadow(font, s, x + w / 2, y + 5, pressed ? 0xFF000000 : COLORS[m.color]);
    }

    static void load() {
        var p = new Properties();
        try (var in = Files.newInputStream(FILE)) { p.load(in); } catch (IOException ignored) {}
        menuKey = Integer.parseInt(p.getProperty("menuKey", "75"));
        for (Mod m : Mod.values()) {
            String[] v = p.getProperty("v3." + m.name(), "").split(",");
            if (v.length != 7) continue;
            m.on = v[0].equals("true"); m.bg = v[1].equals("true");
            m.x = Integer.parseInt(v[2]); m.y = Integer.parseInt(v[3]);
            m.color = Integer.parseInt(v[4]); m.key = Integer.parseInt(v[5]); m.scale = Float.parseFloat(v[6]);
        }
    }

    static void save() {
        var p = new Properties();
        p.setProperty("menuKey", "" + menuKey);
        for (Mod m : Mod.values())
            p.setProperty("v3." + m.name(), m.on + "," + m.bg + "," + m.x + "," + m.y + "," + m.color + "," + m.key + "," + m.scale);
        try (var out = Files.newOutputStream(FILE)) { p.store(out, "Ember"); } catch (IOException ignored) {}
    }
}
