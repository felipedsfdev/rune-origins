package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantedCountIncreaseFunction.class)
abstract class LootCountMixin {
    @Redirect(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int runeOrigins$looting(Holder<Enchantment> enchantment, LivingEntity attacker, ItemStack stack, LootContext loot) {
        int base = EnchantmentHelper.getEnchantmentLevel(enchantment, attacker);
        if (!(attacker instanceof Player player)) return base;
        Origin origin = OriginState.of(player).origin;
        if (origin == Origin.PIRATE) return base + 2;
        if (origin == Origin.VASTAYA && loot.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Animal
            && stack.get(net.minecraft.core.component.DataComponents.FOOD) != null) return base + 2;
        return base;
    }
}
