package br.com.runeorigins.rune;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

final class Aery extends RuneBehavior {
    private static final int ATTACK_COOLDOWN = seconds(20);
    private static final int SUPPORT_COOLDOWN = seconds(20);
    private static final float BONUS_DAMAGE = 1;

    private long supportUntil;

    @Override float attack(ServerPlayer player, LivingEntity target, boolean melee, long now) {
        if (now < cooldownUntil) return 0;
        cooldownUntil = now + ATTACK_COOLDOWN;
        return BONUS_DAMAGE;
    }

    @Override boolean beginSupport(long now) {
        if (now < supportUntil) return false;
        supportUntil = now + SUPPORT_COOLDOWN;
        return true;
    }

    @Override void support(ServerPlayer player, LivingEntity target) { RuneEffects.aery(target, player); }

    @Override void save(CompoundTag tag) {
        super.save(tag);
        tag.putLong("SupportUntil", supportUntil);
    }

    @Override void load(CompoundTag tag) {
        super.load(tag);
        supportUntil = tag.getLong("SupportUntil");
    }
}
