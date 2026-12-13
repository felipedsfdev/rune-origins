package br.com.runeorigins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

public final class WorldState extends SavedData {
    static final Factory<WorldState> FACTORY = new Factory<>(WorldState::new, WorldState::load, null);
    final Set<Long> firstGate = new HashSet<>(), secondGate = new HashSet<>(), pirateShips = new HashSet<>();

    static WorldState get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(FACTORY, "runeorigins"); }

    static WorldState load(CompoundTag tag, HolderLookup.Provider registries) {
        WorldState result = new WorldState();
        for (long entry : tag.getLongArray("GatesA")) result.firstGate.add(entry);
        for (long entry : tag.getLongArray("GatesB")) result.secondGate.add(entry);
        for (long entry : tag.getLongArray("Shipwrecks")) result.pirateShips.add(entry);
        return result;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("GatesA", firstGate.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("GatesB", secondGate.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("Shipwrecks", pirateShips.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    void gate(BlockPos pos, boolean first, boolean placed) {
        Set<Long> locations = first ? firstGate : secondGate;
        if (placed ? locations.add(pos.asLong()) : locations.remove(pos.asLong())) setDirty();
    }
}
