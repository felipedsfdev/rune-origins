package br.com.runeorigins.mixin;

import br.com.runeorigins.*;
import br.com.runeorigins.rune.RuneCombat;
import br.com.runeorigins.rune.RuneState;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin implements OriginState.Owner, RuneState.Owner {
    @Unique private final OriginState runeOrigins$origin = new OriginState();
    @Unique private final RuneState runeOrigins$runes = new RuneState();
    @Override public OriginState runeOrigins$state() { return runeOrigins$origin; }
    @Override public RuneState runeOrigins$runes() { return runeOrigins$runes; }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void runeOrigins$save(CompoundTag tag, CallbackInfo ci) {
        tag.put("RuneOrigins", runeOrigins$origin.write(((Player) (Object) this).registryAccess()));
        if (runeOrigins$runes.equipped() != null) tag.put("RuneOriginsRunes", runeOrigins$runes.save());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void runeOrigins$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("RuneOrigins")) runeOrigins$origin.read(tag.getCompound("RuneOrigins"), ((Player) (Object) this).registryAccess());
        runeOrigins$runes.load(tag.getCompound("RuneOriginsRunes"));
        if ((Object) this instanceof ServerPlayer player) RuneCombat.restoreHealth(player, tag.getFloat("Health"));
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$attack(Entity target, CallbackInfo ci) {
        if (!Combat.begin((Player) (Object) this, target)) ci.cancel();
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void runeOrigins$attackEnd(Entity target, CallbackInfo ci) { Combat.end(); }

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$quiet(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (runeOrigins$origin.origin == Origin.NINJA || runeOrigins$origin.origin == Origin.YORDLE) ci.cancel();
    }

    @Redirect(method = "getDestroySpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float runeOrigins$mining(Inventory inventory, BlockState block) {
        if (!Powers.canMine(inventory.player)) return 0;
        return runeOrigins$origin.origin == Origin.ROBOT && inventory.getSelected().isEmpty()
            ? new ItemStack(Items.IRON_PICKAXE).getDestroySpeed(block) : inventory.getDestroySpeed(block);
    }

    @Inject(method = "hasCorrectToolForDrops", at = @At("RETURN"), cancellable = true)
    private void runeOrigins$harvest(BlockState block, CallbackInfoReturnable<Boolean> cir) {
        Player p = (Player) (Object) this;
        if (runeOrigins$origin.origin == Origin.ROBOT && p.getMainHandItem().isEmpty() && Powers.canMine(p)
            && new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(block)) cir.setReturnValue(true);
    }

    @ModifyVariable(method = "eat", at = @At("HEAD"), argsOnly = true)
    private FoodProperties runeOrigins$food(FoodProperties properties, net.minecraft.world.level.Level level, ItemStack stack, FoodProperties original) {
        return Content.cooked((Player) (Object) this, stack, properties);
    }
}
