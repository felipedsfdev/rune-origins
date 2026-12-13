package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceMixin implements CraftingHooks.FurnaceOwner {
    @Unique private static final ThreadLocal<Boolean> runeOrigins$cook = new ThreadLocal<>();
    @Unique private boolean runeOrigins$undead;
    @Override public void runeOrigins$undead(boolean enabled) {
        runeOrigins$undead = enabled;
        ((AbstractFurnaceBlockEntity) (Object) this).setChanged();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void runeOrigins$save(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) { tag.putBoolean("RuneUndead", runeOrigins$undead); }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void runeOrigins$load(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) { runeOrigins$undead = tag.getBoolean("RuneUndead"); }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void runeOrigins$start(Level world, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo ci) {
        runeOrigins$cook.set(((FurnaceMixin) (Object) furnace).runeOrigins$undead);
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void runeOrigins$end(Level world, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo ci) { runeOrigins$cook.remove(); }

    @Inject(method = "canBurn", at = @At("HEAD"), cancellable = true)
    private static void runeOrigins$rot(RegistryAccess registries, RecipeHolder<?> recipe, NonNullList<ItemStack> stacks, int limit, CallbackInfoReturnable<Boolean> cir) {
        if (recipe != null && CraftingHooks.restriction(recipe.id()) == Origin.UNDEAD && !Boolean.TRUE.equals(runeOrigins$cook.get())) cir.setReturnValue(false);
    }
}
