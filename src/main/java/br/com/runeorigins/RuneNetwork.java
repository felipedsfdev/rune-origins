package br.com.runeorigins;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class RuneNetwork {
    public record Request(int action, String choice) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(RuneOrigins.id("request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
            (buffer, data) -> { buffer.writeVarInt(data.action); buffer.writeUtf(data.choice, 20); },
            buffer -> new Request(buffer.readVarInt(), buffer.readUtf(20)));
        @Override public Type<Request> type() { return TYPE; }
    }

    public record Status(int entity, String origin, int tint, int hacked, String details, boolean menu) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(RuneOrigins.id("status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of((buffer, data) -> {
            buffer.writeVarInt(data.entity); buffer.writeUtf(data.origin, 20); buffer.writeInt(data.tint);
            buffer.writeByte(data.hacked); buffer.writeUtf(data.details, 256); buffer.writeBoolean(data.menu);
        }, buffer -> new Status(buffer.readVarInt(), buffer.readUtf(20), buffer.readInt(), buffer.readUnsignedByte(), buffer.readUtf(256), buffer.readBoolean()));
        @Override public Type<Status> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Status.TYPE, Status.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (data, context) -> {
            ServerPlayer player = context.player();
            if (data.action >= 0 && data.action < 4) Powers.activate(player, data.action);
            else if (data.action == 4) open(player);
            else if (data.action == 5 && OriginState.of(player).origin == Origin.NONE && Origin.byId(data.choice) != Origin.NONE)
                Powers.choose(player, Origin.byId(data.choice));
        });
    }

    public static void join(ServerPlayer player) {
        Powers.endPhase(player);
        sync(player);
        if (OriginState.of(player).origin == Origin.NONE) {
            player.sendSystemMessage(Component.literal("Escolha sua origem com /origem ou pela tecla O."));
        }
    }

    public static void open(ServerPlayer player) {
        send(player, status(player, true));
    }

    public static void sync(ServerPlayer player) {
        Status status = status(player, false);
        send(player, status);
        Status appearance = new Status(status.entity, status.origin, status.tint, 0, "", false);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) send(viewer, appearance);
    }

    private static void send(ServerPlayer player, Status status) {
        if (ServerPlayNetworking.canSend(player, Status.TYPE)) ServerPlayNetworking.send(player, status);
    }

    private static Status status(ServerPlayer player, boolean menu) {
        OriginState state = OriginState.of(player);
        int tint = state.darkin ? 0xffff7272 : state.origin == Origin.VOID ? 0xffb982ed : -1;
        return new Status(player.getId(), state.origin.id(), tint, state.hackedKeys, summary(player).getString(), menu);
    }

    public static Component summary(ServerPlayer player) {
        OriginState s = OriginState.of(player);
        long now = Powers.now(player);
        String details = switch (s.origin) {
            case DARKIN -> !s.altar ? "Encontre o altar" : s.darkin ? "Forma Darkin" : "Forma humana";
            case UNDEAD -> "Almas " + s.souls + "/50" + (s.soulLock > now ? " · coleta bloqueada" : "");
            case VOID -> "Evolução " + s.evolution + "/3 · abates " + s.voidKills;
            case ZAUN -> "Ressaca química " + Math.max(0, s.chemistry / 20) + "/" + s.chemicalMax / 20 + " s";
            case ROBOT -> "Ferrugem " + s.rust + "% · membros " + (4 - s.limbs) + "/4";
            case ICE -> "Calor " + s.heat + "%";
            default -> "";
        };
        StringBuilder display = new StringBuilder(details);
        for (int i = 0; i < s.origin.abilities.length; i++) {
            long seconds = Math.max(0, (s.cooldowns[i] - now + 19) / 20);
            if (!display.isEmpty()) display.append(" · ");
            display.append(i + 1).append(seconds == 0 ? " ✓" : " " + seconds + "s");
        }
        return Component.literal(display.toString());
    }
}
