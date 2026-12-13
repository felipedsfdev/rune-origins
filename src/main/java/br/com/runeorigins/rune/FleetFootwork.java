package br.com.runeorigins.rune;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

final class FleetFootwork extends RuneBehavior {
    private static final int COOLDOWN = seconds(60);
    private static final int SPEED_DURATION = seconds(3);
    private static final float HEALING = 4;

    @Override float attack(ServerPlayer player, LivingEntity target, boolean melee, long now) {
        if (!melee || now < cooldownUntil) return 0;
        cooldownUntil = now + COOLDOWN;
        player.setHealth(player.getHealth() + HEALING);
        RuneEffects.apply(player, MobEffects.MOVEMENT_SPEED, SPEED_DURATION, player);
        return 0;
    }
}
