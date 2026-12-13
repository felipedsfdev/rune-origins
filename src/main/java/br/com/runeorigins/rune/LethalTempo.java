package br.com.runeorigins.rune;

import br.com.runeorigins.RuneOrigins;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class LethalTempo extends RuneBehavior {
    private static final int WINDOW = seconds(5);
    static final int MAX_STACKS = 5;
    private static final ResourceLocation MODIFIER = RuneOrigins.id("rune_lethal_tempo");

    private int stacks;
    private long until;

    @Override float attack(ServerPlayer player, LivingEntity target, boolean melee, long now) {
        if (!melee) return 0;
        stacks = now < until ? Math.min(MAX_STACKS, stacks + 1) : 0;
        until = now + WINDOW;
        tick(player, now);
        return 0;
    }

    @Override void tick(ServerPlayer player, long now) {
        if (now >= until) clearCombat();
        RuneEffects.attribute(player, Attributes.ATTACK_SPEED, MODIFIER, RuneConfig.attackSpeedPerStackPercent() / 100 * stacks,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override void clearCombat() {
        stacks = 0;
        until = 0;
    }

    @Override void save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("Stacks", stacks);
        tag.putLong("StacksUntil", until);
    }

    @Override void load(CompoundTag tag) {
        super.load(tag);
        stacks = Math.clamp(tag.getInt("Stacks"), 0, MAX_STACKS);
        until = tag.getLong("StacksUntil");
    }
}
