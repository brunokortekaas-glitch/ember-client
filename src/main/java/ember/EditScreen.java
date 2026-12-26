package ember;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class EditScreen extends Screen {
    private Ember.Mod drag;
    private double dx, dy;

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
        for (var m : Ember.Mod.values()) {
            if (!m.on || !m.hud()) continue;
            Ember.draw(c, m, true);
            int w = (int) (m.w * m.scale), h = (int) (m.h * m.scale);
            c.fill(m.x - 1, m.y - 1, m.x + w + 1, m.y, Ember.RED);
            c.fill(m.x - 1, m.y + h, m.x + w + 1, m.y + h + 1, Ember.RED);
            c.fill(m.x - 1, m.y, m.x, m.y + h, Ember.RED);
            c.fill(m.x + w, m.y, m.x + w + 1, m.y + h, Ember.RED);
        }
        c.drawCenteredTextWithShadow(textRenderer, "Drag to move, scroll to resize, Esc to finish", width / 2, 8, 0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        drag = at(click.x(), click.y());
        if (drag != null) { dx = click.x() - drag.x; dy = click.y() - drag.y; }
        return true;
    }

    @Override public boolean mouseDragged(Click click, double ox, double oy) {
        if (drag != null) {
            drag.x = (int) Math.max(0, Math.min(width - 10, click.x() - dx));
            drag.y = (int) Math.max(0, Math.min(height - 10, click.y() - dy));
        }
        return true;
    }

    @Override public boolean mouseReleased(Click click) { drag = null; Ember.save(); return true; }

    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        var m = at(x, y);
        if (m != null) { m.scale = Math.max(0.5f, Math.min(3f, m.scale + (float) Math.signum(v) * 0.1f)); Ember.save(); }
        return true;
    }

    @Override public void close() { Ember.save(); client.setScreen(new MenuScreen()); }
}
