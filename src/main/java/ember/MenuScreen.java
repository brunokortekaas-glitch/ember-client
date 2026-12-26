package ember;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    MenuScreen() { super(Text.literal("Ember PvP")); }

    @Override
    protected void init() {
        int y = 40;
        for (Ember.Mod m : Ember.Mod.values()) {
            addDrawableChild(ButtonWidget.builder(label(m), b -> {
                m.on = !m.on;
                b.setMessage(label(m));
                Ember.save();
            }).dimensions(width / 2 - 90, y, 180, 20).build());
            y += 23;
        }
    }

    private static Text label(Ember.Mod m) {
        return Text.literal((m.on ? "§c● " : "§8○ ") + "§f" + m.label);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(width / 2 - 104, 16, width / 2 + 104, 206, Ember.BG);
        c.fill(width / 2 - 104, 16, width / 2 + 104, 18, Ember.RED);
        c.drawCenteredTextWithShadow(textRenderer, title, width / 2, 26, Ember.RED);
        super.render(c, mouseX, mouseY, delta);
    }
}
