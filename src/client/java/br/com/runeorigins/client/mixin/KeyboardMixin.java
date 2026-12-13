package br.com.runeorigins.client.mixin;

import br.com.runeorigins.client.*;

import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class KeyboardMixin extends Input {
    @Inject(method = "tick", at = @At("RETURN"))
    private void runeOrigins$hacked(boolean slow, float factor, CallbackInfo ci) {
        int keys = RuneClient.hacked();
        if (keys == 0) return;
        up &= (keys & 1) == 0;
        left &= (keys & 2) == 0;
        down &= (keys & 4) == 0;
        right &= (keys & 8) == 0;
        float amount = slow ? factor : 1;
        forwardImpulse = (up == down ? 0 : up ? 1 : -1) * amount;
        leftImpulse = (left == right ? 0 : left ? 1 : -1) * amount;
    }
}
