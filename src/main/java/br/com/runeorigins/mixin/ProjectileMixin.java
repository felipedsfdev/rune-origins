package br.com.runeorigins.mixin;

import br.com.runeorigins.*;
import br.com.runeorigins.rune.RuneCombat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class ProjectileMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$passThrough(net.minecraft.world.entity.Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Combat.passesThrough(entity, (Projectile) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$bounce(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        Projectile projectile = (Projectile) (Object) this;
        if (!projectile.level().isClientSide && hit instanceof EntityHitResult entity && Combat.reflect(entity.getEntity(), projectile)) cir.setReturnValue(ProjectileDeflection.REVERSE);
    }

    @Inject(method = "hitTargetOrDeflectSelf", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/entity/projectile/Projectile;onHit(Lnet/minecraft/world/phys/HitResult;)V"))
    private void runeOrigins$runeImpact(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
        if (hit instanceof EntityHitResult impact && impact.getEntity() instanceof LivingEntity target) {
            RuneCombat.projectileImpact((Projectile) (Object) this, target);
        }
    }
}
