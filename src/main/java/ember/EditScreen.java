package ember;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class EditScreen extends Screen {
    private Ember.Mod drag;
    private boolean turning;
    private float lookX, lookY;
    private double dx, dy, ax, ay;
    private boolean sizing, west, north;

    EditScreen() { super(Text.literal("Customize HUD")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int x, int y, float d) {}

    private Ember.Mod at(double x, double y) {
        for (var m : Ember.Mod.values())
            if (m.on && m.hud() && x >= m.x && y >= m.y && x < m.x + m.w * m.scale && y < m.y + m.h * m.scale) return m;
        return null;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int px = width - 130, py = height / 2 - 90;
        if (lookX == 0) { lookX = px + 55; lookY = py + 60; }
        c.fill(px, py, px + 110, py + 180, 0x80120822);
        net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(c, px, py + 20, px + 110, py + 175, 46, 0.0625f, lookX, lookY, client.player);
        if (Ember.Mod.HEALTH.on) Ember.pill(c, px + 55, py + 6, client.player.getHealth());
        c.drawCenteredTextWithShadow(textRenderer, "Drag to turn", px + 55, py + 184, 0xFFD8B4FE);
        for (var m : Ember.Mod.values()) {
            if (!m.on || !m.hud()) continue;
            Ember.draw(c, m, true);
            int w = (int) (m.w * m.scale), h = (int) (m.h * m.scale);
            c.fill(m.x - 1, m.y - 1, m.x + w + 1, m.y, Ember.RED);
            c.fill(m.x - 1, m.y + h, m.x + w + 1, m.y + h + 1, Ember.RED);
            c.fill(m.x - 1, m.y, m.x, m.y + h, Ember.RED);
            c.fill(m.x + w, m.y, m.x + w + 1, m.y + h, Ember.RED);
            for (int cx : new int[]{m.x, m.x + w}) for (int cy : new int[]{m.y, m.y + h}) c.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);
        }
        c.drawCenteredTextWithShadow(textRenderer, "Drag to move, drag a corner to resize, Esc to finish", width / 2, 8, 0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double x = click.x(), y = click.y();
        turning = x >= width - 130 && x < width - 20 && y >= height / 2 - 90 && y < height / 2 + 90;
        if (turning) return true;
        sizing = false;
        for (var m : Ember.Mod.values()) {
            if (!m.on || !m.hud()) continue;
            double r = m.x + m.w * m.scale, b = m.y + m.h * m.scale;
            boolean w = Math.abs(x - m.x) < 5, e = Math.abs(x - r) < 5, n = Math.abs(y - m.y) < 5, so = Math.abs(y - b) < 5;
            if ((w || e) && (n || so)) {
                drag = m; sizing = true; west = w; north = n;
                ax = w ? r : m.x; ay = n ? b : m.y;
                return true;
            }
        }
        drag = at(x, y);
        if (drag != null) { dx = x - drag.x; dy = y - drag.y; }
        return true;
    }

    @Override public boolean mouseDragged(Click click, double ox, double oy) {
        if (turning) { lookX = (float) click.x(); lookY = (float) click.y(); }
        if (drag == null) return true;
        if (sizing) {
            double size = Math.max(Math.abs(click.x() - ax) / drag.w, Math.abs(click.y() - ay) / drag.h);
            drag.scale = (float) Math.max(0.5, Math.min(4, size));
            drag.x = (int) (west ? ax - drag.w * drag.scale : ax);
            drag.y = (int) (north ? ay - drag.h * drag.scale : ay);
        } else {
            drag.x = (int) Math.max(0, Math.min(width - 10, click.x() - dx));
            drag.y = (int) Math.max(0, Math.min(height - 10, click.y() - dy));
        }
        return true;
    }

    @Override public boolean mouseReleased(Click click) { turning = false; drag = null; Ember.save(); return true; }

    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        var m = at(x, y);
        if (m != null) { m.scale = Math.max(0.5f, Math.min(3f, m.scale + (float) Math.signum(v) * 0.1f)); Ember.save(); }
        return true;
    }

    @Override public void close() { Ember.save(); client.setScreen(new MenuScreen()); }
}
