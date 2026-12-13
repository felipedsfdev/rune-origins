package br.com.runeorigins.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashMap;
import java.util.function.Consumer;

@Mixin(PotionContents.class)
abstract class PotionContentsMixin {
    @Inject(method = "getAllEffects", at = @At("RETURN"), cancellable = true)
    private void runeOrigins$singleEffect(CallbackInfoReturnable<Iterable<MobEffectInstance>> cir) {
        PotionContents contents = (PotionContents) (Object) this;
        if (contents.potion().isEmpty() || contents.customEffects().isEmpty()) return;
        var effects = new LinkedHashMap<Holder<MobEffect>, MobEffectInstance>();
        for (MobEffectInstance effect : cir.getReturnValue()) effects.merge(effect.getEffect(), effect, (current, next) ->
            next.getAmplifier() > current.getAmplifier() || next.getAmplifier() == current.getAmplifier() && next.getDuration() >= current.getDuration() ? next : current);
        cir.setReturnValue(effects.values());
    }

    @Inject(method = "forEachEffect", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$useSingle(Consumer<MobEffectInstance> consumer, CallbackInfo ci) {
        PotionContents contents = (PotionContents) (Object) this;
        if (contents.potion().isEmpty() || contents.customEffects().isEmpty()) return;
        for (MobEffectInstance effect : contents.getAllEffects()) consumer.accept(new MobEffectInstance(effect));
        ci.cancel();
    }
}
