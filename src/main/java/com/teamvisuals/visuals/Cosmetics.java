package com.teamvisuals.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;


/**
 * Косметика на персонаже (F5): нимб, шарики, кольцо у ног, предмет на голову.
 * Всё выключено по умолчанию и не трогает старые функции.
 */
public class Cosmetics {

    public static final String[] HALO_STYLES = {"Ring", "Double", "Glow"};
    public static final String[] ORB_MODES = {"Ring", "Spiral"};
    public static final String[] RING_MODES = {"One", "Gradient", "Rainbow"};
    public static final String[] HEAD_TYPES = {"Crown", "Horns", "Cat Ears", "Bunny Ears", "Antenna"};

    // ---------------- на персонаже (F5) ----------------
    @SubscribeEvent
    public void onRenderPlayer(RenderPlayerEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = event.getEntityPlayer();
        if (p != mc.player || p.isInvisible() || p.isElytraFlying()) return;
        boolean lines = Settings.on("halo") || Settings.on("orbs") || Settings.on("auraRing");
        boolean solid = Settings.on("headItem");
        if (!lines && !solid) return;

        float partial = event.getPartialRenderTick();
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.getX(), event.getY(), event.getZ());
        mc.entityRenderer.disableLightmap();
        double time = (System.currentTimeMillis() % 1000000L) / 1000.0;
        if (solid) {
            Boxes.begin();
            float head = p.prevRotationYawHead + (p.rotationYawHead - p.prevRotationYawHead) * partial;
            if (Settings.on("headItem")) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.0, p.height, 0.0);
                GlStateManager.rotate(-head, 0.0f, 1.0f, 0.0f);
                headItem(time);
                GlStateManager.popMatrix();
            }
            Boxes.end();
        }
        if (lines) {
            Fx.begin();
            if (Settings.on("halo")) halo(p, time);
            if (Settings.on("orbs")) orbs(p, time);
            if (Settings.on("auraRing")) ring(time);
            Fx.end();
        }
        GlStateManager.enableLighting();
        mc.entityRenderer.enableLightmap();
        GlStateManager.popMatrix();
    }

    // Предмет на голове: начало координат в центре макушки, вперёд - ось Z
    private static void headItem(double time) {
        int type = Settings.get("headType"), c = Settings.color("headColor");
        float s = Settings.get("headSize") / 100.0f;
        GlStateManager.scale(s, s, s);
        if (type == 0) { // корона
            Boxes.box(0, 0.05, 0.25, 0.54, 0.10, 0.04, c, 1f);
            Boxes.box(0, 0.05, -0.25, 0.54, 0.10, 0.04, c, 1f);
            Boxes.box(0.25, 0.05, 0, 0.04, 0.10, 0.50, c, 1f);
            Boxes.box(-0.25, 0.05, 0, 0.04, 0.10, 0.50, c, 1f);
            double[][] spikes = {{0.25, 0.25}, {-0.25, 0.25}, {0.25, -0.25}, {-0.25, -0.25}, {0, 0.25}, {0, -0.25}};
            for (double[] k : spikes) Boxes.pyramid(k[0], 0.10, k[1], 0.08, 0.14, c, 1f);
            Boxes.box(0, 0.06, 0.275, 0.06, 0.06, 0.02, 0xFF3355, 1f);
        } else if (type == 1) { // рожки
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.17, 0.0, 0.05);
                GlStateManager.rotate(side * -18.0f, 0.0f, 0.0f, 1.0f);
                Boxes.box(0, 0.06, 0, 0.09, 0.12, 0.09, c, 1f);
                Boxes.pyramid(0, 0.12, 0, 0.09, 0.16, c, 1f);
                GlStateManager.popMatrix();
            }
        } else if (type == 2) { // кошачьи ушки
            for (int side = -1; side <= 1; side += 2) {
                Boxes.pyramid(side * 0.15, 0.0, 0.05, 0.15, 0.17, c, 1f);
                Boxes.pyramid(side * 0.15, 0.005, 0.07, 0.07, 0.10, 0xFFA0C0, 1f);
            }
        } else if (type == 3) { // ушки кролика
            double sway = Math.sin(time * 2.0) * 4.0;
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.1, 0.0, 0.0);
                GlStateManager.rotate((float) (side * (10.0 + sway)), 0.0f, 0.0f, -1.0f);
                Boxes.box(0, 0.16, 0, 0.08, 0.32, 0.05, c, 1f);
                Boxes.box(0, 0.16, 0.02, 0.04, 0.24, 0.02, 0xFFA0C0, 1f);
                GlStateManager.popMatrix();
            }
        } else { // антенна с лампочкой
            Boxes.box(0, 0.11, 0.05, 0.025, 0.22, 0.025, 0xBBBBBB, 1f);
            double glow = 0.5 + 0.5 * Math.sin(time * 5.0);
            Boxes.box(0, 0.25, 0.05, 0.12, 0.12, 0.12, c, (float) (0.25 + 0.2 * glow));
            Boxes.box(0, 0.25, 0.05, 0.07, 0.07, 0.07, c, 1f);
        }
    }

    private static void halo(EntityPlayer p, double time) {
        int style = Settings.get("haloStyle");
        double r = Settings.get("haloSize") / 100.0;
        double y = p.height + 0.1 + Settings.get("haloHeight") / 100.0 + Math.sin(time * 2.0) * 0.02;
        int color = Settings.color("haloColor");
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();

        if (style == 2) { // мягкое свечение вокруг кольца
            Fx.color(color, 0.3f);
            buf.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION);
            for (int i = 0; i <= 48; i++) {
                double a = Math.PI * 2 * i / 48;
                buf.pos(Math.cos(a) * r * 0.82, y, Math.sin(a) * r * 0.82).endVertex();
                buf.pos(Math.cos(a) * r * 1.18, y, Math.sin(a) * r * 1.18).endVertex();
            }
            t.draw();
        }
        GlStateManager.glLineWidth(Math.max(1, Settings.get("haloWidth")));
        Fx.color(color, 1.0f);
        circle(buf, t, r, y);
        if (style == 1) {
            Fx.color(color, 0.7f);
            circle(buf, t, r * 0.88, y + 0.07);
        }
    }

    private static void circle(BufferBuilder buf, Tessellator t, double r, double y) {
        buf.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            buf.pos(Math.cos(a) * r, y, Math.sin(a) * r).endVertex();
        }
        t.draw();
    }

    private static void orbs(EntityPlayer p, double time) {
        int count = Settings.get("orbsCount");
        double radius = Settings.get("orbsRadius") / 10.0;
        double size = Settings.get("orbsSize") * 0.012;
        double turn = time * Settings.get("orbsSpeed") * 1.2;
        boolean spiral = Settings.get("orbsMode") == 1;
        int color = Settings.color("orbsColor");
        for (int i = 0; i < count; i++) {
            double a = turn + i * Math.PI * 2 / count;
            double y = p.height * 0.55 + (spiral ? Math.sin(turn * 1.5 + i) * 0.5 : 0.0);
            double x = Math.cos(a) * radius, z = Math.sin(a) * radius;
            Fx.color(color, 0.25f);
            octahedron(x, y, z, size * 1.9);
            Fx.color(color, 0.9f);
            octahedron(x, y, z, size);
        }
    }

    private static void octahedron(double x, double y, double z, double s) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        for (int half = -1; half <= 1; half += 2) {
            buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
            buf.pos(x, y + half * s * 1.4, z).endVertex();
            buf.pos(x + s, y, z).endVertex();
            buf.pos(x, y, z + s).endVertex();
            buf.pos(x - s, y, z).endVertex();
            buf.pos(x, y, z - s).endVertex();
            buf.pos(x + s, y, z).endVertex();
            t.draw();
        }
    }

    private static void ring(double time) {
        int mode = Settings.get("ringMode");
        int first = Settings.color("ringColor"), second = Settings.color("ringColor2");
        double r = Settings.get("ringSize") / 10.0;
        int shift = (int) (time * Settings.get("ringSpeed") * 6);
        GlStateManager.glLineWidth(Math.max(1, Settings.get("ringWidth")));
        Tessellator t = Tessellator.getInstance();
        BufferBuilder buf = t.getBuffer();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        int segments = 72;
        for (int i = 0; i < segments; i++) {
            if ((i + shift) % 6 >= 4) continue; // пунктир, который бежит по кругу
            int c;
            if (mode == 0) c = first;
            else if (mode == 1) c = mix(first, second, Math.abs(i / (segments / 2.0) - 1.0));
            else c = java.awt.Color.HSBtoRGB((float) (i / (double) segments + time * 0.05), 0.85f, 1.0f) & 0xFFFFFF;
            float cr = Settings.red(c), cg = Settings.green(c), cb = Settings.blue(c);
            double a = Math.PI * 2 * i / segments, b = Math.PI * 2 * (i + 1) / segments;
            buf.pos(Math.cos(a) * r, 0.03, Math.sin(a) * r).color(cr, cg, cb, 0.95f).endVertex();
            buf.pos(Math.cos(b) * r, 0.03, Math.sin(b) * r).color(cr, cg, cb, 0.95f).endVertex();
        }
        t.draw();
    }

    private static int mix(int a, int b, double part) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * part);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * part);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * part);
        return (r << 16) | (g << 8) | bl;
    }
}
