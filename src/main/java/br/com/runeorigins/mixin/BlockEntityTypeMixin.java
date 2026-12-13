package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityType.class)
abstract class BlockEntityTypeMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$chemical(BlockState block, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == BlockEntityType.BREWING_STAND && block.is(Content.CHEM_STAND)) cir.setReturnValue(true);
    }
}
