package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LootContext.class)
abstract class LootMixin {
    @Inject(method = "getLuck", at = @At("RETURN"), cancellable = true)
    private void runeOrigins$luck(CallbackInfoReturnable<Float> cir) {
        if (((LootContext) (Object) this).getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook hook
            && hook.getOwner() instanceof ServerPlayer player && OriginState.of(player).origin == Origin.PIRATE) cir.setReturnValue(cir.getReturnValue() + 3);
    }
}
