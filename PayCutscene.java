package paycut;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PayCutscene implements ClientModInitializer {
    // Anchored to the start, so another player typing "x paid you $1B" in chat won't trigger it.
    private static final Pattern PAY = Pattern.compile(
            "^\\s*(\\.?\\w{1,16}) paid you \\$\\s*([\\d,]+(?:\\.\\d+)?)\\s*([KMBT]?)\\b", Pattern.CASE_INSENSITIVE);
    private static String last = "";
    private static long lastAt;

    static double value(String number, String suffix) {
        double v = Double.parseDouble(number.replace(",", ""));
        return switch (suffix.toUpperCase()) {
            case "K" -> v * 1e3; case "M" -> v * 1e6; case "B" -> v * 1e9; case "T" -> v * 1e12; default -> v;
        };
    }

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String s = message.getString().replaceAll("§.", "");
            Matcher m = PAY.matcher(s);
            if (!m.find()) return;
            long now = System.currentTimeMillis();
            if (s.equals(last) && now - lastAt < 1000) return; // same line sent to chat and action bar
            last = s;
            lastAt = now;
            Show.add(m.group(1), value(m.group(2), m.group(3)), "$" + m.group(2) + m.group(3).toUpperCase());
        });

        HudElementRegistry.addLast(Identifier.of("paycutscene", "show"), (ctx, tick) -> Show.render(ctx));

        // Test it: /paytest 100M
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("paytest").then(
                        ClientCommandManager.argument("amount", StringArgumentType.word()).executes(c -> {
                            String a = StringArgumentType.getString(c, "amount").toUpperCase();
                            Matcher m = Pattern.compile("([\\d.]+)([KMBT]?)").matcher(a);
                            if (m.matches()) Show.add(c.getSource().getPlayer().getName().getString(),
                                    value(m.group(1), m.group(2)), "$" + a);
                            return 1;
                        }))));
    }
}
