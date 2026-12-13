package br.com.runeorigins;

import br.com.runeorigins.rune.RuneCombat;
import br.com.runeorigins.rune.RuneSelection;
import br.com.runeorigins.rune.RuneState;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

public final class RuneOrigins implements ModInitializer {
    public static final String ID = "runeorigins";

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }

    @Override
    public void onInitialize() {
        Content.register();
        RuneMob.register();
        RuneProjectile.register();
        BrewingHooks.register();
        RuneLoot.register();
        RuneNetwork.register();
        OriginVfx.register();
        RuneCombat.register();
        RuneSelection.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            RuneNetwork.join(handler.player);
            RuneCombat.tick(handler.player);
            RuneSelection.afterOrigin(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Powers.endPhase(handler.player));
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            OriginState.of(newPlayer).read(OriginState.of(oldPlayer).write(oldPlayer.registryAccess()), newPlayer.registryAccess());
            Powers.copy(oldPlayer, newPlayer, alive);
            RuneState.of(newPlayer).copyFrom(RuneState.of(oldPlayer), alive);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            RuneNetwork.sync(newPlayer);
            RuneCombat.tick(newPlayer);
            RuneSelection.sync(newPlayer, false);
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            WorldMechanics.tick(world);
            for (ServerPlayer player : world.players()) {
                Powers.tick(player);
                RuneCombat.tick(player);
            }
        });
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register(Combat::kill);
        ServerLivingEntityEvents.ALLOW_DEATH.register(Combat::allowDeath);
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> Powers.canMine(player));
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> WorldMechanics.broke(player, pos, state));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> world.isClientSide() || player.isSpectator()
            ? InteractionResult.PASS : WorldMechanics.useBlock((ServerPlayer) player, hand, hit));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> world.isClientSide() || player.isSpectator()
            ? InteractionResult.PASS : WorldMechanics.useEntity((ServerPlayer) player, hand, entity));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            var stack = player.getItemInHand(hand);
            if (!Powers.canUse(player, stack)) return InteractionResultHolder.fail(stack);
            if (player instanceof ServerPlayer serverPlayer) {
                if (player.isShiftKeyDown() && stack.is(net.minecraft.world.item.Items.FIRE_CHARGE) && WorldMechanics.fireEquippedMissiles(serverPlayer))
                    return InteractionResultHolder.success(stack);
                if (OriginState.of(player).origin == Origin.ROBOT && Content.eatMineral(serverPlayer, stack)) return InteractionResultHolder.success(stack);
            }
            return InteractionResultHolder.pass(stack);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
            Commands.literal("origem").executes(context -> {
                RuneNetwork.open(context.getSource().getPlayerOrException());
                return 1;
            }).then(Commands.literal("info").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                player.sendSystemMessage(RuneNetwork.summary(player));
                return 1;
            })).then(Commands.literal("definir").requires(source -> source.hasPermission(2))
                .then(Commands.argument("id", StringArgumentType.word()).suggests((context, builder) -> {
                    for (Origin origin : Origin.values()) builder.suggest(origin.id());
                    return builder.buildFuture();
                }).executes(context -> {
                    String id = StringArgumentType.getString(context, "id");
                    Origin origin = Origin.byId(id);
                    if (origin == Origin.NONE && !id.equals(Origin.NONE.id())) {
                        context.getSource().sendFailure(Component.literal("Origem desconhecida."));
                        return 0;
                    }
                    Powers.choose(context.getSource().getPlayerOrException(), origin);
                    return 1;
                })))));
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
            Commands.literal("runa").executes(context -> RuneSelection.open(context.getSource().getPlayerOrException()))));
    }
}
