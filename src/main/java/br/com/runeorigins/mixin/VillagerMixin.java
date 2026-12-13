package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class VillagerMixin {
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void runeOrigins$trade(Player customer, CallbackInfo ci) {
        if (!(customer instanceof ServerPlayer p) || OriginState.of(p).origin != Origin.PIRATE) return;
        boolean certified = OriginState.of(p).certificate > Powers.now(p);
        for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
            int adjustment = Math.max(1, (int) Math.ceil(offer.getBaseCostA().getCount() * (certified ? .24 : .34)));
            offer.addToSpecialPriceDiff(certified ? -adjustment : adjustment);
        }
    }
}
