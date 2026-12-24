package paycut;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Pixel art worlds (over 200M) and the 60 second story (10B and up). */
final class World {
    private static final String[] NAMES = {"ice", "diamond", "emerald", "gold", "lava", "nether", "christmas", "space"};
    private static final int[] COLORS = {0xF0FAFF, 0x9FF8FF, 0x8CFFB8, 0xFFE070, 0xFFA020, 0xC070FF, 0xFFFFFF, 0xB0C8FF};
    private static final String[] TOP = {"snow", "diamond_ore", "moss_block", "gold_block", "lava_still", "crimson_nylium", "snow", "end_stone"};
    private static final String[] UNDER = {"packed_ice", "deepslate", "stone", "raw_gold_block", "blackstone", "netherrack", "spruce_planks", "obsidian"};
    private static final String[] ACCENT = {"blue_ice", "diamond_block", "emerald_block", "gold_ore", "shroomlight", "obsidian", "red_wool", "purpur_block"};
    private static final Item[] ITEMS = {Items.SNOWBALL, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.LAVA_BUCKET,
            Items.BLAZE_ROD, Items.NETHER_STAR, Items.ENDER_PEARL};
    private static final String[] CAPTIONS = {"A hero sets out...", "Through the emerald wilds", "Deep in the mines",
            "Into the nether", "The Void King awaits", "VICTORY!"};
    private static final int[] CHAPTERS = {6, 2, 1, 5, 7, 3};
    static int world = -1; // -1 = use the splash, crystal and titan scenes
    private static int last = -2;

    static void pick(double value) {
        boolean space = value >= 350e6 && value <= 600e6;
        Random r = new Random();
        do world = r.nextInt(space ? 9 : 8) - 1; while (world == last);
        last = world;
    }

    private static void text(DrawContext ctx, String s, float x, float y, float scale, float fade) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        Show.word(ctx, s, fade, 5);
        m.popMatrix();
    }

    // Draws one real block face from the game's (or your resource pack's) textures
    private static void block(DrawContext ctx, String name, float x, float y, float size, float alpha, int tint) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(size / 16f, size / 16f);
        int texHeight = name.equals("lava_still") ? 320 : 16; // lava is an animation strip
        float v = texHeight == 16 ? 0 : (System.currentTimeMillis() / 150 % 20) * 16;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla("textures/block/" + name + ".png"),
                0, 0, 0, v, 16, 16, 16, texHeight, ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | tint);
        m.popMatrix();
    }

    private static void item(DrawContext ctx, Item item, float x, float y, float scale) {
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        ctx.drawItem(new ItemStack(item), -8, -8);
        m.popMatrix();
    }

    private static void background(DrawContext ctx, int i, float t, float fade, int w, int h) {
        float size = h / 12f;
        float rise = (1 - Math.min(1, t)) * h * 0.5f;
        int columns = (int) (w / size) + 1;
        ctx.fillGradient(0, 0, w, h / 3, Show.argb(fade * 0.3f, COLORS[i]), Show.argb(0, COLORS[i]));

        // Floor, with the bottom layer under the surface
        for (int x = 0; x < columns; x++) {
            block(ctx, TOP[i], x * size, h - size * 2 + rise, size, fade * 0.7f, 0xFFFFFF);
            block(ctx, UNDER[i], x * size, h - size + rise, size, fade * 0.8f, 0xFFFFFF);
        }
        // Stepped towers on both sides, middle stays clear
        int[] heights = {7, 5, 3, 1};
        for (int c = 0; c < heights.length; c++)
            for (int y = 0; y < heights[c]; y++) {
                String name = y == heights[c] - 1 ? TOP[i] : (y + c) % 3 == 0 ? ACCENT[i] : UNDER[i];
                if (name.equals("lava_still")) name = ACCENT[i];
                float yy = h - size * (3 + y) + rise * (1 + c);
                block(ctx, name, c * size, yy, size, fade * 0.85f, 0xFFFFFF);
                block(ctx, name, w - (c + 1) * size, yy, size, fade * 0.85f, 0xFFFFFF);
            }
        if (i == 6) { // spruce trees on the towers
            for (int side = 0; side < 2; side++) {
                float base = side == 0 ? size * 1.5f : w - size * 2.5f;
                for (int row = 0; row < 4; row++)
                    for (int k = row - 3; k <= 3 - row; k++)
                        if (Math.abs(k) < 3) block(ctx, "spruce_leaves", base + k * size * 0.6f,
                                h - size * 10 - row * size * 0.6f + rise, size * 0.6f, fade, 0x619961);
            }
        }
        // Real items raining down the sides
        if (fade > 0.6f) {
            Random r = new Random(i);
            for (int k = 0; k < 24; k++) {
                float x = r.nextFloat() * w * 0.25f + (k % 2 == 0 ? 0 : w * 0.75f);
                float y = (r.nextFloat() * h + t * (25 + r.nextFloat() * 45)) % h;
                item(ctx, ITEMS[i], x, y, h / 270f * (1 + r.nextFloat()));
            }
        }
    }

    static void render(DrawContext ctx, String name, String label, float t, float length, int w, int h) {
        float fade = Math.max(0, Math.min(1, Math.min(t * 3, (length - t) * 1.5f)));
        float in = Math.min(1, t / 0.8f), ease = 1 - (1 - in) * (1 - in) * (1 - in);
        background(ctx, world, t, fade, w, h);
        float out = Math.max(0, t - (length - 1)); // 0 to 1 during the exit
        int color = COLORS[world];
        float cx = w / 2f, ty = h * 0.23f;
        var m = ctx.getMatrices();
        for (int i = 0; i < 14; i++) { // turning glow behind the amount
            m.pushMatrix();
            m.translate(cx, ty);
            m.rotate(i * 0.4488f + t * 0.5f);
            for (int k = 0; k < 5; k++)
                ctx.fill(k * w / 30, -1 - k, (k + 1) * w / 30, 1 + k, Show.argb(fade * (0.22f - k * 0.04f), color));
            m.popMatrix();
        }
        for (int k = 0; k < 6; k++) { // soft glowing frame
            int edge = Show.argb(fade * (0.5f - k * 0.08f) * (0.8f + 0.2f * (float) Math.sin(t * 5)), color);
            ctx.fill(k * 2, k * 2, w - k * 2, k * 2 + 2, edge);
            ctx.fill(k * 2, h - k * 2 - 2, w - k * 2, h - k * 2, edge);
            ctx.fill(k * 2, k * 2 + 2, k * 2 + 2, h - k * 2 - 2, edge);
            ctx.fill(w - k * 2 - 2, k * 2 + 2, w - k * 2, h - k * 2 - 2, edge);
        }
        var client = MinecraftClient.getInstance();
        var entry = client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(name);
        if (entry != null && fade > 0.5f) {
            int size = (int) (h * 0.1f);
            PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), (int) cx - size / 2, (int) (h * 0.04f), size);
        }
        float scale = Math.min(w * 0.36f / Math.max(1, client.textRenderer.getWidth(label)), h * 0.018f);
        text(ctx, label, cx, ty - (1 - ease) * h * 0.4f - out * out * h * 0.4f, scale * (1 + 0.04f * (float) Math.sin(t * 6)), fade);
        text(ctx, name, cx - (1 - ease) * w, h * 0.35f, w / 360f, fade);
        text(ctx, NAMES[world].toUpperCase(), cx + (1 - ease) * w, h * 0.41f, w / 640f, fade);
    }

    static void story(DrawContext ctx, String name, String label, float t, int w, int h) {
        int c = Math.min(5, (int) (t / 10));
        float local = t - c * 10, fade = Math.max(0, Math.min(1, Math.min(local, c == 5 ? 60 - t : 10 - local)));
        background(ctx, CHAPTERS[c], t, 1, w, h);
        float u = h / 135f;
        float walk = c < 4 ? local / 10 * w * 0.7f : w * 0.18f;
        float bob = (float) Math.abs(Math.sin(t * 8)) * 3 * u;
        boolean fight = c == 4;
        float lunge = fight && local > 3 ? (float) Math.pow(Math.abs(Math.sin(local * 2.5f)), 8) * w * 0.35f : 0;
        float feet = h - h / 6f; // top of the floor
        float px = walk + lunge + 10 * u, part = 8 * u;
        float step = c < 4 ? (float) Math.sin(t * 8) * 2 * u : 0;
        block(ctx, "blue_wool", px - step, feet - part * 1.5f, part * 0.55f, 1, 0xFFFFFF);
        block(ctx, "blue_wool", px - step, feet - part * 0.95f, part * 0.55f, 1, 0xFFFFFF);
        block(ctx, "blue_wool", px + part * 0.45f + step, feet - part * 1.5f, part * 0.55f, 1, 0xFFFFFF);
        block(ctx, "blue_wool", px + part * 0.45f + step, feet - part * 0.95f, part * 0.55f, 1, 0xFFFFFF);
        block(ctx, "cyan_wool", px, feet - part * 2.5f - bob, part, 1, 0xFFFFFF);
        var client = MinecraftClient.getInstance();
        var self = client.player == null || client.getNetworkHandler() == null ? null
                : client.getNetworkHandler().getPlayerListEntry(client.player.getName().getString());
        if (self != null)
            PlayerSkinDrawer.draw(ctx, self.getSkinTextures(), (int) px, (int) (feet - part * 3.5f - bob), (int) part);
        item(ctx, Items.DIAMOND_SWORD, px + part * 1.3f, feet - part * 2f - bob, u);
        if (fight && local < 9) {
            float shake = lunge > w * 0.25f ? (float) Math.sin(t * 90) * 5 : 0;
            float cell = 11 * u, bx = w * 0.62f + shake;
            for (int row = 0; row < 4; row++)
                for (int col = 0; col < 3; col++) {
                    if (row == 3 && col == 1) continue; // gap between the legs
                    block(ctx, row == 1 && col == 1 ? "amethyst_block" : "crying_obsidian",
                            bx + col * cell, feet - cell * (4 - row), cell, lunge > w * 0.3f ? 0.5f : 1, 0xFFFFFF);
                }
            item(ctx, Items.ENDER_EYE, bx + cell * 0.8f, feet - cell * 3.5f, u * 0.8f);
            item(ctx, Items.ENDER_EYE, bx + cell * 2.2f, feet - cell * 3.5f, u * 0.8f);
            ctx.fill(w / 4, (int) (h * 0.2f), w * 3 / 4, (int) (h * 0.23f), 0xFF301020);
            ctx.fill(w / 4, (int) (h * 0.2f), w / 4 + (int) (w / 2 * Math.max(0, 1 - local / 9)), (int) (h * 0.23f), 0xFFE02050);
        }
        text(ctx, CAPTIONS[c], w / 2f, h * 0.1f, w / 420f, fade);
        if (c == 0 || c == 5) {
            text(ctx, label, w / 2f, h * 0.25f, Math.min(w / 140f, h * 0.02f), fade);
            text(ctx, name, w / 2f, h * 0.36f, w / 360f, fade);
        }
        ctx.fill(0, 0, w, h, Show.argb(1 - Math.min(1, local * 2), 0)); // fade between chapters
    }
}
