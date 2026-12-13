package br.com.runeorigins;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;

final class RuneLoot {
    private static final Set<String> DUNGEONS = Set.of("chests/simple_dungeon", "chests/abandoned_mineshaft", "chests/stronghold_corridor",
        "chests/ancient_city", "chests/trial_chambers/reward", "chests/woodland_mansion");

    static void register() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            var id = key.location();
            if (!source.isBuiltin() || !id.getNamespace().equals("minecraft")) return;
            if (DUNGEONS.contains(id.getPath())) {
                table.withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(LootItemRandomChanceCondition.randomChance(.12f))
                    .add(LootItem.lootTableItem(Content.SOUL_FANG)).add(LootItem.lootTableItem(Content.SOUL_BRANCH))
                    .add(LootItem.lootTableItem(Content.RUIN_BLADE)).add(LootItem.lootTableItem(Content.NIGHT_CLAW)));
            }
            if (id.getPath().equals("chests/shipwreck_treasure")) {
                table.withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(2)).add(LootItem.lootTableItem(Content.TREASURE).setWeight(5))
                    .add(LootItem.lootTableItem(Content.SATCHEL)).add(LootItem.lootTableItem(Content.RUM).setWeight(3)));
            }
        });
    }
}
