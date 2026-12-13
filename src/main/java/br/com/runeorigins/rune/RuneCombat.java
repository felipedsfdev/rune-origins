package br.com.runeorigins.rune;

import br.com.runeorigins.Combat;
import br.com.runeorigins.Powers;
import br.com.runeorigins.RuneOrigins;
import br.com.runeorigins.RuneProjectile;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;

public final class RuneCombat {
    private static final ResourceKey<DamageType> ELECTROCUTE = ResourceKey.create(Registries.DAMAGE_TYPE,
        RuneOrigins.id("electrocute"));

    public static void register() {
        RuneConfig.load();
        RuneEffects.register();
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, amount, blocked) -> {
            if (target instanceof ServerPlayer player && active(player) && amount > 0 && !blocked) {
                var rune = RuneState.of(player).behavior();
                if (rune != null) rune.defend(player, Powers.now(player));
            }
        });
    }

    public static void tick(ServerPlayer player) {
        var rune = RuneState.of(player).behavior();
        if (rune == null) return;
        if (!active(player)) rune.clearCombat();
        rune.tick(player, Powers.now(player));
    }

    public static void restoreHealth(ServerPlayer player, float savedHealth) {
        if (!active(player) || !(RuneState.of(player).behavior() instanceof Grasp grasp)) return;
        grasp.tick(player, Powers.now(player));
        if (savedHealth > player.getHealth()) player.setHealth(savedHealth);
    }

    public static boolean isRuneDamage(DamageSource source) { return source.is(ELECTROCUTE); }

    public static float damage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || target.level().isClientSide() || isRuneDamage(source)) return amount;
        Projectile projectile = source.getDirectEntity() instanceof Projectile p ? p : null;
        var owner = projectile != null && projectile.getOwner() != null ? projectile.getOwner() : source.getEntity();
        if (!(owner instanceof ServerPlayer player) || !enemy(player, target)) return amount;
        var rune = RuneState.of(player).behavior();
        if (rune == null) return amount;
        long now = Powers.now(player);
        if (projectile != null) amount += rune.projectile(projectile, target, now);
        return amount + rune.attack(player, target, Combat.primaryMelee(player, target, source), now);
    }

    public static void projectileImpact(Projectile projectile, LivingEntity target) {
        if (!(projectile.getOwner() instanceof ServerPlayer player) || !target.isAlive() || !enemy(player, target)) return;
        if (!(RuneState.of(player).behavior() instanceof Electrocute rune)) return;
        if (!(projectile instanceof AbstractArrow || projectile instanceof AbstractHurtingProjectile
            || projectile instanceof Snowball || projectile instanceof RuneProjectile || projectile instanceof FireworkRocketEntity)) return;

        // Some impacts cause no damage; an impact that already reached the damage hook counts only once.
        DamageSource impact = player.damageSources().thrown(projectile, player);
        if (Combat.immune(target, impact) || target.isInvulnerableTo(impact) || target.isDamageSourceBlocked(impact)) return;
        float bonus = rune.projectile(projectile, target, Powers.now(player));
        if (bonus > 0) target.hurt(player.damageSources().source(ELECTROCUTE, projectile, player), bonus);
    }

    public static boolean supportTarget(ServerPlayer player, LivingEntity target) {
        return active(player) && player != target && target.isAlive() && !target.isSpectator() && Combat.allied(player, target)
            && RuneState.of(player).behavior() != null;
    }

    public static boolean beginSupport(ServerPlayer player) {
        var rune = RuneState.of(player).behavior();
        return rune != null && rune.beginSupport(Powers.now(player));
    }

    public static void support(ServerPlayer player, LivingEntity target) {
        var rune = RuneState.of(player).behavior();
        if (rune != null) rune.support(player, target);
    }

    private static boolean enemy(ServerPlayer player, LivingEntity target) {
        return active(player) && !target.isSpectator() && target.isAttackable()
            && (Combat.enemy(player, target) || target instanceof Enemy && !Combat.allied(player, target))
            && (!(target instanceof ServerPlayer opponent) || player.canHarmPlayer(opponent));
    }

    static boolean active(ServerPlayer player) { return player.isAlive() && !player.isSpectator(); }

    private RuneCombat() { }
}
