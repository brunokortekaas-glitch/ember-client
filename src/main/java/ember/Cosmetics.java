package ember;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

// Real 3D cosmetics drawn on your own player model. Sizes are skin pixels, y points down, +z is your back.
public class Cosmetics extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("ember", "textures/white.png");
    private static final int GLOW = 0xF000F0;
    private MatrixStack m;
    private OrderedRenderCommandQueue q;
    private int light;

    public Cosmetics(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) { super(context); }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int lightLevel, PlayerEntityRenderState s, float yaw, float pitch) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || s.id != mc.player.getId() || s.invisible) return;
        m = matrices; q = queue; light = lightLevel;
        float t = (System.currentTimeMillis() % 1000000) / 1000f;
        var model = getContextModel();
        model.setAngles(s);
        if (Ember.Mod.HALO.on) { m.push(); model.head.applyTransform(m); hat(t, Ember.COLORS[Ember.Mod.HALO.color]); m.pop(); }
        m.push();
        model.body.applyTransform(m);
        if (Ember.Mod.WINGS.on) wings(t, Ember.COLORS[Ember.Mod.WINGS.color]);
        if (Ember.Mod.CAPE.on) cape(t, (float) Math.min(1, mc.player.getVelocity().horizontalLength() * 4), Ember.COLORS[Ember.Mod.CAPE.color]);
        m.pop();
        if (Ember.Mod.PET.on) pet(t, Ember.COLORS[Ember.Mod.PET.color]);
    }

    private void hat(float t, int c) {
        box(light, 0xFF09090D, -7, -9.4f, -7, 14, 1, 14);
        box(GLOW, c, -7.2f, -9.1f, -7.2f, 14.4f, 0.3f, 14.4f);
        box(light, c, -4.8f, -10.8f, -4.8f, 9.6f, 1.4f, 9.6f);
        box(light, 0xFFE8C766, -1.2f, -10.9f, -5.1f, 2.4f, 1.6f, 0.4f);
        for (int i = 0; i < 6; i++) {
            float h = 4.4f - i * 0.7f;
            box(light, i % 2 == 0 ? 0xFF101016 : 0xFF17161F, -h, -12.8f - i * 2, -h + i * i * 0.18f, h * 2, 2, h * 2);
        }
        box(GLOW, 0xFFFFFFFF, -2.5f, -13, -4.6f, 0.8f, 0.8f, 0.3f);
        box(GLOW, c, 1.5f, -15.5f, -4f, 0.7f, 0.7f, 0.3f);
        m.push();
        m.translate(0f, -24f / 16, 4.5f / 16);
        m.multiply(RotationAxis.POSITIVE_Y.rotation(t * 2));
        box(GLOW, 0xFFFFE9A0, -1.8f, -0.4f, -0.4f, 3.6f, 0.8f, 0.8f);
        box(GLOW, 0xFFFFE9A0, -0.4f, -1.8f, -0.4f, 0.8f, 3.6f, 0.8f);
        m.pop();
    }

    private void wings(float t, int c) {
        for (int side = -1; side <= 1; side += 2) {
            m.push();
            m.translate(side * 1.5f / 16, 2f / 16, 2.8f / 16);
            m.multiply(RotationAxis.POSITIVE_Y.rotation(-side * (0.45f + (float) Math.sin(t * 2.6f) * 0.3f)));
            for (int i = 0; i < 11; i++) {
                float x = side > 0 ? i * 1.7f : -i * 1.7f - 1.8f;
                float y = i < 6 ? -i * 1.5f : -7.5f + (i - 6) * 1.2f;
                float len = 5 + (float) Math.sin(i * 0.33f) * 9;
                box(light, 0xFF050507, x, y, 0, 1.8f, 1.7f, 1.2f);
                box(light, i % 2 == 0 ? 0xFF121118 : 0xFF1A1824, x, y + 1.7f, 0.3f, 1.6f, len * 0.6f, 0.5f);
                box(light, 0xFF241A38, x + 0.2f, y + 1.7f + len * 0.6f, 0.35f, 1.3f, len * 0.3f, 0.4f);
                box(GLOW, c, x + 0.4f, y + 1.7f + len * 0.9f, 0.4f, 0.9f, 0.6f + len * 0.1f, 0.3f);
            }
            m.pop();
        }
    }

    private void cape(float t, float move, int c) {
        float emblem = 0;
        for (int i = 0; i < 8; i++) {
            float z = 2.3f + i * (0.15f + move * 0.45f) + (float) Math.sin(t * 3 - i * 0.7f) * i * 0.07f, y = i * 2.4f;
            box(light, 0xFF050507, -5, y, z, 10, 2.5f, 0.5f);
            box(GLOW, c, -5.2f, y, z, 0.5f, 2.5f, 0.6f);
            box(GLOW, c, 4.7f, y, z, 0.5f, 2.5f, 0.6f);
            if (i == 3) emblem = z + 0.55f;
        }
        box(GLOW, c, -1.5f, 6.5f, emblem, 3, 4, 0.2f);
        box(GLOW, c, -2, 7, emblem, 4, 3, 0.2f);
        box(GLOW, 0xFFFFFFFF, -3.5f, 8.3f, emblem + 0.1f, 7, 0.5f, 0.2f);
        box(GLOW, 0xFFFFFFFF, 2, 3, emblem, 0.6f, 0.6f, 0.2f);
        box(GLOW, 0xFFD8B4FE, -3, 14, emblem + 0.2f, 0.5f, 0.5f, 0.2f);
    }

    private void pet(float t, int c) {
        m.push();
        m.translate((float) Math.cos(t) * 0.95f, (-4 + (float) Math.sin(t * 2) * 1.5f) / 16, (float) Math.sin(t) * 0.95f);
        for (int i = -3; i < 3; i++) {
            float h = (float) Math.sqrt(9.5f - (i + 0.5f) * (i + 0.5f));
            box(light, i % 2 == 0 ? c : 0xFF1C1030, -h, i, -h, h * 2, 1, h * 2);
        }
        float eye = t % 4 < 0.15f ? 0.2f : 1.3f;
        box(GLOW, 0xFFFFFFFF, -1.7f, -1.2f, -3.3f, 1, eye, 0.3f);
        box(GLOW, 0xFFFFFFFF, 0.7f, -1.2f, -3.3f, 1, eye, 0.3f);
        for (int i = 0; i < 20; i++) {
            m.push();
            m.multiply(RotationAxis.POSITIVE_Z.rotation(0.3f));
            m.multiply(RotationAxis.POSITIVE_Y.rotation(t + i * 0.314f));
            box(GLOW, i % 5 == 0 ? 0xFFFFFFFF : 0xFFB98CFF, 4.6f, -0.2f, -0.7f, 0.6f, 0.4f, 1.4f);
            m.pop();
        }
        m.pop();
    }

    private void box(int lit, int color, float x, float y, float z, float w, float h, float d) {
        float a = x / 16, b = y / 16, c = z / 16, e = (x + w) / 16, f = (y + h) / 16, g = (z + d) / 16;
        q.submitCustom(m, RenderLayers.entityCutoutNoCull(WHITE), (entry, vc) -> {
            face(entry, vc, color, lit, 0, -1, 0, a, b, c, e, b, c, e, b, g, a, b, g);
            face(entry, vc, color, lit, 0, 1, 0, a, f, g, e, f, g, e, f, c, a, f, c);
            face(entry, vc, color, lit, 0, 0, -1, a, b, c, a, f, c, e, f, c, e, b, c);
            face(entry, vc, color, lit, 0, 0, 1, e, b, g, e, f, g, a, f, g, a, b, g);
            face(entry, vc, color, lit, -1, 0, 0, a, b, g, a, f, g, a, f, c, a, b, c);
            face(entry, vc, color, lit, 1, 0, 0, e, b, c, e, f, c, e, f, g, e, b, g);
        });
    }

    private static void face(MatrixStack.Entry e, VertexConsumer vc, int color, int lit, float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 12; i += 3)
            vc.vertex(e, p[i], p[i + 1], p[i + 2]).color(color).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(lit).normal(e, nx, ny, nz);
    }
}
