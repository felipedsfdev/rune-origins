package br.com.runeorigins;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public final class OriginState {
    public interface Owner { OriginState runeOrigins$state(); }

    public Origin origin = Origin.NONE;
    public boolean altar, darkin, phased, soulStrike, flight, ambush, impact, firstSpawn;
    public boolean techBookRead, jaxVictory;
    public int souls, evolution, voidKills, limbs, rust, hackedKeys, heat, chemistry, chemicalMax = 1200, phaseMode;
    public long darkSince, phaseUntil, soulLock, lastSoul, lastCombat, certificate, permit, injection, sprintUntil, iceUntil, charmUntil;
    public long lastRust, lastTech, hackUntil, lastRest, heatTick;
    public final long[] cooldowns = new long[4];
    public final SimpleContainer bag = new SimpleContainer(5);
    public ItemStack savedSatchel = ItemStack.EMPTY;
    public net.minecraft.world.phys.Vec3 lastPosition;

    public static OriginState of(Object player) { return ((Owner) player).runeOrigins$state(); }

    public CompoundTag write(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Origin", origin.id());
        tag.putBoolean("Altar", altar);
        tag.putBoolean("Darkin", darkin);
        tag.putBoolean("Phased", phased);
        tag.putBoolean("SoulStrike", soulStrike);
        tag.putBoolean("Flight", flight);
        tag.putBoolean("Ambush", ambush);
        tag.putBoolean("Impact", impact);
        tag.putBoolean("FirstSpawn", firstSpawn);
        tag.putBoolean("TechBookRead", techBookRead);
        tag.putBoolean("JaxVictory", jaxVictory);
        tag.putIntArray("Counters", new int[]{souls, evolution, voidKills, limbs, rust, hackedKeys, heat, chemistry, chemicalMax, phaseMode});
        tag.putLongArray("Timers", new long[]{darkSince, phaseUntil, soulLock, lastSoul, lastCombat, certificate, permit, injection, sprintUntil,
            iceUntil, charmUntil, lastRust, lastTech, hackUntil, lastRest, heatTick});
        tag.putLongArray("Cooldowns", cooldowns);
        tag.put("Bag", bag.createTag(registries));
        if (!savedSatchel.isEmpty()) tag.put("SavedSatchel", savedSatchel.save(registries));
        return tag;
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        origin = Origin.byId(tag.getString("Origin"));
        altar = tag.getBoolean("Altar");
        darkin = tag.getBoolean("Darkin");
        phased = tag.getBoolean("Phased");
        soulStrike = tag.getBoolean("SoulStrike");
        flight = tag.getBoolean("Flight");
        ambush = tag.getBoolean("Ambush");
        impact = tag.getBoolean("Impact");
        firstSpawn = tag.getBoolean("FirstSpawn");
        techBookRead = tag.getBoolean("TechBookRead");
        jaxVictory = tag.getBoolean("JaxVictory");
        int[] counters = tag.getIntArray("Counters");
        if (counters.length >= 9) {
            souls = counters[0]; evolution = counters[1]; voidKills = counters[2]; limbs = counters[3]; rust = counters[4];
            hackedKeys = counters[5]; heat = counters[6]; chemistry = counters[7]; chemicalMax = counters[8];
        }
        phaseMode = counters.length >= 10 ? counters[9] : 0;
        long[] timers = tag.getLongArray("Timers");
        if (timers.length >= 16) {
            darkSince = timers[0]; phaseUntil = timers[1]; soulLock = timers[2]; lastSoul = timers[3]; lastCombat = timers[4];
            certificate = timers[5]; permit = timers[6]; injection = timers[7]; sprintUntil = timers[8]; iceUntil = timers[9];
            charmUntil = timers[10]; lastRust = timers[11]; lastTech = timers[12]; hackUntil = timers[13]; lastRest = timers[14]; heatTick = timers[15];
        }
        long[] saved = tag.getLongArray("Cooldowns");
        System.arraycopy(saved, 0, cooldowns, 0, Math.min(saved.length, cooldowns.length));
        bag.clearContent();
        bag.fromTag(tag.getList("Bag", 10), registries);
        savedSatchel = ItemStack.parseOptional(registries, tag.getCompound("SavedSatchel"));
    }
}
