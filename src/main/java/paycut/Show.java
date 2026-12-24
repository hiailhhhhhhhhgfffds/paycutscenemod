package paycut;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayDeque;
import java.util.Random;

final class Show {
    private record Pay(String name, double value, String label) {}
    record Theme(String title, int dark, int main, int light) {}

    // Two themes per tier: 10M, 100M, 500M, 1B+
    private static final Theme[][] THEMES = {
        {new Theme("GOLD RUSH", 0x4A2A00, 0xFFB300, 0xFFF3A0), new Theme("EMERALD STORM", 0x003B1F, 0x1FD675, 0xC8FFE0)},
        {new Theme("MIDAS TOUCH", 0x5A3000, 0xFFC400, 0xFFFFD0), new Theme("DIAMOND SHATTER", 0x06264A, 0x35C8FF, 0xE5FBFF)},
        {new Theme("THE TITAN PAYS", 0x3A0600, 0xFF5A00, 0xFFE070), new Theme("VOID RIFT", 0x1B0036, 0xA23CFF, 0xF0D0FF)},
        {new Theme("SUPERNOVA", 0x30002A, 0xFF2E9A, 0xFFF0B0), new Theme("BILLIONAIRE", 0x001A33, 0x66E0FF, 0xFFFFFF)}
    };
    private static final ArrayDeque<Pay> QUEUE = new ArrayDeque<>();
    private static final Random RNG = new Random();
    private static Pay pay;
    static Theme theme;
    private static int scene;
    private static long start;
    private static int tier, entrance, particles, lastCombo = -1;

    static void add(String name, double value, String label) {
        if (value >= 10e6) QUEUE.add(new Pay(name, value, label));
    }

    private static void next() {
        pay = QUEUE.poll();
        if (pay == null) return;
        tier = pay.value >= 1e9 ? 3 : pay.value >= 500e6 ? 2 : pay.value >= 100e6 ? 1 : 0;
        int t, combo;
        do {
            t = RNG.nextInt(2);
            entrance = RNG.nextInt(3);
            particles = RNG.nextInt(3);
            combo = tier * 100 + t * 50 + entrance * 5 + particles;
        } while (combo == lastCombo);
        lastCombo = combo;
        theme = THEMES[tier][t];
        if (pay.value > 200e6) { // 0 = gold splash, 1 = crystal, 2 = titan
            scene = tier == 1 ? RNG.nextInt(3) : tier == 2 ? (RNG.nextBoolean() ? 0 : 2) : 1 + RNG.nextInt(2);
            Big.second = tier < 2 ? -1 : (scene + 1 + RNG.nextInt(2)) % 3; // two scenes at once from 500M
            theme = scene == 0 ? THEMES[1][0] : scene == 1 ? THEMES[1][1] : THEMES[2][0];
        }
        Fx.pick(tier);
        start = System.currentTimeMillis();
        var p = MinecraftClient.getInstance().player;
        if (p == null) return;
        p.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        if (tier >= 1) p.playSound(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1f, 0.8f);
        if (tier >= 2) p.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.2f);
    }

    static int argb(float a, int rgb) {
        return ((int) (Math.max(0, Math.min(1, a)) * 255) << 24) | rgb;
    }

    static void render(DrawContext ctx) {
        if (pay == null) next();
        if (pay == null) return;
        float length = new float[]{3, 5, 7, 10}[tier];
        float t = (System.currentTimeMillis() - start) / 1000f;
        if (t > length) { pay = null; return; }

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (pay.value > 200e6) {
            Big.render(ctx, scene, pay.name, pay.label, t, length, w, h);
            return;
        }
        float fade = Math.min(1, Math.min(t * 4, (length - t) * 2));
        float in = Math.min(1, t / 0.6f);
        float ease = 1 + 2.7f * (float) Math.pow(in - 1, 3) + 1.7f * (float) Math.pow(in - 1, 2); // overshoot
        var m = ctx.getMatrices();

        // See-through tint, darker top and bottom so the middle stays clear enough to see
        ctx.fill(0, 0, w, h, argb(fade * 0.25f, theme.dark));
        ctx.fillGradient(0, 0, w, h / 2, argb(fade * 0.85f, theme.dark), argb(0, theme.dark));
        ctx.fillGradient(0, h / 2, w, h, argb(0, theme.dark), argb(fade * 0.9f, theme.main));

        // Spinning light rays
        int rays = 10 + tier * 6;
        for (int i = 0; i < rays; i++) {
            m.pushMatrix();
            m.translate(w / 2f, h / 2f);
            m.rotate((float) (i * Math.PI * 2 / rays) + t * 0.4f);
            for (int s = 0; s < 6; s++)
                ctx.fill(30 + s * w / 12, -1 - s * 2, 30 + (s + 1) * w / 12, 1 + s * 2, argb(fade * (0.22f - s * 0.03f), theme.light));
            m.popMatrix();
        }

        // Particles: falling coins, rising embers, or a burst
        Random r = new Random(start);
        for (int i = 0; i < 70 + tier * 80; i++) {
            float x = r.nextFloat() * w, y = r.nextFloat() * h, speed = 30 + r.nextFloat() * 120;
            int size = 1 + r.nextInt(3 + tier);
            if (particles == 0) y = (y + t * speed) % h;
            else if (particles == 1) { y = ((y - t * speed) % h + h) % h; x += (float) Math.sin(t * 3 + i) * 8; }
            else {
                float angle = r.nextFloat() * 6.283f, d = (t * speed * 2) % (w * 0.7f);
                x = w / 2f + (float) Math.cos(angle) * d;
                y = h / 2f + (float) Math.sin(angle) * d;
            }
            ctx.fill((int) x, (int) y, (int) x + size, (int) y + size, argb(fade, i % 3 == 0 ? theme.light : theme.main));
        }

        // Screen shake on impact
        float shake = t > 0.5f && t < 1.3f ? (1.3f - t) * (3 + tier * 4) : 0;
        m.pushMatrix();
        m.translate((RNG.nextFloat() - 0.5f) * shake, (RNG.nextFloat() - 0.5f) * shake);

        // Head
        var client = MinecraftClient.getInstance();
        var entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(pay.name);
        if (entry != null && fade > 0.5f) {
            int size = (int) (h * 0.16f * ease);
            int x = (w - size) / 2, y = (int) (h * 0.14f + Math.sin(t * 3) * 3);
            ctx.fill(x - 3, y - 3, x + size + 3, y + size + 3, argb(fade, theme.light));
            PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), x, y, size);
        }

        // Giant amount: slam in, fly up from below, or spin in
        float scale = Math.min(w * 0.6f / Math.max(1, client.textRenderer.getWidth(pay.label)), h * 0.035f);
        float y = h * 0.47f;
        m.pushMatrix();
        if (entrance == 1) m.translate(w / 2f, y + (1 - ease) * h);
        else m.translate(w / 2f, y);
        if (entrance == 2) m.rotate((1 - in) * 6.283f);
        float zoom = entrance == 0 ? 1 + (1 - ease) * 4 : Math.max(0.05f, ease);
        float pulse = 1 + 0.03f * (float) Math.sin(t * 8);
        m.scale(scale * zoom * pulse, scale * zoom * pulse);
        word(ctx, pay.label, fade, 8);
        m.popMatrix();

        line(ctx, pay.name, w / 2f, h * 0.67f + (1 - ease) * 80, w / 250f, fade);
        line(ctx, theme.title, w / 2f, h * 0.77f, w / 500f, fade);
        m.popMatrix();

        // White impact flash
        if (t > 0.5f && t < 0.9f) ctx.fill(0, 0, w, h, argb((0.9f - t) * 1.5f, 0xFFFFFF));
    }

    private static void line(DrawContext ctx, String s, float x, float y, float scale, float fade) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        word(ctx, s, fade, 3);
        m.popMatrix();
    }

    // Fake 3D: stacked dark copies, a glowing outline, then the bright face
    static void word(DrawContext ctx, String s, float fade, int depth) {
        if (fade < 0.05f) return; // Minecraft draws near-zero alpha text as solid
        var font = MinecraftClient.getInstance().textRenderer;
        var m = ctx.getMatrices();
        int x = -font.getWidth(s) / 2, y = -4;
        for (int i = depth; i > 0; i--) {
            m.pushMatrix();
            m.translate(i * 0.18f, i * 0.25f);
            ctx.drawText(font, s, x, y, argb(fade, theme.dark), false);
            m.popMatrix();
        }
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                m.pushMatrix();
                m.translate(dx * 0.6f, dy * 0.6f);
                ctx.drawText(font, s, x, y, argb(fade, theme.main), false);
                m.popMatrix();
            }
        ctx.drawText(font, s, x, y, argb(fade, theme.light), false);
    }
}
