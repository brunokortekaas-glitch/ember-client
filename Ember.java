package ember;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

public class Ember implements ClientModInitializer {
    public enum Mod {
        FPS("FPS", "HUD", 6, 6), COORDS("Coordinates", "HUD", 6, 24), DIRECTION("Direction", "HUD", 6, 42),
        PING("Ping", "HUD", 6, 60), KEYS("Keystrokes", "HUD", 6, 80), CLOCK("Clock", "HUD", 6, 164),
        SESSION("Session time", "HUD", 6, 182), BIOME("Biome", "HUD", 6, 200), DAY("Day counter", "HUD", 6, 218),
        MEMORY("Memory use", "HUD", 100, 6), SPEED("Speed", "HUD", 100, 24),
        HEALTH("Health tags", "PvP", -1, -1), CPS("CPS", "PvP", 100, 42), TOTEMS("Totem count", "PvP", 100, 60),
        GAPPLES("Golden apples", "PvP", 100, 78), PEARLS("Ender pearls", "PvP", 100, 96), ARROWS("Arrow count", "PvP", 100, 114),
        DURABILITY("Held durability", "PvP", 100, 132), EFFECTS("Potion timers", "PvP", 100, 150),
        SPRINT("Toggle sprint", "PvP", -1, -1), NO_HURTCAM("No hurtcam", "PvP", -1, -1),
        ZOOM("Scroll zoom", "Visual", -1, -1), CROSSHAIR("Crosshair dot", "Visual", -1, -1);
        final String label, section;
        final int defX, defY;
        public boolean on = true;
        boolean bg = true, shadow = true, border, title = true;
        int alpha = 1;
        int x, y, color = 0, key = -1, w = 40, h = 12;
        float scale = 1;
        boolean held;
        Mod(String label, String section, int x, int y) {
            this.label = label; this.section = section; defX = x; defY = y; this.x = x; this.y = y;
            if (name().equals("ZOOM")) key = 67; // C
            on = java.util.List.of("FPS", "COORDS", "PING", "KEYS", "HEALTH", "ZOOM").contains(name());
        }
        boolean hud() { return defX >= 0; }
    }

    static final int RED = 0xFF9D4EDD;
    static final int[] COLORS = {RED, 0xFFFFFFFF, 0xFFFF5566, 0xFFFFA040, 0xFFFFE066, 0xFF66E090, 0xFF55D5FF, 0xFFFF80D0};
    static int menuKey = 75; // K
    public static float zoom = 4;
    private static boolean menuHeld;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cosmic.properties");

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
            if (mc.player == null) return;
            speed = Math.hypot(mc.player.getX() - lastX, mc.player.getZ() - lastZ) * 20;
            lastX = mc.player.getX(); lastZ = mc.player.getZ();
            if (Mod.SPRINT.on && free && mc.options.forwardKey.isPressed()) mc.player.setSprinting(mc.player.getHungerManager().getFoodLevel() > 6 && !mc.player.isSneaking() && !mc.player.horizontalCollision && !mc.player.isUsingItem());
        });
    }

    private static double lastX, lastZ, speed;
    private static final long START = System.currentTimeMillis();
    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private static boolean clicking;

    public static void hud(DrawContext c, float td) {
        var mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        boolean press = mc.currentScreen == null && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), 0) == GLFW.GLFW_PRESS;
        if (press && !clicking) clicks.add(now);
        clicking = press;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof EditScreen) return;
        if (Mod.HEALTH.on && mc.options.getPerspective().isFirstPerson()) tags(c, mc, td);
        var font = mc.textRenderer;
        String tag = "COSMIC";
        for (Mod m : new Mod[]{Mod.SPRINT, Mod.NO_HURTCAM, Mod.ZOOM}) if (m.on) tag += " | " + m.label;
        int tx = c.getScaledWindowWidth() - font.getWidth(tag) - 6, ty = c.getScaledWindowHeight() - 16;
        c.fill(tx - 4, ty - 3, tx + font.getWidth(tag) + 4, ty + 11, 0xC0170B2B);
        c.drawText(font, tag, tx, ty, 0xFFD8B4FE, true);
        for (Mod m : Mod.values()) if (m.on && m.hud()) draw(c, m, false);
        if (Mod.CROSSHAIR.on) {
            int x = c.getScaledWindowWidth() / 2, y = c.getScaledWindowHeight() / 2;
            c.fill(x - 1, y - 1, x + 1, y + 1, COLORS[Mod.CROSSHAIR.color]);
        }
    }

    // A tag above each player you can actually see: never invisible ones, never through walls.
    private static void tags(DrawContext c, MinecraftClient mc, float td) {
        var eye = mc.player.getCameraPosVec(td);
        var fwd = mc.player.getRotationVec(td);
        double yaw = Math.toRadians(mc.player.getYaw(td));
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fwd.y, uy = rz * fwd.x - rx * fwd.z, uz = rx * fwd.y;
        double fov = mc.options.getFov().getValue() / (zooming() ? zoom : 1f);
        double focal = c.getScaledWindowHeight() / 2.0 / Math.tan(Math.toRadians(fov) / 2);
        for (var p : mc.world.getPlayers()) {
            if (p == mc.player || p.isInvisible() || !mc.player.canSee(p)) continue;
            var d = p.getLerpedPos(td).add(0, p.getHeight() + 0.75, 0).subtract(eye);
            double depth = d.dotProduct(fwd);
            if (depth < 0.5 || depth > 48) continue;
            int x = (int) (c.getScaledWindowWidth() / 2.0 + (d.x * rx + d.z * rz) * focal / depth);
            int y = (int) (c.getScaledWindowHeight() / 2.0 - (d.x * ux + d.y * uy + d.z * uz) * focal / depth);
            pill(c, x, y - 14, p.getHealth() + p.getAbsorptionAmount());
        }
    }

    static void pill(DrawContext c, int cx, int y, float hp) {
        var font = MinecraftClient.getInstance().textRenderer;
        Mod m = Mod.HEALTH;
        String s = String.format("%.1f HP", hp);
        int w = font.getWidth(s) + 12, x = cx - w / 2;
        if (m.bg) {
            int col = back(m);
            c.fill(x + 3, y, x + w - 3, y + 1, col);
            c.fill(x + 1, y + 1, x + w - 1, y + 3, col);
            c.fill(x, y + 3, x + w, y + 11, col);
            c.fill(x + 1, y + 11, x + w - 1, y + 13, col);
            c.fill(x + 3, y + 13, x + w - 3, y + 14, col);
        }
        c.drawText(font, s, x + 6, y + 3, COLORS[m.color], true);
    }

    private static int count(MinecraftClient mc, Item item) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(item)) n += inv.getStack(i).getCount();
        return n;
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
            case CLOCK -> "Time " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case SESSION -> "Session " + (System.currentTimeMillis() - START) / 60000 + " min";
            case BIOME -> "Biome " + mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
            case DAY -> "Day " + mc.world.getTimeOfDay() / 24000;
            case MEMORY -> "RAM " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB";
            case SPEED -> String.format("Speed %.1f b/s", speed);
            case CPS -> "CPS " + clicks.size();
            case TOTEMS -> "Totems " + count(mc, Items.TOTEM_OF_UNDYING);
            case GAPPLES -> "Gapples " + count(mc, Items.GOLDEN_APPLE);
            case PEARLS -> "Pearls " + count(mc, Items.ENDER_PEARL);
            case ARROWS -> "Arrows " + count(mc, Items.ARROW);
            case DURABILITY -> {
                var i = mc.player.getMainHandStack();
                yield i.isDamageable() ? "Durability " + (i.getMaxDamage() - i.getDamage()) : "Durability -";
            }
            case EFFECTS -> {
                var list = mc.player.getStatusEffects().stream().map(e -> e.getEffectType().value().getName().getString() + " " + e.getDuration() / 20 + "s").toList();
                yield !list.isEmpty() ? String.join(" | ", list) : "Effects: none";
            }
            case PING -> {
                var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                yield "Ping " + (e == null ? 0 : e.getLatency()) + " ms";
            }
            case HEALTH -> {
                var t = target(mc);
                if (t != null) yield String.format("%s  %.1f HP", t.getName().getString(), t.getHealth() + t.getAbsorptionAmount());
                yield "Target: none";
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
            if (!m.title && s.contains(" ")) s = s.substring(s.indexOf(' ') + 1);
            m.w = mc.textRenderer.getWidth(s) + 10;
            m.h = 16;
            if (m.bg) c.fill(0, 0, m.w, m.h, back(m));
            if (m.border) c.fill(0, 0, 2, m.h, COLORS[m.color]);
            c.drawText(mc.textRenderer, s, 5, 4, COLORS[m.color], m.shadow);
        }
        mat.popMatrix();
    }

    static int back(Mod m) { return (0x28 + m.alpha * 0x30) << 24 | 0x170B2B; }

    private static void key(DrawContext c, Mod m, String s, boolean pressed, int x, int y, int w) {
        var font = MinecraftClient.getInstance().textRenderer;
        if (pressed || m.bg) c.fill(x, y, x + w, y + 18, pressed ? COLORS[m.color] : back(m));
        if (m.border) c.fill(x, y + 17, x + w, y + 18, COLORS[m.color]);
        c.drawText(font, s, x + (w - font.getWidth(s)) / 2, y + 5, pressed ? 0xFF14141A : COLORS[m.color], m.shadow && !pressed);
    }

    static void load() {
        var p = new Properties();
        try (var in = Files.newInputStream(FILE)) { p.load(in); } catch (IOException ignored) {}
        menuKey = Integer.parseInt(p.getProperty("menuKey", "75"));
        for (Mod m : Mod.values()) {
            String[] v = p.getProperty("v4." + m.name(), "").split(",");
            if (v.length != 11) continue;
            m.on = v[0].equals("true"); m.bg = v[1].equals("true"); m.shadow = v[2].equals("true");
            m.border = v[3].equals("true"); m.title = v[4].equals("true");
            m.x = Integer.parseInt(v[5]); m.y = Integer.parseInt(v[6]); m.color = Integer.parseInt(v[7]);
            m.key = Integer.parseInt(v[8]); m.scale = Float.parseFloat(v[9]); m.alpha = Integer.parseInt(v[10]);
        }
    }

    static void save() {
        var p = new Properties();
        p.setProperty("menuKey", "" + menuKey);
        for (Mod m : Mod.values())
            p.setProperty("v4." + m.name(), m.on + "," + m.bg + "," + m.shadow + "," + m.border + "," + m.title + "," + m.x + "," + m.y + "," + m.color + "," + m.key + "," + m.scale + "," + m.alpha);
        try (var out = Files.newOutputStream(FILE)) { p.store(out, "Ember"); } catch (IOException ignored) {}
    }
}
