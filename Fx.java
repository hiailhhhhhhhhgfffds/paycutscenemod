package paycut;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 12 effects in pairs (66) times 8 color styles = 528 mixes per tier before a repeat. */
final class Fx {
    private static final int COUNT = 12;
    private static final List<List<Integer>> BAGS = List.of(
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    private static int mix, tier;
    static int exit;
    private static final int[][] PAIRS = new int[66][];
    private static final int[][] COLORS = {
        {0xFFB300, 0xFFF3A0}, {0x35C8FF, 0xE5FBFF}, {0xFF2E9A, 0xFFC2E2}, {0x1FD675, 0xC8FFE0},
        {0xA23CFF, 0xF0D0FF}, {0xFF3B30, 0xFFB0A0}, {0xFFFFFF, 0x9FD8FF}, {0xFF7A00, 0x00E5FF}
    };
    static {
        int k = 0;
        for (int a = 0; a < COUNT; a++)
            for (int b = a + 1; b < COUNT; b++) PAIRS[k++] = new int[]{a, b};
    }

    static void pick(int newTier) {
        tier = newTier;
        var bag = BAGS.get(tier);
        if (bag.isEmpty()) {
            for (int k = 0; k < PAIRS.length * COLORS.length; k++) bag.add(k);
            Collections.shuffle(bag);
        }
        mix = bag.remove(bag.size() - 1);
        exit = new Random().nextInt(4);
    }

    static void draw(DrawContext ctx, float t, float fade, int w, int h) {
        for (int effect : PAIRS[mix / COLORS.length]) single(ctx, effect, t, fade, w, h);
        for (int effect : PAIRS[(mix / COLORS.length + 33) % PAIRS.length]) single(ctx, effect, t * 1.4f, fade * 0.8f, w, h);
    }

    private static void single(DrawContext ctx, int effect, float t, float fade, int w, int h) {
        int[] color = COLORS[mix % COLORS.length];
        float cx = w / 2f, cy = h / 2f;
        Random r = new Random(effect * 31L + 5);
        int n = 12 + tier * 5;
        for (int i = 0; i < n; i++) {
            float a = r.nextFloat(), b = r.nextFloat();
            float p = (a + t * (0.3f + b * 0.5f)) % 1; // looping progress, 0 to 1
            float ang = a * 6.283f;
            int c = Show.argb(fade, i % 2 == 0 ? color[0] : color[1]);
            switch (effect) {
                case 0 -> { // meteor shower
                    float x = b * w * 1.4f - p * w * 0.4f, y = p * h;
                    Big.poly(ctx, c, x, y, x + 30, y - 40, x + 6, y + 3);
                }
                case 1 -> { // lightning strikes
                    if ((int) (t * 6 + i) % 7 != 0) continue;
                    float x = a * w, y = 0;
                    while (y < h * 0.8f) {
                        float nx = x + (r.nextFloat() - 0.5f) * 40, ny = y + 20;
                        Big.poly(ctx, c, x - 2, y, x + 2, y, nx + 2, ny, nx - 2, ny);
                        x = nx;
                        y = ny;
                    }
                }
                case 2 -> { // shockwave rings
                    float q = (t * 0.6f + i / (float) n) % 1;
                    for (int k = 0; k < 48; k++)
                        dot(ctx, c, cx + (float) Math.cos(k * .1309f) * q * w * .7f, cy + (float) Math.sin(k * .1309f) * q * h * .7f, 2);
                }
                case 3 -> { // tornado
                    for (int k = 0; k < 6; k++) {
                        float q = (p + k / 6f) % 1;
                        dot(ctx, c, cx + (float) Math.cos(t * 5 + ang + k) * q * w * .4f, h - q * h, 2 + (int) (q * 4));
                    }
                }
                case 4 -> { // fireworks
                    float q = (t * 0.7f + a) % 1;
                    for (int k = 0; k < 16; k++)
                        dot(ctx, Show.argb(fade * (1 - q), i % 2 == 0 ? color[0] : color[1]),
                                a * w + (float) Math.cos(k * .3927f) * q * h * .25f,
                                b * h * .6f + (float) Math.sin(k * .3927f) * q * h * .25f + q * q * 30, 3);
                }
                case 5 -> { // money rain
                    var font = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
                    for (int k = 0; k < 5; k++)
                        if (fade > 0.05f)
                            ctx.drawText(font, "$", (int) (a * w), (int) ((p * h + k * 14) % h), c, true);
                }
                case 6 -> { // black hole swirl
                    float q = 1 - p, sw = ang + p * 8;
                    dot(ctx, c, cx + (float) Math.cos(sw) * q * w * .6f, cy + (float) Math.sin(sw) * q * h * .6f, 1 + (int) (q * 6));
                }
                case 7 -> { // sweeping lasers
                    float from = i % 2 == 0 ? 0 : w, to = cx + (float) Math.sin(t * 2 + ang) * cx;
                    Big.poly(ctx, Show.argb(fade * .45f, i % 2 == 0 ? color[0] : color[1]), from, h, to - 4, 0, to + 4, 0);
                }
                case 8 -> { // rising bubbles
                    float x = b * w + (float) Math.sin(t * 3 + ang) * 10, y = h - p * h, s = 4 + a * 8;
                    for (int k = 0; k < 10; k++)
                        dot(ctx, c, x + (float) Math.cos(k * .628f) * s, y + (float) Math.sin(k * .628f) * s, 1);
                }
                case 9 -> { // warp speed
                    for (int k = 0; k < 3; k++) {
                        float q = (p + k / 3f) % 1, d = q * q * w * .8f, x = cx + (float) Math.cos(ang) * d, y = cy + (float) Math.sin(ang) * d;
                        Big.poly(ctx, c, x, y, x + (float) Math.cos(ang) * q * 40, y + (float) Math.sin(ang) * q * 40, x + 2, y + 2);
                    }
                }
                case 10 -> { // orbiting gems
                    float sw = t * 2 + i * 6.283f / n, s = 5 + (float) Math.sin(sw) * 3;
                    float x = cx + (float) Math.cos(sw) * w * .42f, y = cy + (float) Math.sin(sw) * h * .3f;
                    Big.poly(ctx, c, x, y - s * 2, x + s, y, x, y + s * 2, x - s, y);
                }
                default -> { // wall of fire
                    float x = i * w / (float) (n - 1), top = h - h * (.12f + .18f * Math.abs((float) Math.sin(t * 7 + i * 1.7f)));
                    Big.poly(ctx, c, x - w / (float) n, h, x, top, x + w / (float) n, h);
                }
            }
        }
    }

    private static void dot(DrawContext ctx, int color, float x, float y, int s) {
        ctx.fill((int) x, (int) y, (int) x + s, (int) y + s, color);
    }
}
