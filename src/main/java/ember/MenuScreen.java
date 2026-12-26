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

    MenuScreen() { super(Text.literal("Ember")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int x, int y, float d) {}

    private String[] rows() {
        if (open != null) return new String[]{
            "Key: " + (waiting == 1 ? "press a key..." : name(open.key)), "Colour (click)",
            "Background: " + (open.bg ? "on" : "off"), String.format("Size: %.1f  (L + / R -)", open.scale),
            "Reset position", "< Back"};
        if (tab.equals("Settings")) return new String[]{
            "Menu key: " + (waiting == 2 ? "press a key..." : name(Ember.menuKey)), "Customize HUD"};
        return Arrays.stream(Ember.Mod.values()).filter(m -> m.section.equals(tab)).map(m -> m.label).toArray(String[]::new);
    }

    private static String name(int k) {
        return k < 0 ? "none" : InputUtil.Type.KEYSYM.createFromCode(k).getLocalizedText().getString();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int l = width / 2 - 150, t = height / 2 - 90;
        c.fill(l, t, l + 300, t + 180, 0xE8101014);
        c.fill(l, t, l + 300, t + 2, Ember.RED);
        c.drawTextWithShadow(textRenderer, open == null ? "EMBER" : open.label, l + 10, t + 10, Ember.RED);
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equals(tab)) c.fill(l + 6, t + 28 + i * 22, l + 76, t + 46 + i * 22, 0xFF5A1018);
            c.drawTextWithShadow(textRenderer, TABS[i], l + 14, t + 33 + i * 22, 0xFFFFFFFF);
        }
        String[] rows = rows();
        for (int i = 0; i < rows.length; i++) {
            int y = t + 28 + i * 22, x = l + 86;
            boolean hover = mx >= x && mx < l + 290 && my >= y && my < y + 20;
            c.fill(x, y, l + 290, y + 20, hover ? 0xFF2C2C34 : 0xFF1C1C22);
            int color = open != null && i == 1 ? Ember.COLORS[open.color] : 0xFFFFFFFF;
            c.drawTextWithShadow(textRenderer, rows[i], x + 8, y + 6, color);
            if (open == null && !tab.equals("Settings")) {
                boolean on = Arrays.stream(Ember.Mod.values()).filter(m -> m.section.equals(tab)).toList().get(i).on;
                c.fill(l + 256, y + 5, l + 282, y + 15, on ? Ember.RED : 0xFF55555F);
                int knob = on ? l + 272 : l + 257;
                c.fill(knob, y + 6, knob + 9, y + 14, 0xFFFFFFFF);
            }
        }
        c.drawTextWithShadow(textRenderer, "Left click: on/off   Right click: settings", l + 10, t + 167, 0xFF888890);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int l = width / 2 - 150, t = height / 2 - 90;
        if (my < t + 28) return true;
        int i = (int) (my - t - 28) / 22;
        if (mx >= l + 6 && mx < l + 76 && i < TABS.length) { tab = TABS[i]; open = null; waiting = 0; return true; }
        if (mx < l + 86 || mx >= l + 290 || i >= rows().length) return true;
        boolean right = click.button() == 1;
        if (open != null) {
            switch (i) {
                case 0 -> waiting = 1;
                case 1 -> open.color = (open.color + 1) % Ember.COLORS.length;
                case 2 -> open.bg = !open.bg;
                case 3 -> open.scale = Math.max(0.5f, Math.min(3f, open.scale + (right ? -0.1f : 0.1f)));
                case 4 -> { open.x = open.defX; open.y = open.defY; open.scale = 1; }
                default -> open = null;
            }
        } else if (tab.equals("Settings")) {
            if (i == 0) waiting = 2; else client.setScreen(new EditScreen());
        } else {
            var m = Arrays.stream(Ember.Mod.values()).filter(x -> x.section.equals(tab)).toList().get(i);
            if (right) open = m; else m.on = !m.on;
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
