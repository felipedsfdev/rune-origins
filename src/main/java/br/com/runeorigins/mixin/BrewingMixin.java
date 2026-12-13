package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingMixin implements BrewingHooks.Brewer {
    @Unique private static final ThreadLocal<Boolean> runeOrigins$specialStand = new ThreadLocal<>();
    @Unique private boolean runeOrigins$zaun;

    @Override public boolean runeOrigins$zaun() { return runeOrigins$zaun; }
    @Override public void runeOrigins$zaun(boolean value) { runeOrigins$zaun = value; }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void runeOrigins$save(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) { tag.putBoolean("RuneZaun", runeOrigins$zaun); }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void runeOrigins$load(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) { runeOrigins$zaun = tag.getBoolean("RuneZaun"); }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void runeOrigins$start(Level level, BlockPos pos, BlockState state, BrewingStandBlockEntity stand, CallbackInfo ci) {
        runeOrigins$specialStand.set(BrewingHooks.improved(level, pos));
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void runeOrigins$finish(Level level, BlockPos pos, BlockState state, BrewingStandBlockEntity stand, CallbackInfo ci) { runeOrigins$specialStand.remove(); }

    @Inject(method = "isBrewable", at = @At("HEAD"), cancellable = true)
    private static void runeOrigins$ingredients(PotionBrewing brewing, NonNullList<ItemStack> inventory, CallbackInfoReturnable<Boolean> cir) {
        if (BrewingHooks.special(inventory.get(3)) && !Boolean.TRUE.equals(runeOrigins$specialStand.get())) cir.setReturnValue(false);
    }

    @Inject(method = "doBrew", at = @At("RETURN"))
    private static void runeOrigins$brew(Level level, BlockPos pos, NonNullList<ItemStack> inventory, CallbackInfo ci) {
        if (BrewingHooks.improved(level, pos) || level.getBlockEntity(pos) instanceof BrewingHooks.Brewer brewer && brewer.runeOrigins$zaun())
            for (int bottle = 0; bottle < 3; bottle++) BrewingHooks.strengthenPotion(inventory.get(bottle));
    }
}
