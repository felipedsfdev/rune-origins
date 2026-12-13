package br.com.runeorigins;

import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Optional;

public final class BrewingHooks {
    public interface Brewer { boolean runeOrigins$zaun(); void runeOrigins$zaun(boolean value); }

    public static void register() {
        Holder<Potion> levitation = potion("levitation", MobEffects.LEVITATION, 340);
        Holder<Potion> haste = potion("haste", MobEffects.DIG_SPEED, 2700);
        Holder<Potion> absorption = potion("absorption", MobEffects.ABSORPTION, 2400);
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.addMix(Potions.AWKWARD, Content.VOID_CRYSTAL, levitation);
            builder.addMix(Potions.AWKWARD, Content.HEX_GEM, haste);
            builder.addMix(Potions.AWKWARD, Content.SPIRIT_PETAL, absorption);
        });
    }

    private static Holder<Potion> potion(String name, Holder<MobEffect> effect, int ticks) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, RuneOrigins.id(name), new Potion(name, new MobEffectInstance(effect, ticks, 1)));
    }

    static void access(Level level, BlockPos pos, boolean zaun) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof Brewer brewer) { brewer.runeOrigins$zaun(zaun); entity.setChanged(); }
    }

    public static boolean improved(Level level, BlockPos pos) { return level.getBlockState(pos).is(Content.CHEM_STAND); }
    public static boolean special(ItemStack stack) { return stack.is(Content.VOID_CRYSTAL) || stack.is(Content.HEX_GEM) || stack.is(Content.SPIRIT_PETAL); }

    public static MobEffectInstance strengthen(MobEffectInstance effect) {
        return effect.getAmplifier() >= 1 ? effect : new MobEffectInstance(effect.getEffect(), effect.getDuration(), 1, effect.isAmbient(), effect.isVisible(), effect.showIcon());
    }

    public static void strengthenPotion(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return;
        var effects = new ArrayList<MobEffectInstance>();
        contents.getAllEffects().forEach(effects::add);
        if (effects.isEmpty()) return;
        var boosted = new ArrayList<MobEffectInstance>();
        for (var effect : effects) if (effect.getAmplifier() == 0) boosted.add(strengthen(effect));
        if (boosted.isEmpty()) return;
        // Keep the base potion so vanilla can still extend it, make it splash, or turn it into a lingering potion.
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(contents.potion(), contents.customColor(), boosted));
    }
}
