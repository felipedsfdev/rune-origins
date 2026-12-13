package br.com.runeorigins.rune;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class RuneRegistry {
    public static final class Rune {
        private final String id;
        private final Item icon;
        private final Supplier<? extends RuneBehavior> behavior;

        private Rune(String id, Item icon, Supplier<? extends RuneBehavior> behavior) {
            this.id = id;
            this.icon = icon;
            this.behavior = behavior;
        }

        public String id() { return id; }
        public Item icon() { return icon; }
        public Component title() { return Component.translatable("rune.runeorigins." + id); }
        public Component description() { return Component.translatable("rune.runeorigins." + id + ".description"); }
        public Component details(double attackSpeedPerStack) {
            String key = "rune.runeorigins." + id + ".details";
            if (this != LETHAL_TEMPO) return Component.translatable(key);
            var format = NumberFormat.getNumberInstance();
            return Component.translatable(key, format.format(attackSpeedPerStack), format.format(attackSpeedPerStack * LethalTempo.MAX_STACKS));
        }

        RuneBehavior createBehavior() { return behavior.get(); }
    }

    private static final Map<String, Rune> RUNES = new LinkedHashMap<>();
    private static final Rune LETHAL_TEMPO;

    static {
        register("electrocute", Items.LIGHTNING_ROD, Electrocute::new);
        LETHAL_TEMPO = register("lethal_tempo", Items.GOLDEN_SWORD, LethalTempo::new);
        register("grasp", Items.WITHER_ROSE, Grasp::new);
        register("guardian", Items.SHIELD, Guardian::new);
        register("fleet_footwork", Items.FEATHER, FleetFootwork::new);
        register("aery", Items.AMETHYST_SHARD, Aery::new);
    }

    private static Rune register(String id, Item icon, Supplier<? extends RuneBehavior> behavior) {
        Rune rune = new Rune(id, icon, behavior);
        if (RUNES.putIfAbsent(id, rune) != null) {
            throw new IllegalStateException("Duplicate rune: " + id);
        }
        return rune;
    }

    public static List<Rune> all() { return List.copyOf(RUNES.values()); }
    public static Rune byId(String id) { return RUNES.get(id); }

    private RuneRegistry() { }
}
