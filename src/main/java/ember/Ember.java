package ember;

import java.io.*;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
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
import net.minecraft.item.ItemStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.world.World;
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
        ZOOM("Scroll zoom", "Visual", -1, -1), CROSSHAIR("Crosshair dot", "Visual", -1, -1),
        ARMOR("Armor HUD", "PvP", 200, 6),
        MENDXP("Mend XP", "PvP", -1, -1),
        XPBOTTLES("XP bottles", "PvP", 200, 52),
        CRYSTALS("End crystals", "PvP", 200, 70),
        OBSIDIAN("Obsidian", "PvP", 200, 88),
        ANCHORS("Anchors", "PvP", 200, 106),
        GLOWSTONE("Glowstone", "PvP", 200, 124),
        COBWEBS("Cobwebs", "PvP", 200, 142),
        EGAPPLES("Ench. gapples", "PvP", 200, 160),
        CARROTS("Gold carrots", "PvP", 200, 178),
        CHORUS("Chorus fruit", "PvP", 200, 196),
        WATER("Water buckets", "PvP", 200, 214),
        LAVA("Lava buckets", "PvP", 200, 232),
        SPLASH("Splash pots", "PvP", 200, 250),
        OFFHAND("Offhand", "PvP", 300, 52),
        COOLDOWN("Attack charge", "PvP", 300, 70),
        NEAREST("Nearest player", "PvP", 300, 88),
        HUNGER("Food", "PvP", 300, 106),
        MYHP("My health", "PvP", 300, 124),
        ARMORPTS("Armor points", "PvP", 300, 142),
        XPLEVEL("XP level", "PvP", 300, 160),
        NETHER("Nether coords", "PvP", 300, 178),
        LIGHT("Light level", "PvP", 300, 196),
        FALL("Fall distance", "PvP", 300, 214),
        PEARLCD("Pearl cooldown", "PvP", 300, 232),
        WINGS("Cosmic wings", "Cosmetics", -1, -1),
        HALO("Wizard hat", "Cosmetics", -1, -1),
        PET("Planet pet", "Cosmetics", -1, -1),
        CAPE("Nebula cape", "Cosmetics", -1, -1), BOOST("FPS boost", "Visual", -1, -1);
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
            on = java.util.List.of("FPS", "COORDS", "PING", "KEYS", "HEALTH", "ZOOM", "ARMOR", "MENDXP", "WINGS", "HALO", "PET", "CAPE").contains(name());
        }
        boolean hud() { return defX >= 0; }
    }

    static final int[] THEMES = {0xFF9D4EDD, 0xFF9D4EDD, 0xFFE0465A, 0xFF55D5FF, 0xFF8A8A94};
    static final int[] TINTS = {0x000000, 0x120822, 0x120306, 0x030C12, 0x000000};
    static final String[] THEME_NAMES = {"Void black", "Nebula", "Crimson", "Ice", "Blackout"};
    static int theme, warnAt = 25;
    private static String boostOld = "";
    static int RED = 0xFF9D4EDD;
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
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer r) helper.register(new Cosmetics(r));
        });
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
            boost(mc);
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
        Space.planet(c, tx - 20, ty + 3, 6, (System.currentTimeMillis() % 1000000) / 1000f);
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
            pill(c, x, y - 18, p.getHealth() + p.getAbsorptionAmount());
        }
    }

    static void pill(DrawContext c, int cx, int y, float hp) {
        var font = MinecraftClient.getInstance().textRenderer;
        Mod m = Mod.HEALTH;
        long t = System.currentTimeMillis();
        int accent = COLORS[m.color] & 0xFFFFFF, w = 58, x = cx - w / 2;
        y += (int) Math.round(Math.sin(t / 350.0) * 2);
        int glow = (int) (60 + 40 * Math.sin(t / 250.0));
        MenuScreen.round(c, x - 2, y - 2, w + 4, 23, glow / 2 << 24 | accent);
        MenuScreen.round(c, x - 1, y - 1, w + 2, 21, 0xC0000000 | accent);
        MenuScreen.round(c, x, y, w, 19, m.bg ? 0xF0000000 | back(m) & 0xFFFFFF : 0xF005020A);
        String s = String.format("%.1f", hp);
        int tx = cx - (font.getWidth(s) + 11) / 2;
        c.drawText(font, "\u2764", tx, y + 4, 0xFF000000 | accent, false);
        c.drawText(font, s, tx + 11, y + 4, 0xFFFFFFFF, true);
        int bar = (int) ((w - 10) * Math.min(1f, hp / 20f));
        c.fill(x + 5, y + 14, x + w - 5, y + 16, 0xFF2A1840);
        c.fill(x + 5, y + 14, x + 5 + bar, y + 16, 0xFF000000 | accent);
        int shine = (int) (t / 25 % (w - 10));
        if (shine < bar - 3) c.fill(x + 5 + shine, y + 14, x + 8 + shine, y + 16, 0xC0FFFFFF);
    }

    static void box(DrawContext c, Mod m, int w, int h) {
        int accent = COLORS[m.color] & 0xFFFFFF;
        long t = System.currentTimeMillis();
        MenuScreen.round(c, 0, 0, w, h, back(m));
        c.fill(3, 0, w - 3, 1, 0xC0000000 | accent);
        c.fill(3, h - 1, w - 3, h, 0x60000000 | accent);
        for (int i = 0; i < 4; i++) {
            int x = 3 + (i * 37 + m.ordinal() * 13) % Math.max(1, w - 6), y = 2 + (i * 11 + m.ordinal() * 3) % Math.max(1, h - 4);
            int a = (int) (70 + 60 * Math.sin(t / 300.0 + i * 2 + m.ordinal()));
            c.fill(x, y, x + 1, y + 1, a << 24 | 0xE9D5FF);
        }
        int shine = (int) ((t / 18 + m.ordinal() * 17) % (w + 40));
        if (shine < w - 12) c.fill(3 + shine, 0, 9 + shine, 1, 0xFFFFFFFF);
    }

    static void theme(int t) { theme = t; RED = THEMES[t]; COLORS[0] = RED; }
    static int tint() { return TINTS[theme]; }

    // Lowers heavy video settings while on, and puts your own values back when off.
    private static void boost(MinecraftClient mc) {
        if (Mod.BOOST.on != boostOld.isEmpty()) return;
        var o = mc.options;
        if (Mod.BOOST.on) {
            boostOld = o.getViewDistance().getValue() + " " + o.getMaxFps().getValue() + " " + o.getEnableVsync().getValue() + " " + o.getEntityShadows().getValue() + " " + o.getEntityDistanceScaling().getValue();
            o.getViewDistance().setValue(Math.min(8, o.getViewDistance().getValue()));
            o.getMaxFps().setValue(260);
            o.getEnableVsync().setValue(false);
            o.getEntityShadows().setValue(false);
            o.getEntityDistanceScaling().setValue(0.75);
        } else {
            String[] v = boostOld.split(" ");
            o.getViewDistance().setValue(Integer.parseInt(v[0]));
            o.getMaxFps().setValue(Integer.parseInt(v[1]));
            o.getEnableVsync().setValue(Boolean.parseBoolean(v[2]));
            o.getEntityShadows().setValue(Boolean.parseBoolean(v[3]));
            o.getEntityDistanceScaling().setValue(Double.parseDouble(v[4]));
            boostOld = "";
        }
        o.write();
        save();
    }

    // Vertical armor column: durability under each piece, a red ! when low, mend XP beside it.
    private static void armor(DrawContext c, MinecraftClient mc, Mod m) {
        var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        double best = 0;
        for (var slot : slots) {
            var it = mc.player.getEquippedStack(slot);
            if (it.isDamageable()) best = Math.max(best, 1.0 - (double) it.getDamage() / it.getMaxDamage());
        }
        m.w = Mod.MENDXP.on ? 58 : 28; m.h = 118;
        if (m.bg) box(c, m, m.w, m.h);
        long t = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            var it = mc.player.getEquippedStack(slots[i]);
            int y = 5 + i * 28;
            MenuScreen.round(c, 4, y, 20, 19, 0x50000000);
            if (!it.isDamageable()) { small(c, "-", 14, y + 7, 0xFF66666F); continue; }
            int left = it.getMaxDamage() - it.getDamage(), pct = left * 100 / it.getMaxDamage();
            boolean low = pct <= warnAt;
            if (low) MenuScreen.round(c, 4, y, 20, 19, (int) (100 + 70 * Math.sin(t / 150.0)) << 24 | 0xFF2035);
            c.drawItem(it, 6, y + 1);
            c.fill(6, y + 18, 22, y + 19, 0xFF2A2A31);
            c.fill(6, y + 18, 6 + 16 * pct / 100, y + 19, low ? 0xFFFF4050 : COLORS[m.color]);
            small(c, "" + left, 14, y + 21, low ? 0xFFFF6070 : 0xFFE8E8EE);
            if (low) {
                MenuScreen.round(c, 19, y - 3, 9, 11, 0xFFFF2035);
                c.drawText(mc.textRenderer, "!", 23, y - 1, 0xFFFFFFFF, false);
            }
            int xp = (int) Math.ceil(Math.max(0, best * it.getMaxDamage() - left) / 2);
            if (Mod.MENDXP.on) small(c, xp == 0 ? "OK" : "+" + xp + "xp", 42, y + 7, xp == 0 ? 0xFF66E090 : 0xFFFFE066);
        }
    }

    private static void small(DrawContext c, String s, int cx, int y, int color) {
        var mat = c.getMatrices();
        mat.pushMatrix();
        mat.translate((float) cx, (float) y);
        mat.scale(0.65f, 0.65f);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, s, 0, 0, color);
        mat.popMatrix();
    }

    private static String nearest(MinecraftClient mc) {
        double best = 999;
        for (var p : mc.world.getPlayers())
            if (p != mc.player && !p.isInvisible() && mc.player.canSee(p)) best = Math.min(best, mc.player.distanceTo(p));
        return best == 999 ? "-" : String.format("%.1fm", best);
    }

    private static String nether(MinecraftClient mc) {
        double k = mc.world.getRegistryKey() == World.NETHER ? 8 : 0.125;
        return String.format("Portal %.0f %.0f", mc.player.getX() * k, mc.player.getZ() * k);
    }

    // Client-side particle cosmetics, seen in third person (F5).
    private static void cosmetics(MinecraftClient mc) {
        if (mc.world == null || mc.options.getPerspective().isFirstPerson() || mc.player.isInvisible()) return;
        var p = mc.player;
        double yaw = Math.toRadians(p.bodyYaw), t = System.currentTimeMillis() / 1000.0;
        double bx = Math.sin(yaw), bz = -Math.cos(yaw), sx = Math.cos(yaw), sz = Math.sin(yaw);
        double x = p.getX(), y = p.getY(), z = p.getZ(), top = y + p.getHeight();
        if (Mod.WINGS.on) for (int i = 1; i <= 12; i++) {
            double k = i / 12.0, spread = k * 1.3, back = 0.25 + k * 0.2;
            double lift = Math.sin(k * 2.7) * 0.7 + Math.sin(t * 4) * k * 0.35;
            for (int side = -1; side <= 1; side += 2) {
                double wx = x + bx * back + sx * side * spread, wz = z + bz * back + sz * side * spread;
                dust(mc, wx, y + 1.25 + lift, wz, COLORS[Mod.WINGS.color]);
                dust(mc, wx, y + 0.85 + lift * 0.8 + k * 0.2, wz, 0x5B21B6);
                if (i % 2 == 0) dust(mc, wx, y + 1.05 + lift * 0.9 + k * 0.1, wz, 0x9D4EDD);
            }
        }
        if (Mod.HALO.on) for (int ring = 0; ring < 5; ring++) {
            double r = 0.45 - ring * 0.09;
            int points = 18 - ring * 3;
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points + t;
                dust(mc, x + Math.cos(a) * r, top + 0.1 + ring * 0.13, z + Math.sin(a) * r, ring == 1 ? 0xFFFFFF : COLORS[Mod.HALO.color]);
            }
        }
        if (Mod.PET.on) {
            double px = x + Math.cos(t) * 1.2, py = y + 1.5 + Math.sin(t * 3) * 0.15, pz = z + Math.sin(t) * 1.2;
            for (int i = 0; i < 16; i++) {
                double h = 1 - i / 7.5, r = Math.sqrt(Math.max(0, 1 - h * h)) * 0.18, a = i * 2.4;
                dust(mc, px + Math.cos(a) * r, py + h * 0.18, pz + Math.sin(a) * r, COLORS[Mod.PET.color]);
                double o = i * Math.PI / 8 + t * 3;
                dust(mc, px + Math.cos(o) * 0.36, py + Math.sin(o) * 0.08, pz + Math.sin(o) * 0.36, 0xE9D5FF);
            }
        }
    }

    private static void dust(MinecraftClient mc, double x, double y, double z, int rgb) {
        var particle = mc.particleManager.addParticle(new DustParticleEffect(rgb & 0xFFFFFF, 0.55f), x, y, z, 0, 0, 0);
        if (particle != null) particle.setMaxAge(2);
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
            case XPBOTTLES -> "XP bottles " + count(mc, Items.EXPERIENCE_BOTTLE);
            case CRYSTALS -> "Crystals " + count(mc, Items.END_CRYSTAL);
            case OBSIDIAN -> "Obsidian " + count(mc, Items.OBSIDIAN);
            case ANCHORS -> "Anchors " + count(mc, Items.RESPAWN_ANCHOR);
            case GLOWSTONE -> "Glowstone " + count(mc, Items.GLOWSTONE);
            case COBWEBS -> "Cobwebs " + count(mc, Items.COBWEB);
            case EGAPPLES -> "Egaps " + count(mc, Items.ENCHANTED_GOLDEN_APPLE);
            case CARROTS -> "Carrots " + count(mc, Items.GOLDEN_CARROT);
            case CHORUS -> "Chorus " + count(mc, Items.CHORUS_FRUIT);
            case WATER -> "Water " + count(mc, Items.WATER_BUCKET);
            case LAVA -> "Lava " + count(mc, Items.LAVA_BUCKET);
            case SPLASH -> "Splash " + count(mc, Items.SPLASH_POTION);
            case OFFHAND -> "Offhand " + (mc.player.getOffHandStack().isEmpty() ? "-" : mc.player.getOffHandStack().getName().getString());
            case COOLDOWN -> "Attack " + (int) (mc.player.getAttackCooldownProgress(0.5f) * 100) + "%";
            case NEAREST -> "Nearest " + nearest(mc);
            case HUNGER -> "Food " + mc.player.getHungerManager().getFoodLevel() + " +" + (int) mc.player.getHungerManager().getSaturationLevel();
            case MYHP -> String.format("HP %.1f", mc.player.getHealth() + mc.player.getAbsorptionAmount());
            case ARMORPTS -> "Armor " + mc.player.getArmor();
            case XPLEVEL -> "Level " + mc.player.experienceLevel;
            case NETHER -> nether(mc);
            case LIGHT -> "Light " + mc.world.getLightLevel(mc.player.getBlockPos());
            case FALL -> String.format("Fall %.1f", (double) mc.player.fallDistance);
            case PEARLCD -> "Pearl CD " + (int) (mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(Items.ENDER_PEARL), 0f) * 100) + "%";
            default -> null;
        };
        if (s == null && m != Mod.KEYS && m != Mod.ARMOR) return;
        var mat = c.getMatrices();
        mat.pushMatrix();
        mat.translate((float) m.x, (float) m.y);
        mat.scale(m.scale, m.scale);
        if (m == Mod.ARMOR) armor(c, mc, m);
        else if (m == Mod.KEYS) {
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
            if (m.bg) box(c, m, m.w, m.h);
            if (m.border) c.fill(0, 0, 2, m.h, COLORS[m.color]);
            c.drawText(mc.textRenderer, s, 5, 4, COLORS[m.color], m.shadow);
        }
        mat.popMatrix();
    }

    static int back(Mod m) { return (0x28 + m.alpha * 0x30) << 24 | 0x05020A; }

    private static void key(DrawContext c, Mod m, String s, boolean pressed, int x, int y, int w) {
        var font = MinecraftClient.getInstance().textRenderer;
        if (pressed || m.bg) MenuScreen.round(c, x, y, w, 18, pressed ? COLORS[m.color] : back(m));
        if (m.border) c.fill(x, y + 17, x + w, y + 18, COLORS[m.color]);
        c.drawText(font, s, x + (w - font.getWidth(s)) / 2, y + 5, pressed ? 0xFF14141A : COLORS[m.color], m.shadow && !pressed);
    }

    static void load() {
        var p = new Properties();
        try (var in = Files.newInputStream(FILE)) { p.load(in); } catch (IOException ignored) {}
        menuKey = Integer.parseInt(p.getProperty("menuKey", "75"));
        theme(Integer.parseInt(p.getProperty("theme", "0")));
        warnAt = Integer.parseInt(p.getProperty("warnAt", "25"));
        boostOld = p.getProperty("boostOld", "");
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
        p.setProperty("theme", "" + theme);
        p.setProperty("warnAt", "" + warnAt);
        p.setProperty("boostOld", boostOld);
        for (Mod m : Mod.values())
            p.setProperty("v4." + m.name(), m.on + "," + m.bg + "," + m.shadow + "," + m.border + "," + m.title + "," + m.x + "," + m.y + "," + m.color + "," + m.key + "," + m.scale + "," + m.alpha);
        try (var out = Files.newOutputStream(FILE)) { p.store(out, "Ember"); } catch (IOException ignored) {}
    }
}
