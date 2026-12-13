package br.com.runeorigins.mixin;

import br.com.runeorigins.*;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void runeOrigins$death(DamageSource source, CallbackInfo ci) { Combat.dying((ServerPlayer) (Object) this, source); }

    @Inject(method = "startSleepInBed", at = @At("HEAD"), cancellable = true)
    private void runeOrigins$bed(BlockPos pos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        ServerPlayer p = (ServerPlayer) (Object) this;
        Origin origin = OriginState.of(p).origin;
        if (origin == Origin.VOID && pos.getY() >= -20) {
            Powers.message(p, "O Vazio só repousa abaixo da camada -20.");
            cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
        } else if (origin == Origin.ROBOT) {
            int iron = 0;
            for (BlockPos scan : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) if (p.level().getBlockState(scan).is(Blocks.IRON_BLOCK)) iron++;
            if (iron < 2) {
                Powers.message(p, "Coloque dois blocos de ferro junto da cama.");
                cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
            }
        }
    }

    @Inject(method = "stopSleepInBed", at = @At("HEAD"))
    private void runeOrigins$wake(boolean immediately, boolean update, CallbackInfo ci) {
        ServerPlayer p = (ServerPlayer) (Object) this;
        OriginState s = OriginState.of(p);
        if (s.origin == Origin.VOID && p.isSleeping() && p.getSleepTimer() > 20 && Powers.now(p) - s.lastRest >= 600) {
            s.lastRest = Powers.now(p);
            Powers.give(p, new net.minecraft.world.item.ItemStack(Items.ENDER_PEARL));
        }
    }
}
