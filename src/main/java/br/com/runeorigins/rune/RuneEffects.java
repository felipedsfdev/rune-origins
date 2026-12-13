package br.com.runeorigins.rune;

import br.com.runeorigins.RuneOrigins;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class RuneEffects {
    private static final int ABSORPTION_DURATION = RuneBehavior.seconds(120);
    private static final int GUARDIAN_HEALTH = 10;
    private static final int AERY_HEALTH = 2;
    private static final Holder<MobEffect> GUARDIAN = registerShield("guardian_shield", GUARDIAN_HEALTH, 0xd3aa60);
    private static final Holder<MobEffect> AERY = registerShield("aery_shield", AERY_HEALTH, 0xc6a6ff);

    private static final class Shield extends MobEffect {
        private Shield(int color) { super(MobEffectCategory.BENEFICIAL, color); }
    }

    private static final class AppliedEffect extends MobEffectInstance {
        private AppliedEffect(Holder<MobEffect> effect, int duration) { super(effect, duration); }
    }

    private static Holder<MobEffect> registerShield(String name, int amount, int color) {
        ResourceLocation id = RuneOrigins.id(name);
        MobEffect shield = new Shield(color).addAttributeModifier(Attributes.MAX_ABSORPTION, id, amount,
            AttributeModifier.Operation.ADD_VALUE);
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id, shield);
    }

    public static void register() { }

    public static boolean isRuneEffect(MobEffectInstance effect) { return effect instanceof AppliedEffect; }

    static boolean apply(LivingEntity target, Holder<MobEffect> effect, int duration, ServerPlayer source) {
        return target.addEffect(new AppliedEffect(effect, duration), source);
    }

    static void guardian(ServerPlayer target) { absorb(target, GUARDIAN, GUARDIAN_HEALTH, target); }
    static void aery(LivingEntity target, ServerPlayer source) { absorb(target, AERY, AERY_HEALTH, source); }

    private static void absorb(LivingEntity target, Holder<MobEffect> effect, int amount, ServerPlayer source) {
        boolean refreshing = target.hasEffect(effect);
        if (apply(target, effect, ABSORPTION_DURATION, source) || refreshing) {
            float current = target.getAbsorptionAmount();
            target.setAbsorptionAmount(refreshing ? Math.max(current, amount) : current + amount);
        }
    }

    static void attribute(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id, double amount,
                          AttributeModifier.Operation operation) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        var current = instance.getModifier(id);
        if (amount == 0) {
            if (current != null) instance.removeModifier(id);
        } else if (current == null || current.amount() != amount) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private RuneEffects() { }
}
