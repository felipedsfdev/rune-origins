package br.com.runeorigins.mixin;

import br.com.runeorigins.Origin;
import br.com.runeorigins.OriginState;
import br.com.runeorigins.Powers;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class MovementMixin {
    @Shadow public ServerPlayer player;

    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getX(D)D", ordinal = 1))
    private double runeOrigins$x(ServerboundMovePlayerPacket packet, double fallback) { return runeOrigins$horizontal(packet).x; }

    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getZ(D)D", ordinal = 1))
    private double runeOrigins$z(ServerboundMovePlayerPacket packet, double fallback) { return runeOrigins$horizontal(packet).z; }

    @Unique private Vec3 runeOrigins$horizontal(ServerboundMovePlayerPacket packet) {
        double x = packet.getX(player.getX()), z = packet.getZ(player.getZ());
        OriginState state = OriginState.of(player);
        if (state.origin != Origin.ROBOT || player.isCreative() || player.isSpectator()) return new Vec3(x, 0, z);
        if (state.limbs >= 4) return player.position();
        if (state.hackedKeys == 0 || state.hackUntil <= Powers.now(player) || player.hurtMarked || player.isPassenger()) return new Vec3(x, 0, z);
        double yaw = Math.toRadians(packet.getYRot(player.getYRot()));
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double dx = x - player.getX(), dz = z - player.getZ();
        double forward = -dx * sin + dz * cos, left = dx * cos + dz * sin;
        int keys = state.hackedKeys;
        if ((keys & 1) != 0 && forward > 0 || (keys & 4) != 0 && forward < 0) forward = 0;
        if ((keys & 2) != 0 && left > 0 || (keys & 8) != 0 && left < 0) left = 0;
        return new Vec3(player.getX() + left * cos - forward * sin, 0, player.getZ() + left * sin + forward * cos);
    }
}
