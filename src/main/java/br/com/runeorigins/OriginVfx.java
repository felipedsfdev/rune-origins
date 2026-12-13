package br.com.runeorigins;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class OriginVfx {
    public record Cue(String origin, int slot, Vec3 position, float yaw) implements CustomPacketPayload {
        public static final Type<Cue> TYPE = new Type<>(RuneOrigins.id("origin_vfx"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Cue> CODEC = StreamCodec.of((buffer, cue) -> {
            buffer.writeUtf(cue.origin, 20);
            buffer.writeByte(cue.slot);
            buffer.writeDouble(cue.position.x);
            buffer.writeDouble(cue.position.y);
            buffer.writeDouble(cue.position.z);
            buffer.writeFloat(cue.yaw);
        }, buffer -> new Cue(buffer.readUtf(20), buffer.readUnsignedByte(),
            new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readFloat()));

        @Override public Type<Cue> type() { return TYPE; }
    }

    public static void register() { PayloadTypeRegistry.playS2C().register(Cue.TYPE, Cue.CODEC); }

    static void cast(ServerPlayer player, Origin origin, int slot) {
        if (origin == Origin.YORDLE && slot == 3) return;
        Vec3 position = player.position();
        Cue cue = new Cue(origin.id(), slot, position, player.getYRot());
        for (ServerPlayer viewer : PlayerLookup.around(player.serverLevel(), position, 36)) {
            if (ServerPlayNetworking.canSend(viewer, Cue.TYPE)) ServerPlayNetworking.send(viewer, cue);
        }
    }

    private OriginVfx() { }
}
