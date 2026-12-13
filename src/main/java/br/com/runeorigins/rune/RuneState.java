package br.com.runeorigins.rune;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class RuneState {
    public interface Owner { RuneState runeOrigins$runes(); }

    private RuneRegistry.Rune equipped;
    private RuneBehavior behavior;

    public static RuneState of(Player player) { return ((Owner) player).runeOrigins$runes(); }

    public RuneRegistry.Rune equipped() { return equipped; }
    RuneBehavior behavior() { return behavior; }

    boolean equip(RuneRegistry.Rune rune) {
        if (rune == null || equipped != null) return false;
        equipped = rune;
        behavior = rune.createBehavior();
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (equipped != null) {
            tag.putString("Rune", equipped.id());
            behavior.save(tag);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        equipped = null;
        behavior = null;
        if (equip(RuneRegistry.byId(tag.getString("Rune")))) behavior.load(tag);
    }

    public void copyFrom(RuneState old, boolean alive) {
        load(old.save());
        if (!alive && behavior != null) behavior.clearCombat();
    }
}
