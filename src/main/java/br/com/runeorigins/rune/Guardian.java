package br.com.runeorigins.rune;

import net.minecraft.server.level.ServerPlayer;

final class Guardian extends RuneBehavior {
    private static final int WINDOW = seconds(3);
    private static final int COOLDOWN = seconds(40);

    private long armedUntil;

    @Override void defend(ServerPlayer player, long now) {
        if (now < cooldownUntil) return;
        if (now >= armedUntil) {
            armedUntil = now + WINDOW;
            return;
        }
        armedUntil = 0;
        cooldownUntil = now + COOLDOWN;
        RuneEffects.guardian(player);
    }
}
