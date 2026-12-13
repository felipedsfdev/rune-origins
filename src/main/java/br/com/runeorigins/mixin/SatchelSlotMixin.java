package br.com.runeorigins.mixin;

import br.com.runeorigins.Content;
import br.com.runeorigins.SatchelInventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
abstract class SatchelSlotMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$nesting(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (((Slot) (Object) this).container instanceof SatchelInventory && stack.is(Content.SATCHEL)) cir.setReturnValue(false);
    }
}
