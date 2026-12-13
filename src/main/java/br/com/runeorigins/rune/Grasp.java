package br.com.runeorigins.rune;

import br.com.runeorigins.RuneOrigins;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayDeque;
import java.util.UUID;

final class Grasp extends RuneBehavior {
    private static final int WINDOW = seconds(4);
    private static final int HEALTH_DURATION = seconds(20);
    private static final float BONUS_DAMAGE = 2;
    private static final int BONUS_HEALTH = 1;
    private static final ResourceLocation MODIFIER = RuneOrigins.id("rune_grasp");

    private final ArrayDeque<Long> expirations = new ArrayDeque<>();
    private UUID marked;
    private long opensAt;

    @Override float attack(ServerPlayer player, LivingEntity target, boolean melee, long now) {
        if (marked == null || now >= opensAt + WINDOW) {
            marked = target.getUUID();
            opensAt = now + WINDOW;
            return 0;
        }
        if (now < opensAt || !target.getUUID().equals(marked)) return 0;
        marked = null;
        expirations.addLast(now + HEALTH_DURATION);
        tick(player, now);
        player.setHealth(player.getHealth() + BONUS_HEALTH);
        return BONUS_DAMAGE;
    }

    @Override void tick(ServerPlayer player, long now) {
        if (marked != null && now >= opensAt + WINDOW) marked = null;
        while (!expirations.isEmpty() && expirations.getFirst() <= now) expirations.removeFirst();
        RuneEffects.attribute(player, Attributes.MAX_HEALTH, MODIFIER, BONUS_HEALTH * expirations.size(),
            AttributeModifier.Operation.ADD_VALUE);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @Override void clearCombat() {
        marked = null;
        expirations.clear();
    }

    @Override void save(CompoundTag tag) {
        super.save(tag);
        tag.putLongArray("HealthExpirations", expirations.stream().mapToLong(Long::longValue).toArray());
    }

    @Override void load(CompoundTag tag) {
        super.load(tag);
        for (long expiry : tag.getLongArray("HealthExpirations")) expirations.addLast(expiry);
    }
}
