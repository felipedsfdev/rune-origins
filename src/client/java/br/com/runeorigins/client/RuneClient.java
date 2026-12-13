package br.com.runeorigins.client;

import br.com.runeorigins.Origin;
import br.com.runeorigins.OriginState;
import br.com.runeorigins.RuneMob;
import br.com.runeorigins.RuneNetwork;
import br.com.runeorigins.RuneProjectile;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class RuneClient implements ClientModInitializer {
    private static final String KEYS = "key.categories.runeorigins";
    private static final Map<Integer, Integer> TINT = new HashMap<>();
    private static RuneNetwork.Status status;
    static final KeyMapping[] ABILITIES = new KeyMapping[4];

    @Override public void onInitializeClient() {
        for (var entry : RuneMob.TYPES.entrySet()) EntityRendererRegistry.register(entry.getValue(), context -> new RuneRenderer(context, entry.getKey()));
        EntityRendererRegistry.register(RuneProjectile.SHURIKEN, context -> new ThrownItemRenderer<>(context, .75f, false));
        EntityRendererRegistry.register(RuneProjectile.ICE, context -> new ThrownItemRenderer<>(context, .9f, false));
        int[] controls = {GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K};
        for (int i = 0; i < controls.length; i++) ABILITIES[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.runeorigins.ability" + (i + 1), InputConstants.Type.KEYSYM, controls[i], KEYS));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.runeorigins.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KEYS));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            for (int i = 0; i < ABILITIES.length; i++) while (ABILITIES[i].consumeClick()) request(i, "");
            while (menu.consumeClick()) request(4, "");
        });
        ClientPlayNetworking.registerGlobalReceiver(RuneNetwork.Status.TYPE, (data, context) -> {
            Minecraft client = context.client();
            if (data.tint() == -1) TINT.remove(data.entity()); else TINT.put(data.entity(), data.tint());
            if (client.player == null || data.entity() != client.player.getId()) return;
            status = data;
            OriginState state = OriginState.of(client.player);
            state.origin = Origin.byId(data.origin());
            state.darkin = data.tint() == 0xffff7272;
            state.hackedKeys = data.hacked();
            if (data.menu()) client.setScreen(new OriginScreen(state.origin));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { status = null; TINT.clear(); });
        HudRenderCallback.EVENT.register((graphics, ticks) -> {
            Minecraft client = Minecraft.getInstance();
            if (status == null || status.details().isBlank() || client.player == null || client.options.hideGui) return;
            Origin origin = Origin.byId(status.origin());
            if (origin == Origin.NONE) return;
            String line = origin.title + "  " + status.details();
            var font = client.font;
            graphics.fill(5, 5, 12 + font.width(line), 19, 0xa9171322);
            graphics.drawString(font, line, 9, 8, 0xffe7d6fe, false);
            if (status.hacked() != 0) {
                String keys = "Controles bloqueados " + ((status.hacked() & 1) != 0 ? "W " : "") + ((status.hacked() & 2) != 0 ? "A " : "")
                    + ((status.hacked() & 4) != 0 ? "S " : "") + ((status.hacked() & 8) != 0 ? "D" : "");
                graphics.drawString(font, keys, 9, 22, 0xffff855e);
            }
            if (origin == Origin.ZAUN || origin == Origin.ROBOT || origin == Origin.ICE || origin == Origin.UNDEAD) {
                int completion = barPercent(status.details());
                int color = switch (origin) { case ZAUN -> 0xff83bd55; case ROBOT -> 0xffe17845; case ICE -> 0xff70ddff; default -> 0xff71ddc2; };
                graphics.fill(5, 19, 106, 22, 0xff302739);
                graphics.fill(5, 19, 5 + completion, 22, color);
            }
        });
    }

    private static int barPercent(String details) {
        var matcher = java.util.regex.Pattern.compile("(\\d+)(?:/(\\d+)|%)").matcher(details);
        if (!matcher.find()) return 0;
        int numerator = Integer.parseInt(matcher.group(1));
        int divisor = matcher.group(2) == null ? 100 : Integer.parseInt(matcher.group(2));
        return divisor == 0 ? 0 : Math.min(100, numerator * 100 / divisor);
    }

    static void request(int action, String choice) {
        if (ClientPlayNetworking.canSend(RuneNetwork.Request.TYPE)) ClientPlayNetworking.send(new RuneNetwork.Request(action, choice));
    }

    public static int tint(int entity) { return TINT.getOrDefault(entity, -1); }
    public static int hacked() { return status == null ? 0 : status.hacked(); }
}
