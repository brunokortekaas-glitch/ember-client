package ember;

import net.minecraft.client.gui.DrawContext;

public final class Space {
    static void disc(DrawContext c, int cx, int cy, int r, int col) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            c.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, col);
        }
    }

    static void draw(DrawContext c, int w, int h, float t) {
        c.fill(0, 0, w, h, 0xD0030108);
        for (int i = 0; i < 160; i++) {
            int x = (i * 7919 + 13) % w, y = (i * 6271 + 37) % h, a = 110 + (int) (100 * Math.sin(t * 1.7 + i));
            c.fill(x, y, x + (i % 31 == 0 ? 2 : 1), y + (i % 31 == 0 ? 2 : 1), a << 24 | (i % 5 == 0 ? 0xC084FC : 0xF5F0FF));
        }
        float s = (t * 0.3f) % 1;
        for (int k = 0; k < 16; k++) {
            int x = (int) (w * (0.1f + s * 0.8f)) - k * 3, y = (int) (h * (0.05f + s * 0.25f)) - k;
            c.fill(x, y, x + 3, y + 1, (210 - k * 13) << 24 | 0xE9D5FF);
        }
        hole(c, w / 2, h / 2, Math.min(w, h) / 6, 650, t);
        planet(c, w - 32, 34, 17, t);
        planet(c, 24, h - 24, 9, t);
    }

    // Far side of the disk, its lensed image bent around the shadow, then the near side in front.
    static void hole(DrawContext c, int cx, int cy, int r, int n, float t) {
        for (int k = 3; k > 0; k--) disc(c, cx, cy, r + k * r / 5, 0x109D4EDD);
        stream(c, cx, cy, r, n, t, false);
        for (int i = 0; i < n / 2; i++) {
            double f = (i * 0.5698) % 1, rad = r * (1.05 + f * f * 0.55), a = i * 2.39996 + t * 1.2 / (1 + f);
            double sin = Math.sin(a);
            int x = (int) (cx + Math.cos(a) * rad), y = (int) (cy + sin * rad * (sin < 0 ? 0.98 : 0.8));
            int col = colour(f, a);
            if (sin > 0) col = (col >>> 25) << 24 | (col & 0xFFFFFF);
            c.fill(x - 1, y, x + 2, y + 1, col);
        }
        disc(c, cx, cy, r, 0xFF000000);
        for (int i = 0; i < 150; i++) {
            double a = i * Math.PI / 75;
            int x = (int) Math.round(cx + Math.cos(a) * r), y = (int) Math.round(cy + Math.sin(a) * r);
            c.fill(x, y, x + 1, y + 1, (int) (190 - 60 * Math.cos(a)) << 24 | 0xFBEFFF);
        }
        stream(c, cx, cy, r, n, t, true);
    }

    private static void stream(DrawContext c, int cx, int cy, int r, int n, float t, boolean front) {
        for (int i = 0; i < n; i++) {
            double f = (i * 0.7548776) % 1, d = 1.2 + f * f * 2.8, a = i * 2.39996 + t * 2.6 / Math.pow(d, 1.5);
            if ((Math.sin(a) > 0) != front) continue;
            int x = (int) (cx + Math.cos(a) * d * r), y = (int) (cy + Math.sin(a) * d * r * 0.2);
            int len = 2 + (int) (Math.abs(Math.sin(a)) * r * 0.2);
            c.fill(x - len / 2, y, x + len / 2 + 1, y + 1, colour(f, a));
        }
    }

    // Hotter near the centre, brighter on the side rotating towards the viewer.
    private static int colour(double f, double a) {
        int rgb = f < 0.15 ? 0xFFF4FF : f < 0.35 ? 0xE9B3FF : f < 0.65 ? 0xA855F7 : 0x5B21B6;
        int alpha = (int) (255 * Math.min(1, (1 - f * 0.6) * (0.75 - 0.35 * Math.cos(a))));
        return alpha << 24 | rgb;
    }

    static void planet(DrawContext c, int cx, int cy, int r, float t) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            double band = Math.sin(y * 0.6 + Math.sin(y * 0.25 + t * 0.4) * 2);
            c.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, band > 0.3 ? 0xFF8B5CF6 : band > -0.4 ? 0xFF6D28D9 : 0xFF4C1D95);
            c.fill(cx + x / 5, cy + y, cx + x + 1, cy + y + 1, 0x60000000);
            c.fill(cx + x * 3 / 5, cy + y, cx + x + 1, cy + y + 1, 0x70000000);
        }
        for (int i = 0; i < 90; i++) {
            double a = i * Math.PI / 45 + t * 0.25, sin = Math.sin(a);
            int x = (int) (Math.cos(a) * r * 1.8), y = (int) (sin * r * 0.4 + x * 0.14);
            if (sin < 0 && x * x + y * y < r * r) continue;
            c.fill(cx + x, cy + y, cx + x + 2, cy + y + 1, (i % 9 == 0 ? 0xFFFFFFFF : 0xC0D8B4FE));
        }
    }
}
