package br.com.runeorigins.rune;

import br.com.runeorigins.Origin;
import br.com.runeorigins.OriginState;
import br.com.runeorigins.RuneOrigins;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class RuneSelection {
    private static final int ID_LENGTH = 32;

    public record Choose(String id) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(RuneOrigins.id("choose_rune"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.of(
            (buffer, data) -> buffer.writeUtf(data.id(), ID_LENGTH), buffer -> new Choose(buffer.readUtf(ID_LENGTH)));
        @Override public Type<Choose> type() { return TYPE; }
    }

    public record Status(String equipped, boolean open, double attackSpeedPerStack) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(RuneOrigins.id("rune_status"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((buffer, data) -> {
            buffer.writeUtf(data.equipped(), ID_LENGTH);
            buffer.writeBoolean(data.open());
            buffer.writeDouble(data.attackSpeedPerStack());
        }, buffer -> new Status(buffer.readUtf(ID_LENGTH), buffer.readBoolean(), buffer.readDouble()));
        @Override public Type<Status> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Choose.TYPE, Choose.CODEC);
        PayloadTypeRegistry.playS2C().register(Status.TYPE, Status.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Choose.TYPE, (data, context) -> choose(context.player(), data.id()));
    }

    public static void afterOrigin(ServerPlayer player) {
        sync(player, hasOrigin(player) && RuneState.of(player).equipped() == null);
    }

    public static int open(ServerPlayer player) {
        if (!hasOrigin(player) && RuneState.of(player).equipped() == null) {
            player.sendSystemMessage(Component.translatable("rune.runeorigins.require_origin"));
            return 0;
        }
        sync(player, true);
        return 1;
    }

    public static void sync(ServerPlayer player, boolean open) {
        if (!ServerPlayNetworking.canSend(player, Status.TYPE)) return;
        var equipped = RuneState.of(player).equipped();
        ServerPlayNetworking.send(player, new Status(equipped == null ? "" : equipped.id(), open, RuneConfig.attackSpeedPerStackPercent()));
    }

    private static void choose(ServerPlayer player, String id) {
        var rune = RuneRegistry.byId(id);
        if (RuneCombat.active(player) && hasOrigin(player) && RuneState.of(player).equip(rune)) {
            player.sendSystemMessage(Component.translatable("rune.runeorigins.chosen", rune.title()));
            sync(player, false);
        } else {
            sync(player, RuneState.of(player).equipped() == null && hasOrigin(player));
        }
    }

    private static boolean hasOrigin(ServerPlayer player) { return OriginState.of(player).origin != Origin.NONE; }

    private RuneSelection() { }
}
