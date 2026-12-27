package ember;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"All", "HUD", "PvP", "Visual", "Cosmetics"};
    private static final String ICONS = "⚡⌖➤⇅⌨⌚⌛♣☀▦»♥◉☥✿◎➶⚒⚗⇶⛨⊕✛♜✚⚱◈■⚓✺✳❀➴❖≋♨⚛✋⚔☠☕❤⛊★⌂☼⇓⟳❦♛☄⚑⏫";
    private static final Style FONT = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("ember", "cosmic")));
    private Ember.Mod info;
    private static final String[] ROWS = {"Enabled", "Keybind", "Colour", "Background", "Background strength",
        "Text shadow", "Accent line", "Show label", "Size"};

    private Ember.Mod open, menu, waiting;
    private boolean settings, menuKeyWait;
    private String search = "";
    private int tab, scroll, slider = -1, menuX, menuY;
    private long opened = System.currentTimeMillis();
    private float line = 122;
    private final float[] hover = new float[Ember.Mod.values().length], lit = new float[Ember.Mod.values().length];

    MenuScreen() { super(Text.literal("Cosmic")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int x, int y, float d) {}

    private float fit() { return Math.min(1f, Math.min(width / 500f, height / 330f)); }
    private float ox() { return (width / fit() - 480) / 2; }
    private float oy() { return (height / fit() - 290) / 2 + 12; }

    private List<Ember.Mod> mods() {
        return Arrays.stream(Ember.Mod.values())
            .filter(m -> (tab == 0 || m.section.equals(TABS[tab])) && m.label.toLowerCase().contains(search.toLowerCase())).toList();
    }

    private int rows() { return open.hud() ? 9 : open == Ember.Mod.HEALTH ? 5 : open == Ember.Mod.CROSSHAIR || open.section.equals("Cosmetics") ? 3 : 2; }

    private static String name(int k) {
        return k < 0 ? "None" : InputUtil.Type.KEYSYM.createFromCode(k).getLocalizedText().getString();
    }

    static void round(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 3, y, x + w - 3, y + 1, col);
        c.fill(x + 1, y + 1, x + w - 1, y + 3, col);
        c.fill(x, y + 3, x + w, y + h - 3, col);
        c.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, col);
        c.fill(x + 3, y + h - 1, x + w - 3, y + h, col);
    }

    private static void disc(DrawContext c, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            c.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, color);
        }
    }

    // Stars, particles spiralling inward and the black hole they fall into.
    private static void space(DrawContext c, int w, int h, float time) {
        c.fill(0, 0, w, h, 0xC006020F);
        for (int i = 0; i < 110; i++) {
            int a = 90 + (int) (80 * Math.sin(time * 2 + i));
            int x = (i * 7919 + 13) % w, y = (i * 6271 + 37) % h;
            c.fill(x, y, x + 1, y + 1, a << 24 | 0xE9D5FF);
        }
        for (int i = 0; i < 260; i++) {
            float p = (i * 0.618034f + 1 - (time * 0.045f) % 1) % 1;
            double r = 30 + p * 270, angle = i * 2.39996 + time * 0.35 + (1 - p) * 7;
            int x = (int) (w / 2 + Math.cos(angle) * r), y = (int) (h / 2 + Math.sin(angle) * r * 0.6);
            int size = p < 0.4f ? 2 : 1;
            c.fill(x, y, x + size, y + size, (int) (255 * (1 - p)) << 24 | (p < 0.2f ? 0xF0D9FF : 0xA855F7));
        }
        disc(c, w / 2, h / 2, 36, 0x409D4EDD);
        disc(c, w / 2, h / 2, 31, 0xB0C084FC);
        disc(c, w / 2, h / 2, 28, 0xFF000000);
    }

    private static void orb(DrawContext c, int cx, int cy, float time, boolean on) {
        disc(c, cx, cy, 10, on ? 0xFF9D4EDD : 0xFF4B3A66);
        disc(c, cx, cy, 7, 0xFF05010C);
        for (int i = 0; i < 14; i++) {
            double a = i * 0.45 + (on ? time * 2.5 : 0);
            int x = cx + (int) (Math.cos(a) * 17), y = cy + (int) (Math.sin(a) * 5);
            c.fill(x, y, x + 2, y + 2, (on ? 40 + i * 15 : 30 + i * 6) << 24 | 0xD8B4FE);
        }
    }

    private static Text styled(String s) { return Text.literal(s).setStyle(FONT); }
    private void text(DrawContext c, String s, int x, int y, int col) { c.drawText(textRenderer, styled(s), x, y, col, false); }

    // The name pops out over the top edge, letter by letter, with a 3D depth.
    private void title(DrawContext c, float time) {
        var mat = c.getMatrices();
        float x = 240 - textRenderer.getWidth(styled("COSMIC")) * 1.6f;
        for (int i = 0; i < 40; i++) {
            int px = 160 + (i * 37) % 160, py = 10 - (int) ((time * (6 + i % 4) + i * 11) % 36);
            c.fill(px, py, px + 1, py + 1, 0xC0000000 | Ember.RED & 0xFFFFFF);
        }
        for (char letter : "COSMIC".toCharArray()) {
            var ch = styled(String.valueOf(letter));
            mat.pushMatrix();
            mat.translate(x, -20 + (float) Math.sin(time * 3 + x * 0.05f) * 2);
            mat.scale(3f, 3f);
            for (int d = 4; d >= 0; d--) {
                mat.pushMatrix();
                mat.translate(d * 0.3f, d * 0.3f);
                c.drawText(textRenderer, ch, 0, 0, d == 0 ? 0xFFFFFFFF : d == 4 ? 0xFF000000 : 0xFF000000 | (Ember.RED >> 1 & 0x7F7F7F), false);
                mat.popMatrix();
            }
            mat.popMatrix();
            x += textRenderer.getWidth(ch) * 3 + 2;
        }
    }

    private static String describe(Ember.Mod m) {
        return switch (m) {
            case FPS -> "Shows your frames per second.";
            case COORDS -> "Shows your X, Y and Z position.";
            case DIRECTION -> "Shows which way you are facing.";
            case PING -> "Shows your delay to the server.";
            case KEYS -> "Shows which keys and mouse buttons you press.";
            case CLOCK -> "Shows the real time.";
            case SESSION -> "Shows how long you have been playing.";
            case BIOME -> "Shows the biome you are in.";
            case DAY -> "Shows the world's day number.";
            case MEMORY -> "Shows how much RAM the game uses.";
            case SPEED -> "Shows your speed in blocks per second.";
            case HEALTH -> "A floating health tag above players you can see.";
            case CPS -> "Shows your left clicks per second.";
            case DURABILITY -> "Shows the durability of the item in your hand.";
            case EFFECTS -> "Shows your potion effects and their time.";
            case SPRINT -> "Keeps you sprinting while you walk forward.";
            case NO_HURTCAM -> "Stops the screen tilting when you take damage.";
            case ZOOM -> "Hold C to zoom. Scroll to zoom in or out.";
            case CROSSHAIR -> "Adds a dot in the middle of the screen.";
            case ARMOR -> "Armor column with durability and a ! when a piece is low.";
            case MENDXP -> "XP each piece needs, with Mending, to match your best piece.";
            case OFFHAND -> "Shows what is in your off hand.";
            case COOLDOWN -> "Shows how charged your attack is.";
            case NEAREST -> "Distance to the closest player you can see.";
            case HUNGER -> "Shows food and saturation.";
            case MYHP -> "Shows your own health.";
            case ARMORPTS -> "Shows your armor points.";
            case XPLEVEL -> "Shows your XP level.";
            case NETHER -> "Converts your position for nether portals.";
            case LIGHT -> "Light level where you stand.";
            case FALL -> "How far you have fallen.";
            case PEARLCD -> "Ender pearl cooldown.";
            case WINGS -> "Flapping dark wings on your back. Only you see them.";
            case HALO -> "A wizard hat with a spinning star. Only you see it.";
            case PET -> "A little planet that orbits you. Only you see it.";
            case CAPE -> "A waving cape with a planet on it. Only you see it.";
            case BOOST -> "Lowers view distance and other settings for more FPS.";
            default -> "Shows how many " + m.label.toLowerCase() + " you have.";
        };
    }

    private void toggle(DrawContext c, int x, int y, boolean on) {
        round(c, x, y, 26, 13, on ? Ember.RED : 0xFF2A2A31);
        round(c, x + (on ? 15 : 2), y + 2, 9, 9, 0xFFFFFFFF);
    }

    private void nav(DrawContext c, String s, int y, boolean sel, int mx, int my) {
        boolean h = mx >= 8 && mx < 102 && my >= y && my < y + 22;
        if (sel || h) round(c, 8, y, 94, 22, sel ? Ember.RED : 0x30FFFFFF);
        text(c, s, 18, y + 7, sel || h ? 0xFFFFFFFF : 0xFFA5A5B2);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        float f = fit(), t = Math.min(1f, (System.currentTimeMillis() - opened) / 250f);
        float ease = 1 - (1 - t) * (1 - t) * (1 - t), step = Math.min(1f, delta * 0.45f);
        int mx = (int) (mouseX / f - ox()), my = (int) (mouseY / f - oy());
        var mat = c.getMatrices();
        mat.pushMatrix();
        mat.scale(f, f);
        float time = (System.currentTimeMillis() % 1000000) / 1000f;
        Space.draw(c, (int) (width / f) + 1, (int) (height / f) + 1, time);
        mat.translate(ox(), oy() + (1 - ease) * 30);
        round(c, 0, 0, 480, 290, 0xE8000000 | Ember.tint());
        round(c, 0, 0, 111, 290, 0xF0000000);
        for (int i = 0; i < 36; i++) {
            int px = 116 + (i * 61) % 358, py = 282 - (int) ((time * (5 + i % 5) + i * 41) % 272);
            c.fill(px, py, px + 1, py + 1, (40 + i % 6 * 25) << 24 | Ember.RED & 0xFFFFFF);
        }
        nav(c, "Mods", 50, !settings, mx, my);
        nav(c, "Settings", 76, settings, mx, my);
        nav(c, "Edit HUD", 258, false, mx, my);
        Space.hole(c, 55, 180, 13, 160, time);

        if (open != null) {
            text(c, "< " + open.label, 122, 17, 0xFFFFFFFF);
            for (int i = 0; i < rows(); i++) {
                int y = 36 + i * 27;
                round(c, 122, y, 346, 24, 0xE00C0C10);
                text(c, i == 7 && open == Ember.Mod.ARMOR ? "Warn below " + Ember.warnAt + "%" : ROWS[i], 132, y + 8, 0xFFE8E8EE);
                switch (i) {
                    case 0 -> toggle(c, 432, y + 5, open.on);
                    case 3 -> toggle(c, 432, y + 5, open.bg);
                    case 5 -> toggle(c, 432, y + 5, open.shadow);
                    case 6 -> toggle(c, 432, y + 5, open.border);
                    case 7 -> {
                        if (open != Ember.Mod.ARMOR) toggle(c, 432, y + 5, open.title);
                        else {
                            c.fill(340, y + 11, 440, y + 13, 0xFF2A2A31);
                            c.fill(340, y + 11, 340 + Ember.warnAt, y + 13, Ember.RED);
                            round(c, 336 + Ember.warnAt, y + 8, 8, 8, 0xFFFFFFFF);
                        }
                    }
                    case 1 -> {
                        round(c, 370, y + 4, 88, 16, 0xFF1C1C22);
                        text(c, waiting == open ? "Press a key..." : name(open.key), 376, y + 8, 0xFFFFFFFF);
                    }
                    case 2 -> {
                        for (int k = 0; k < Ember.COLORS.length; k++) {
                            if (k == open.color) round(c, 312 + k * 18, y + 4, 16, 16, 0xFFFFFFFF);
                            round(c, 314 + k * 18, y + 6, 12, 12, Ember.COLORS[k]);
                        }
                    }
                    default -> {
                        float v = i == 4 ? open.alpha / 3f : (open.scale - 0.5f) / 3.5f;
                        c.fill(340, y + 11, 440, y + 13, 0xFF2A2A31);
                        c.fill(340, y + 11, 340 + (int) (v * 100), y + 13, Ember.RED);
                        round(c, 336 + (int) (v * 100), y + 8, 8, 8, 0xFFFFFFFF);
                    }
                }
            }
        } else if (settings) {
            text(c, "Settings", 122, 17, 0xFFFFFFFF);
            round(c, 122, 36, 346, 24, 0xE00C0C10);
            text(c, "Menu keybind", 132, 44, 0xFFE8E8EE);
            round(c, 370, 40, 88, 16, 0xFF1C1C22);
            text(c, menuKeyWait ? "Press a key..." : name(Ember.menuKey), 376, 44, 0xFFFFFFFF);
            round(c, 122, 63, 346, 24, 0xFF121216);
            text(c, "Theme (click to change)", 132, 71, 0xFFE8E8EE);
            text(c, Ember.THEME_NAMES[Ember.theme], 376, 71, Ember.RED);
        } else {
            text(c, "Mods", 122, 17, 0xFFFFFFFF);
            round(c, 340, 10, 128, 20, 0xFF121216);
            text(c, search.isEmpty() ? "Type to search..." : search + "_", 348, 16, search.isEmpty() ? 0xFF777782 : 0xFFFFFFFF);
            line += (122 + tab * 58 - line) * step;
            for (int i = 0; i < TABS.length; i++) text(c, TABS[i], 126 + i * 58, 40, i == tab ? 0xFFFFFFFF : 0xFF8A8A96);
            c.fill((int) line, 53, (int) line + 46, 55, Ember.RED);
            var list = mods();
            for (int i = scroll * 4; i < Math.min(list.size(), scroll * 4 + 12); i++) {
                var m = list.get(i);
                int n = m.ordinal(), x = 122 + (i % 4) * 88, y = 62 + (i / 4 - scroll) * 74;
                boolean h = menu == null && mx >= x && mx < x + 82 && my >= y && my < y + 68;
                hover[n] += ((h ? 1 : 0) - hover[n]) * step;
                lit[n] += ((m.on ? 1 : 0) - lit[n]) * step;
                y -= Math.round(hover[n] * 3);
                round(c, x, y, 82, 68, h ? 0xF0191920 : 0xE00C0C10);
                round(c, x, y + 48, 82, 20, 0xFF1C1C22);
                int a = (int) (lit[n] * 255);
                if (a > 3) round(c, x, y + 48, 82, 20, a << 24 | (Ember.RED & 0xFFFFFF));
                if (m.on) round(c, x + 72, y + 5, 5, 5, Ember.RED);
                String icon = String.valueOf(ICONS.charAt(n));
                float size = 2.6f + hover[n] * 0.4f;
                mat.pushMatrix();
                mat.translate(x + 41 - textRenderer.getWidth(icon) * size / 2, y + 25 - 4.5f * size);
                mat.scale(size, size);
                text(c, icon, 0, 0, m.on ? 0xFFFFFFFF : 0xFF8F86A8);
                mat.popMatrix();
                text(c, m.label, x + 41 - textRenderer.getWidth(styled(m.label)) / 2, y + 54, 0xFFFFFFFF);
            }
        }
        if (menu != null) {
            String[] items = {"Open settings", "Description", "Set keybind", menu.on ? "Disable" : "Enable", "Reset to default"};
            round(c, menuX - 1, menuY - 1, 108, 96, 0xFF2C2C34);
            round(c, menuX, menuY, 106, 94, 0xFF08080A);
            for (int i = 0; i < 5; i++) {
                if (mx >= menuX && mx < menuX + 106 && (my - menuY - 2) >= i * 18 && (my - menuY - 2) < i * 18 + 18)
                    round(c, menuX + 2, menuY + 2 + i * 18, 102, 18, 0xFF1C1C22);
                text(c, items[i], menuX + 8, menuY + 7 + i * 18, i == 4 ? Ember.RED : 0xFFFFFFFF);
            }
        }
        title(c, time);
        if (info != null) {
            round(c, 119, 89, 242, 112, Ember.RED);
            round(c, 120, 90, 240, 110, 0xFF08080A);
            text(c, info.label, 134, 102, Ember.RED);
            int ly = 122;
            for (var row : textRenderer.wrapLines(styled(describe(info)), 212)) {
                c.drawText(textRenderer, row, 134, ly, 0xFFE8E8EE, false);
                ly += 12;
            }
            text(c, "Click anywhere to close", 134, 184, 0xFF6E6E78);
        }
        mat.popMatrix();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) (click.x() / fit() - ox()), my = (int) (click.y() / fit() - oy());
        if (info != null) { info = null; return true; }
        if (menu != null) {
            int i = (my - menuY - 2) / 18;
            if (mx >= menuX && mx < menuX + 106 && my >= menuY + 2 && i < 5) {
                if (i == 0) open = menu;
                if (i == 1) info = menu;
                if (i == 2) { open = menu; waiting = menu; }
                if (i == 3) menu.on = !menu.on;
                if (i == 4) {
                    menu.x = menu.defX; menu.y = menu.defY; menu.scale = 1; menu.color = 0; menu.alpha = 2;
                    menu.bg = menu.shadow = menu.title = true; menu.border = false;
                }
                Ember.save();
            }
            menu = null;
        } else if (mx >= 8 && mx < 102) {
            if (my >= 50 && my < 72) { settings = false; open = null; }
            if (my >= 76 && my < 98) { settings = true; open = null; }
            if (my >= 258 && my < 280) client.setScreen(new EditScreen());
        } else if (open != null) {
            int i = (my - 36) / 27;
            if (my < 34) open = null;
            else if (mx >= 122 && mx < 468 && i < rows()) {
                switch (i) {
                    case 0 -> open.on = !open.on;
                    case 1 -> waiting = open;
                    case 2 -> { int k = (mx - 312) / 18; if (mx >= 312 && k < Ember.COLORS.length) open.color = k; }
                    case 3 -> open.bg = !open.bg;
                    case 5 -> open.shadow = !open.shadow;
                    case 6 -> open.border = !open.border;
                    case 7 -> { if (open == Ember.Mod.ARMOR) { slider = i; slide(mx); } else open.title = !open.title; }
                    default -> { slider = i; slide(mx); }
                }
                Ember.save();
            }
        } else if (settings) {
            if (mx >= 370 && my >= 40 && my < 56) menuKeyWait = true;
            if (mx >= 122 && my >= 63 && my < 87) { Ember.theme((Ember.theme + 1) % Ember.THEMES.length); Ember.save(); }
        } else if (my >= 34 && my < 56) {
            int n = (mx - 122) / 58;
            if (mx >= 122 && n < TABS.length) { tab = n; scroll = 0; }
        } else {
            var list = mods();
            for (int i = scroll * 4; i < Math.min(list.size(), scroll * 4 + 12); i++) {
                int x = 122 + (i % 4) * 88, y = 62 + (i / 4 - scroll) * 74;
                if (mx < x || mx >= x + 82 || my < y || my >= y + 68) continue;
                var m = list.get(i);
                if (click.button() == 1) { menu = m; menuX = Math.min(mx, 370); menuY = Math.min(my, 190); }
                else { m.on = !m.on; Ember.save(); }
            }
        }
        return true;
    }

    private void slide(double mx) {
        float v = (float) Math.max(0, Math.min(1, (mx - 340) / 100));
        if (slider == 7) Ember.warnAt = Math.round(v * 100); else if (slider == 4) open.alpha = Math.round(v * 3); else open.scale = 0.5f + v * 3.5f;
    }

    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        if (slider >= 0 && open != null) slide(click.x() / fit() - ox());
        return true;
    }

    @Override public boolean mouseReleased(Click click) { slider = -1; Ember.save(); return true; }

    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min((mods().size() - 1) / 4 - 2, scroll - (int) Math.signum(v)));
        return true;
    }

    @Override public boolean charTyped(CharInput input) {
        if (open == null && !settings && waiting == null && search.length() < 18) { search += input.asString(); scroll = 0; }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int code = input.key();
        if (waiting != null || menuKeyWait) {
            int k = code == 256 || code == 259 ? -1 : code;
            if (waiting != null) waiting.key = k; else if (k > 0) Ember.menuKey = k;
            waiting = null;
            menuKeyWait = false;
            Ember.save();
            return true;
        }
        if (code == 256 && info != null) { info = null; return true; }
        if (code == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (code == 256 && (menu != null || open != null)) { if (menu != null) menu = null; else open = null; return true; }
        return super.keyPressed(input);
    }
}
