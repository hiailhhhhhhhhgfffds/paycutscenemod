package paycut;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;

import java.util.Arrays;
import java.util.Random;

/** Scenes for 100M and up. */
final class Big {
    static int second = -1;

    static void render(DrawContext ctx, int scene, String name, String label, float t, float length, int w, int h) {
        var th = Show.theme;
        float out = Math.max(0, (t - (length - 1.2f)) / 1.2f); // 0 until the exit, then up to 1
        float fade = Math.min(1, t * 4) * (1 - out * out);
        float in = Math.min(1, t / 0.9f);
        float ease = 1 - (1 - in) * (1 - in) * (1 - in);
        var m = ctx.getMatrices();
        float cx = w / 2f, cy = h / 2f;

        ctx.fillGradient(0, 0, w, h, Show.argb(fade * 0.3f, th.dark()), Show.argb(fade * 0.1f, th.dark()));

        // Earthquake on impact, then a rumble
        float quake = t < 0.9f ? 0 : Math.max(2, (2 - t) * 18) * (1 - out);
        m.pushMatrix();
        m.translate((float) Math.sin(t * 71) * quake, (float) Math.cos(t * 93) * quake);

        if (second == 0) splash(ctx, t, ease, out, fade * 0.55f, w, h);
        if (second == 1) crystals(ctx, t, ease, out, fade * 0.55f, w, h);
        if (second == 2) titan(ctx, t, ease, out, fade * 0.55f, w, h);
        if (scene == 0) splash(ctx, t, ease, out, fade * 0.55f, w, h);
        if (scene == 1) crystals(ctx, t, ease, out, fade * 0.55f, w, h);
        if (scene == 2) titan(ctx, t, ease, out, fade * 0.55f, w, h);

        Fx.draw(ctx, t, fade * 0.6f, w, h);

        meteor(ctx, t, fade, w, h);

        // Head, framed by a spinning gem in the crystal scene
        var client = MinecraftClient.getInstance();
        float headY = h * 0.09f - (1 - ease) * h * 0.5f - out * h;
        if (scene == 1) {
            float r = h * 0.09f;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.7, b = a + Math.PI / 6;
                poly(ctx, Show.argb(fade * 0.85f, i % 3 == 0 ? th.light() : i % 3 == 1 ? th.main() : 0x8A5CFF),
                        cx, headY,
                        cx + (float) Math.cos(a) * r * 1.4f, headY + (float) Math.sin(a) * r,
                        cx + (float) Math.cos(b) * r * 1.4f, headY + (float) Math.sin(b) * r);
            }
        }
        var entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(name);
        if (entry != null && fade > 0.5f) {
            int size = (int) (h * 0.1f);
            PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), (int) cx - size / 2, (int) headY - size / 2, size);
        }

        // Amount: letters drop in one by one, then blow apart on the way out
        var font = client.textRenderer;
        float scale = Math.min(w * 0.4f / Math.max(1, font.getWidth(label)), h * 0.019f);
        float x = cx - font.getWidth(label) * scale / 2;
        for (int i = 0; i < label.length(); i++) {
            String c = label.substring(i, i + 1);
            float cw = font.getWidth(c) * scale;
            float drop = Math.max(0, Math.min(1, (t - 0.3f - i * 0.12f) * 4));
            if (drop > 0) {
                float side = i - (label.length() - 1) / 2f;
                m.pushMatrix();
                float px = x + cw / 2, py = h * 0.23f - (1 - drop) * h * 0.6f + (float) Math.sin(t * 4 + i) * 3;
                float turn = 0, grow = 1, o = out * out;
                switch (Fx.exit) {
                    case 0 -> { // blow apart
                        px += side * o * w * 0.4f;
                        py += (i % 2 == 0 ? -1 : 1) * o * h * 0.6f;
                        turn = side * out * 3;
                        grow = 1 + out;
                    }
                    case 1 -> { // zoom into the screen
                        px += side * o * w * 0.8f;
                        grow = 1 + o * 5;
                    }
                    case 2 -> { // drop off the bottom
                        py += Math.max(0, out * 1.5f - i * 0.08f) * h;
                        turn = side * out;
                    }
                    default -> { // vortex
                        px += (cx - px) * out;
                        turn = out * 12;
                        grow = 1 - out;
                    }
                }
                m.translate(px, py);
                m.rotate(turn);
                m.scale(scale * grow, scale * grow);
                Show.word(ctx, c, fade, 10);
                m.popMatrix();
            }
            x += cw;
        }

        m.pushMatrix();
        m.translate(cx + out * w, h * 0.35f);
        m.scale(w / 360f, w / 360f);
        if (t > 1) Show.word(ctx, name, fade, 3);
        m.popMatrix();

        // Exit burst of shards
        if (out > 0) {
            Random r = new Random(7);
            for (int i = 0; i < 60; i++) {
                float a = r.nextFloat() * 6.283f, d = out * w * (0.2f + r.nextFloat() * 0.7f), s = 3 + r.nextFloat() * 12;
                float px = cx + (float) Math.cos(a) * d, py = cy + (float) Math.sin(a) * d;
                poly(ctx, Show.argb((1 - out) * 1.5f, i % 2 == 0 ? th.light() : th.main()),
                        px, py - s, px + s * 0.6f, py, px - s * 0.4f, py + s * 0.7f);
            }
        }
        m.popMatrix();
        float flash = Math.max(1 - Math.abs(t - 0.9f) * 5, 1 - Math.abs(out - 0.1f) * 8);
        if (flash > 0) ctx.fill(0, 0, w, h, Show.argb(flash * 0.3f, 0xFFFFFF));
    }

    // A meteor slams into the middle, then throws out shockwaves and rubble
    private static void meteor(DrawContext ctx, float t, float fade, int w, int h) {
        var th = Show.theme;
        float cx = w / 2f, cy = h / 2f;
        if (t < 0.9f) {
            float p = t * t / 0.81f, x = w * (1.1f - 0.6f * p), y = h * (-0.2f + 0.7f * p), r = h * (0.04f + 0.12f * p);
            poly(ctx, Show.argb(0.8f, th.main()), x - r, y, x + r * 6, y - r * 5, x, y - r);
            ball(ctx, x, y, r * 1.3f, Show.argb(1, th.main()));
            ball(ctx, x, y, r * 0.7f, Show.argb(1, th.light()));
            return;
        }
        for (int i = 0; i < 4; i++) {
            float q = ((t - 0.9f) * 0.9f + i * 0.25f) % 1;
            for (int k = 0; k < 40; k++) {
                float a = k * 0.157f, b = a + 0.12f, inner = q * w * 0.7f, outer = inner + 10 * (1 - q);
                poly(ctx, Show.argb(fade * (1 - q), th.light()),
                        cx + (float) Math.cos(a) * inner, cy + (float) Math.sin(a) * inner * 0.5f,
                        cx + (float) Math.cos(a) * outer, cy + (float) Math.sin(a) * outer * 0.5f,
                        cx + (float) Math.cos(b) * outer, cy + (float) Math.sin(b) * outer * 0.5f,
                        cx + (float) Math.cos(b) * inner, cy + (float) Math.sin(b) * inner * 0.5f);
            }
        }
        Random r = new Random(19);
        float age = t - 0.9f;
        for (int i = 0; i < 40; i++) {
            float x = cx + (r.nextFloat() - 0.5f) * w * age, y = cy - r.nextFloat() * h * age + age * age * h * 0.4f;
            float s = 4 + r.nextFloat() * 10, a = age * 6 + i;
            float dx = (float) Math.cos(a) * s, dy = (float) Math.sin(a) * s;
            poly(ctx, Show.argb(fade, i % 2 == 0 ? th.main() : th.dark()), x + dx, y + dy, x - dy, y + dx, x - dx, y - dy, x + dy, y - dx);
        }
    }

    // Liquid gold crown with rippling spikes and flying drops
    private static void splash(DrawContext ctx, float t, float ease, float out, float fade, int w, int h) {
        var th = Show.theme;
        float base = h * (0.82f + out * 0.5f);
        for (int layer = 0; layer < 2; layer++) {
            int spikes = 9 + layer * 2;
            float step = w / (float) spikes;
            for (int i = -1; i <= spikes; i++) {
                float x = i * step + layer * step / 2;
                float tall = h * (0.16f + 0.1f * (float) Math.sin(t * 5 + i * 2 + layer)) * ease * (1 - layer * 0.3f);
                float y = base + layer * h * 0.07f;
                int color = Show.argb(fade, layer == 0 ? th.main() : (th.main() >> 1) & 0x7F7F7F);
                poly(ctx, color, x - step * 0.8f, y, x - step * 0.1f, y - tall, x + step * 0.1f, y - tall, x + step * 0.8f, y);
                poly(ctx, Show.argb(fade * 0.8f, th.light()), x - step * 0.3f, y, x - step * 0.05f, y - tall, x, y);
                ball(ctx, x, y - tall - 5 - Math.abs((float) Math.sin(t * 3 + i)) * h * 0.08f, 3 + layer * 2, color);
            }
            ctx.fill(0, (int) (base + layer * h * 0.07f), w, h, Show.argb(fade * 0.9f, layer == 0 ? th.main() : (th.main() >> 1) & 0x7F7F7F));
        }
    }

    // Tall ice crystals growing from the floor over a mirror grid
    private static void crystals(DrawContext ctx, float t, float ease, float out, float fade, int w, int h) {
        var th = Show.theme;
        Random r = new Random(3);
        for (int i = 0; i < 12; i++) {
            float x = (i < 6 ? r.nextFloat() * 0.28f : 0.72f + r.nextFloat() * 0.28f) * w;
            float wide = w * (0.025f + r.nextFloat() * 0.035f), tall = h * (0.3f + r.nextFloat() * 0.45f) * ease;
            float floor = h * 0.85f, top = floor - tall + out * h;
            poly(ctx, Show.argb(fade * 0.7f, th.main()), x - wide, floor, x - wide, top + wide, x, top, x, floor);
            poly(ctx, Show.argb(fade * 0.45f, th.light()), x, floor, x, top, x + wide, top + wide, x + wide, floor);
        }
        for (int i = 0; i < 9; i++) {
            float p = (i / 9f + t * 0.15f) % 1;
            int y = (int) (h * 0.85f + p * p * h * 0.15f);
            ctx.fill(0, y, w, y + 1, Show.argb(fade * p, th.light()));
        }
    }

    // Blocky molten golem that rises on the left and punches
    private static void titan(DrawContext ctx, float t, float ease, float out, float fade, int w, int h) {
        var th = Show.theme;
        float u = h / 20f;
        float x = w * 0.14f - out * w * 0.5f, y = h * 0.3f + (1 - ease) * h;
        float punch = (float) Math.pow(Math.max(0, Math.sin(t * 3)), 6) * u * 5;
        block(ctx, x - 3 * u, y, 6 * u, 5 * u, fade);             // head
        block(ctx, x - 4 * u, y + 5.3f * u, 8 * u, 8 * u, fade);  // body
        block(ctx, x + 3 * u + punch, y + 6 * u, 4 * u, 4 * u, fade); // fist
        int glow = Show.argb(fade, th.light());
        ctx.fill((int) (x - 2 * u), (int) (y + 2 * u), (int) (x - .5f * u), (int) (y + 3 * u), glow);
        ctx.fill((int) (x + .5f * u), (int) (y + 2 * u), (int) (x + 2 * u), (int) (y + 3 * u), glow);
        // Lava cracks across the floor and sparks
        Random r = new Random((long) (t * 8));
        for (int i = 0; i < 6; i++) {
            float px = x, py = h * 0.88f;
            for (int j = 0; j < 8; j++) {
                float nx = px + w * 0.07f * ease, ny = py + (r.nextFloat() - 0.5f) * u * 3 + (i - 2.5f) * u * 0.4f;
                poly(ctx, Show.argb(fade, j % 2 == 0 ? th.main() : th.light()), px, py, nx, ny, nx, ny + 3, px, py + 3);
                px = nx;
                py = ny;
            }
        }
        Random s = new Random(11);
        for (int i = 0; i < 120; i++) {
            float sx = (s.nextFloat() * w + t * (80 + s.nextFloat() * 200)) % w;
            float sy = ((s.nextFloat() * h - t * 60) % h + h) % h;
            poly(ctx, Show.argb(fade, i % 2 == 0 ? th.main() : th.light()), sx, sy, sx + 9, sy - 5, sx + 9, sy - 3);
        }
    }

    private static void block(DrawContext ctx, float x, float y, float wide, float tall, float fade) {
        float d = wide * 0.18f;
        poly(ctx, Show.argb(fade, 0xFFF6E8), x, y, x + d, y - d, x + wide + d, y - d, x + wide, y);
        poly(ctx, Show.argb(fade, 0x8C8078), x + wide, y, x + wide + d, y - d, x + wide + d, y + tall - d, x + wide, y + tall);
        poly(ctx, Show.argb(fade, 0xD8D0C8), x, y, x + wide, y, x + wide, y + tall, x, y + tall);
        int crack = Show.argb(fade, Show.theme.main());
        poly(ctx, crack, x, y + tall * .3f, x + wide * .5f, y + tall * .6f, x + wide * .5f, y + tall * .66f, x, y + tall * .36f);
        poly(ctx, crack, x + wide * .5f, y + tall * .6f, x + wide, y + tall * .45f, x + wide, y + tall * .51f, x + wide * .5f, y + tall * .66f);
    }

    private static void ball(DrawContext ctx, float x, float y, float r, int color) {
        poly(ctx, color, x, y - r * 1.5f, x + r, y, x, y + r, x - r, y);
    }

    // Fills any polygon (points as x, y pairs) with horizontal strips
    static void poly(DrawContext ctx, int color, float... p) {
        float top = p[1], bottom = p[1];
        for (int i = 3; i < p.length; i += 2) {
            top = Math.min(top, p[i]);
            bottom = Math.max(bottom, p[i]);
        }
        top = Math.max(top, 0);
        bottom = Math.min(bottom, ctx.getScaledWindowHeight());
        float[] xs = new float[p.length / 2];
        int step = bottom - top > 24 ? 2 : 1;
        for (int y = (int) top; y < bottom; y += step) {
            int n = 0;
            for (int i = 0; i < p.length; i += 2) {
                float x1 = p[i], y1 = p[i + 1], x2 = p[(i + 2) % p.length], y2 = p[(i + 3) % p.length];
                float mid = y + step * 0.5f;
                if ((y1 <= mid) != (y2 <= mid)) xs[n++] = x1 + (mid - y1) / (y2 - y1) * (x2 - x1);
            }
            Arrays.sort(xs, 0, n);
            for (int i = 0; i + 1 < n; i += 2) ctx.fill(Math.round(xs[i]), y, Math.round(xs[i + 1]), y + step, color);
        }
    }
}
