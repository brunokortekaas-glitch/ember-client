package ember;

import java.util.Arrays;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"HUD", "PvP", "Visual", "Settings"};
    private String tab = "HUD";
    private Ember.Mod open;
    private int waiting; // 0 none, 1 mod key, 2 menu key
    private int scroll;
    private final long opened = System.currentTimeMillis();
    private final float[] knob = new float[Ember.Mod.values().length];

    MenuScreen() { super(Text.literal("Ember")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int x, int y, float d) {}

    private String[] rows() {
        if (open != null) return new String[]{
            "< Back", "Key: " + (waiting == 1 ? "press a key..." : name(open.key)), "Colour (L next / R previous)",
            "Background: " + yes(open.bg), "Background strength: " + (open.alpha + 1), "Text shadow: " + yes(open.shadow),
            "Accent line: " + yes(open.border), "Show label: " + yes(open.title),
            String.format("Size: %.1f  (L + / R -)", open.scale), "Reset position"};
        if (tab.equals("Settings")) return new String[]{
            "Menu key: " + (waiting == 2 ? "press a key..." : name(Ember.menuKey)), "Customize HUD"};
        return mods().stream().map(m -> m.label).toArray(String[]::new);
    }

    private static String yes(boolean b) { return b ? "on" : "off"; }
    private java.util.List<Ember.Mod> mods() { return Arrays.stream(Ember.Mod.values()).filter(m -> m.section.equals(tab)).toList(); }
    private float fit() { return Math.min(1f, Math.min(width / 440f, height / 280f)); }
    private int left() { return (int) (width / fit() / 2) - 210; }
    private int top() { return (int) (height / fit() / 2) - 130; }

    private static String name(int k) {
        return k < 0 ? "none" : InputUtil.Type.KEYSYM.createFromCode(k).getLocalizedText().getString();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        float f = fit(), t01 = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        float ease = 1 - (1 - t01) * (1 - t01) * (1 - t01);
        int l = left(), t = top();
        double x0 = mx / f, y0 = my / f;
        var mat = c.getMatrices();
        mat.pushMatrix();
        mat.scale(f, f);
        mat.translate(0f, (1 - ease) * 40);
        c.fill(l - 2, t - 2, l + 422, t + 262, 0x60000000);
        c.fill(l, t, l + 420, t + 260, 0xF017171D);
        c.fill(l, t, l + 110, t + 260, 0xF0111116);
        c.fill(l, t, l + 420, t + 3, Ember.RED);
        c.drawTextWithShadow(textRenderer, "EMBER", l + 16, t + 16, Ember.RED);
        c.drawTextWithShadow(textRenderer, open == null ? tab : open.label, l + 124, t + 16, 0xFFE8E8EE);
        for (int i = 0; i < TABS.length; i++) {
            boolean sel = TABS[i].equals(tab);
            if (sel) c.fill(l + 8, t + 40 + i * 30, l + 102, t + 64 + i * 30, 0x50C9606A);
            c.drawTextWithShadow(textRenderer, TABS[i], l + (sel ? 24 : 18), t + 48 + i * 30, sel ? 0xFFFFFFFF : 0xFF9999A4);
        }
        String[] rows = rows();
        for (int i = scroll; i < Math.min(rows.length, scroll + 8); i++) {
            int y = t + 40 + (i - scroll) * 26, x = l + 120;
            boolean hover = x0 >= x && x0 < l + 410 && y0 >= y && y0 < y + 23;
            int in = hover ? 3 : 0;
            c.fill(x, y, l + 410, y + 23, hover ? 0xFF2E2E38 : 0xFF1F1F27);
            if (hover) c.fill(x, y, x + 2, y + 23, Ember.RED);
            int color = open != null && i == 2 ? Ember.COLORS[open.color] : 0xFFE8E8EE;
            c.drawTextWithShadow(textRenderer, rows[i], x + 10 + in, y + 8, color);
            if (open == null && !tab.equals("Settings")) {
                var m = mods().get(i);
                float k = knob[m.ordinal()] += ((m.on ? 1 : 0) - knob[m.ordinal()]) * Math.min(1f, delta * 0.5f);
                c.fill(l + 374, y + 6, l + 402, y + 17, m.on ? Ember.RED : 0xFF4A4A55);
                int kx = l + 375 + (int) (k * 17);
                c.fill(kx, y + 7, kx + 9, y + 16, 0xFFFFFFFF);
            }
        }
        c.drawTextWithShadow(textRenderer, "Left: on/off   Right: settings   Scroll: more", l + 124, t + 248, 0xFF777782);
        mat.popMatrix();
    }

    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(rows().length - 8, scroll - (int) Math.signum(v)));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x() / fit(), my = click.y() / fit();
        int l = left(), t = top();
        if (my < t + 40) return true;
        if (mx >= l + 8 && mx < l + 102) {
            int n = (int) (my - t - 40) / 30;
            if (n < TABS.length) { tab = TABS[n]; open = null; waiting = 0; scroll = 0; }
            return true;
        }
        int slot = (int) (my - t - 40) / 26, i = slot + scroll;
        if (mx < l + 120 || mx >= l + 410 || slot >= 8 || i >= rows().length) return true;
        boolean right = click.button() == 1;
        int step = right ? -1 : 1;
        if (open != null) {
            switch (i) {
                case 0 -> { open = null; scroll = 0; }
                case 1 -> waiting = 1;
                case 2 -> open.color = Math.floorMod(open.color + step, Ember.COLORS.length);
                case 3 -> open.bg = !open.bg;
                case 4 -> open.alpha = Math.floorMod(open.alpha + step, 4);
                case 5 -> open.shadow = !open.shadow;
                case 6 -> open.border = !open.border;
                case 7 -> open.title = !open.title;
                case 8 -> open.scale = Math.max(0.5f, Math.min(4f, open.scale + step * 0.1f));
                default -> { open.x = open.defX; open.y = open.defY; open.scale = 1; }
            }
        } else if (tab.equals("Settings")) {
            if (i == 0) waiting = 2; else client.setScreen(new EditScreen());
        } else {
            var m = mods().get(i);
            if (right) { open = m; scroll = 0; } else m.on = !m.on;
        }
        Ember.save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waiting == 0) return super.keyPressed(input);
        int k = input.key() == 256 || input.key() == 259 ? -1 : input.key(); // Esc or Backspace clears
        if (waiting == 1) open.key = k; else if (k > 0) Ember.menuKey = k;
        waiting = 0;
        Ember.save();
        return true;
    }
}
