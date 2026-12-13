package br.com.runeorigins.mixin;

import br.com.runeorigins.rune.RuneCombat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mixin(ThrownPotion.class)
abstract class SplashPotionMixin {
    @Unique private Set<UUID> runeOrigins$shielded;
    @Unique private boolean runeOrigins$aeryChecked;

    @WrapOperation(method = "applySplash", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean runeOrigins$lastingEffect(LivingEntity target, MobEffectInstance effect, Entity source, Operation<Boolean> original) {
        boolean applied = original.call(target, effect, source);
        if (effect.getEffect().value().isBeneficial() && (applied || target.canBeAffected(effect))) runeOrigins$aery(target);
        return applied;
    }

    @WrapOperation(method = "applySplash", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/effect/MobEffect;applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V"))
    private void runeOrigins$instantEffect(MobEffect effect, Entity direct, Entity owner, LivingEntity target, int amplifier,
                                           double strength, Operation<Void> original) {
        original.call(effect, direct, owner, target, amplifier, strength);
        if (effect.isBeneficial()) runeOrigins$aery(target);
    }

    @Unique private void runeOrigins$aery(LivingEntity target) {
        if (!(((ThrownPotion) (Object) this).getOwner() instanceof ServerPlayer player) || !RuneCombat.supportTarget(player, target)) return;
        if (!runeOrigins$aeryChecked) {
            runeOrigins$aeryChecked = true;
            if (RuneCombat.beginSupport(player)) runeOrigins$shielded = new HashSet<>();
        }
        if (runeOrigins$shielded != null && runeOrigins$shielded.add(target.getUUID())) RuneCombat.support(player, target);
    }
}
