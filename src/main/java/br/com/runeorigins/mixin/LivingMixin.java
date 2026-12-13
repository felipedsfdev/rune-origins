package br.com.runeorigins.mixin;

import br.com.runeorigins.*;
import br.com.runeorigins.rune.RuneCombat;
import br.com.runeorigins.rune.RuneEffects;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float runeOrigins$damage(float amount, DamageSource source) { return Combat.damage((LivingEntity) (Object) this, source, amount); }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$immunity(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Combat.immune((LivingEntity) (Object) this, source)) cir.setReturnValue(false);
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void runeOrigins$landed(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Combat.landed((LivingEntity) (Object) this, source, cir.getReturnValue());
    }

    @ModifyArgs(method = "hurt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"), require = 2)
    private void runeOrigins$runeDamage(Args args) {
        args.set(1, RuneCombat.damage((LivingEntity) (Object) this, args.get(0), args.get(1)));
    }

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float runeOrigins$healing(float amount) {
        return (Object) this instanceof ServerPlayer p && OriginState.of(p).origin == Origin.UNDEAD ? amount * .2f : amount;
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$effects(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerPlayer p)) return;
        Origin origin = OriginState.of(p).origin;
        if (origin == Origin.ZAUN && effect.is(MobEffects.POISON) || origin == Origin.ICE && effect.is(MobEffects.MOVEMENT_SLOWDOWN)) cir.setReturnValue(false);
    }

    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), argsOnly = true)
    private MobEffectInstance runeOrigins$amplify(MobEffectInstance effect) {
        return !RuneEffects.isRuneEffect(effect) && (Object) this instanceof ServerPlayer p && OriginState.of(p).origin == Origin.ZAUN
            ? BrewingHooks.strengthen(effect) : effect;
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$hide(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (Combat.conceal((LivingEntity) (Object) this, target)) cir.setReturnValue(false);
    }
}
