package br.com.runeorigins;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class CraftingHooks {
    public interface FurnaceOwner { void runeOrigins$undead(boolean value); }

    public static Origin restriction(ResourceLocation id) {
        if (!id.getNamespace().equals(RuneOrigins.ID)) return Origin.NONE;
        String name = id.getPath();
        if (name.startsWith("pirate/")) return Origin.PIRATE;
        if (name.startsWith("undead/")) return Origin.UNDEAD;
        if (name.startsWith("void/")) return Origin.VOID;
        if (name.startsWith("ninja/")) return Origin.NINJA;
        if (name.startsWith("hex/")) return Origin.HEX;
        if (name.startsWith("zaun/")) return Origin.ZAUN;
        if (name.startsWith("robot/")) return Origin.ROBOT;
        if (name.startsWith("noxus/")) return Origin.NOXUS;
        if (name.startsWith("ice/")) return Origin.ICE;
        if (name.startsWith("yordle/")) return Origin.YORDLE;
        return Origin.NONE;
    }

    public static boolean allowed(Player p, ResourceLocation id) {
        Origin needed = restriction(id);
        return p.isCreative() || (needed == Origin.NONE || needed == OriginState.of(p).origin)
            && (!id.getNamespace().equals(RuneOrigins.ID) || !id.getPath().startsWith("hex/gear_") || Content.knowsTech(p));
    }
}
