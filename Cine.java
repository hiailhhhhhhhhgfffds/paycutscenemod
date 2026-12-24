package paycut;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Cinematic scenes for 100M and up. Art is pre-made, so it is cheap to draw. */
final class Cine {
    private static final String AM = "0123456789$.,KMBT", NM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_.";
    private static final int[] ADV = {138, 138, 138, 138, 138, 138, 138, 138, 138, 138, 138, 78, 78, 153, 195, 150, 135};
    private static final int[] NADV = {70, 69, 66, 75, 62, 62, 74, 75, 34, 34, 70, 58, 89, 75, 76, 66, 76, 69, 65, 62, 73, 70, 99, 69, 65, 65, 61, 65, 54, 65, 61, 40, 65, 64, 32, 32, 60, 32, 93, 64, 62, 65, 65, 45, 54, 44, 64, 59, 83, 58, 59, 53, 63, 63, 63, 63, 63, 63, 63, 63, 63, 63, 46, 35};
    private static final String[] THEMES = {"ice", "gold", "diamond", "titan"};
    private static int theme = -1;

    static void pick(double value) {
        int first = value >= 500e6 ? 2 : 0;
        theme = theme == first ? first + 1 : theme == first + 1 ? first : first + new Random().nextInt(2);
    }

    // Draws part of a texture, centred on (cx, cy)
    private static void tex(DrawContext ctx, String name, int u, int v, int rw, int rh, int tw, int th,
                            float cx, float cy, float w, float h, float turn, float alpha) {
        if (alpha <= 0.02f) return;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx, cy);
        m.rotate(turn);
        m.scale(w / rw, h / rh);
        m.translate(-rw / 2f, -rh / 2f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("paycutscene", "textures/cine/" + name + ".png"),
                0, 0, u, v, rw, rh, tw, th, ((int) (Math.min(1, alpha) * 255) << 24) | 0xFFFFFF);
        m.popMatrix();
    }

    private static void image(DrawContext ctx, String name, int tw, int th, float cx, float cy, float w, float h, float turn, float alpha) {
        tex(ctx, name, 0, 0, tw, th, tw, th, cx, cy, w, h, turn, alpha);
    }

    static void render(DrawContext ctx, String player, String label, float t, float length, int w, int h) {
        String n = THEMES[theme];
        float cx = w / 2f, cy = h / 2f;
        float out = Math.max(0, Math.min(1, (t - (length - 1.1f)) / 1.1f));
        float fade = Math.min(1, t * 3) * (1 - out * out);
        float in = Math.max(0, Math.min(1, (t - 0.5f) / 0.7f));
        float ease = 1 + 2.7f * (float) Math.pow(in - 1, 3) + 1.7f * (float) Math.pow(in - 1, 2);
        float shake = t > 0.9f && t < 1.6f ? (1.6f - t) * h * 0.03f : 0;
        float sx = (float) Math.sin(t * 80) * shake;
        float zoom = 1.04f + 0.03f * (float) Math.sin(t * 0.8f);

        image(ctx, "bg_" + n, 480, 270, cx + sx, cy, w * zoom, h * zoom, 0, fade);
        image(ctx, "rays", 384, 384, theme == 3 ? w * 0.54f : cx, h * 0.55f, h * 1.3f * in, h * 1.3f * in, t * 0.35f, fade * 0.22f);

        float bobY = (float) Math.sin(t * 2.5f) * 3;
        if (theme == 0) for (int side = -1; side <= 1; side += 2)
            image(ctx, "crystals", 480, 360, cx + side * w * 0.39f, h * 0.72f + (1 - ease) * h * 0.5f + out * h * 0.5f,
                    h * 0.8f, h * 0.6f, side * 0.12f, fade);
        if (theme == 2) image(ctx, "crown", 384, 300, cx, h * 0.11f + bobY - (1 - ease) * h * 0.5f - out * h * 0.5f,
                h * 0.34f, h * 0.265f, (float) Math.sin(t * 1.3f) * 0.05f, fade);
        if (theme == 3) image(ctx, "meteor", 384, 384, w * 0.15f - (1 - in) * w * 0.4f - out * w * 0.5f,
                h * 0.45f - (1 - in) * h * 0.7f + bobY, h * 0.6f, h * 0.6f, t * 0.25f, fade);

        var client = MinecraftClient.getInstance();
        var entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(player);
        if (entry != null && in > 0 && out < 0.3f) {
            int size = (int) (h * (0.14f));
            float headY = h * (theme == 2 ? 0.27f : 0.19f) + (float) Math.sin(t * 2.5f) * 3;
            PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), (int) cx - size / 2, (int) headY - size / 2, size);
        }

        if (theme == 1) image(ctx, "coins", 960, 320, cx, h * 0.84f + (1 - ease) * h * 0.4f + out * h * 0.4f,
                w * 1.04f, w * 0.347f, 0, fade * 0.95f);
        // 3D amount: slams in letter by letter, scatters on exit
        float tx = theme == 3 ? w * 0.54f : cx;
        int total = 0;
        for (char c : label.toCharArray()) if (AM.indexOf(c) >= 0) total += ADV[AM.indexOf(c)];
        float s = Math.min(h * 0.43f / 256, w * 0.66f / Math.max(1, total));
        float x = tx - total * s / 2;
        int k = 0;
        for (char c : label.toCharArray()) {
            int i = AM.indexOf(c);
            if (i < 0) continue;
            float p = Math.max(0, Math.min(1, (t - 0.6f - k * 0.08f) * 4));
            float grow = (1 + (1 - p) * 3) * (1 + 0.025f * (float) Math.sin(t * 5 + k));
            float side = x + ADV[i] * s / 2 - tx;
            if (p > 0) tex(ctx, "amount_" + n, i * 200, 0, 200, 256, 200 * AM.length(), 256,
                    x + ADV[i] * s / 2 + side * out * 3 + sx, h * 0.55f + (k % 2 == 0 ? -1 : 1) * out * out * h * 0.5f,
                    200 * s * grow, 256 * s * grow, side * out * 0.01f, p * (1 - out));
            x += ADV[i] * s;
            k++;
        }

        int nameWidth = 0;
        for (char c : player.toCharArray()) if (NM.indexOf(c) >= 0) nameWidth += NADV[NM.indexOf(c)];
        float ns = Math.min(h * 0.17f / 128, w * 0.6f / Math.max(1, nameWidth));
        float nx = tx - nameWidth * ns / 2 - (1 - ease) * w;
        for (char c : player.toCharArray()) {
            int i = NM.indexOf(c);
            if (i < 0) continue;
            tex(ctx, "name", i % 16 * 96, i / 16 * 128, 96, 128, 1536, 512,
                    nx + NADV[i] * ns / 2, h * 0.775f, 96 * ns, 128 * ns, 0, fade * in);
            nx += NADV[i] * ns;
        }
        image(ctx, "title_" + n, 640, 96, tx + (1 - ease) * w, h * 0.885f, h * 0.8f, h * 0.12f, 0, fade * in);

        // Twinkles around the edges and across the amount
        Random stars = new Random(9);
        for (int i = 0; i < 7; i++) {
            float px = stars.nextFloat() * w, py = h * (0.1f + stars.nextFloat() * 0.75f);
            float pulse = (float) Math.pow(Math.max(0, Math.sin(t * 4 + i * 1.9f)), 6);
            image(ctx, "spark", 64, 64, px, py, h * 0.05f * pulse, h * 0.05f * pulse, t, fade * pulse);
        }

        // Opening lightning burst, then glass shards on the way out
        if (t < 1) image(ctx, "bolt", 384, 384, cx, cy, h * (0.4f + t * 2), h * (0.4f + t * 2), t * 0.3f, 1 - t);
        if (out > 0) {
            Random r = new Random(3);
            for (int i = 0; i < 28; i++) {
                float a = r.nextFloat() * 6.283f, d = (0.1f + out * (0.3f + r.nextFloat() * 0.6f)) * w;
                float size = h * (0.05f + r.nextFloat() * 0.2f);
                image(ctx, "shard", 128, 128, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d * 0.7f,
                        size, size, a + out * 5, Math.min(1, out * 4) * (1 - out * out));
            }
        }
    }
}
