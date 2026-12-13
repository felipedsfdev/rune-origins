package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PotionItem.class)
abstract class PotionMixin {
    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$drink(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (!(entity instanceof ServerPlayer p)) return;
        OriginState state = OriginState.of(p);
        if (state.origin == Origin.NOXUS) { cir.setReturnValue(stack); return; }
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (state.origin == Origin.ZAUN && potion != null && potion.hasEffects()) state.chemistry = state.chemicalMax;
    }
}
