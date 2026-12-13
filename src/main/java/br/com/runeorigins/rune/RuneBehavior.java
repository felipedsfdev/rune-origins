package br.com.runeorigins.rune;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

abstract class RuneBehavior {
    protected long cooldownUntil;

    float attack(ServerPlayer player, LivingEntity target, boolean melee, long now) { return 0; }
    float projectile(Projectile projectile, LivingEntity target, long now) { return 0; }
    void defend(ServerPlayer player, long now) { }
    boolean beginSupport(long now) { return false; }
    void support(ServerPlayer player, LivingEntity target) { }
    void tick(ServerPlayer player, long now) { }
    void clearCombat() { }

    void save(CompoundTag tag) { tag.putLong("CooldownUntil", cooldownUntil); }
    void load(CompoundTag tag) { cooldownUntil = tag.getLong("CooldownUntil"); }

    static int seconds(int seconds) { return 20 * seconds; }
}
