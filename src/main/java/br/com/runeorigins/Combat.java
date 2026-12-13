package br.com.runeorigins;

import br.com.runeorigins.rune.RuneCombat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class Combat {
    private record Attack(Player player, Entity target, boolean natural, boolean forced) { }
    private record Mark(int hits, long until) { }
    private static final ThreadLocal<Attack> ATTACK = new ThreadLocal<>();
    private static final Map<LivingEntity, Map<UUID, Mark>> MARKS = new WeakHashMap<>();

    public static boolean begin(Player p, Entity target) {
        if (!(p instanceof ServerPlayer player) || !(target instanceof LivingEntity living)) return true;
        OriginState s = OriginState.of(p);
        if (!p.isCreative() && (s.phased || s.origin == Origin.ROBOT && s.limbs >= 4 || s.origin == Origin.NINJA && p.getMainHandItem().getItem() instanceof AxeItem)) return false;
        boolean natural = p.getAttackStrengthScale(.5f) > .9f && p.fallDistance > 0 && !p.onGround() && !p.onClimbable()
            && !p.isInWater() && !p.hasEffect(MobEffects.BLINDNESS) && !p.isPassenger() && !p.isSprinting();
        boolean forced = s.origin == Origin.NOXUS && p.getMainHandItem().getItem() instanceof AxeItem
            || s.origin == Origin.NINJA && WorldMechanics.light(player) <= 7;
        ATTACK.set(new Attack(p, target, natural, forced));
        return true;
    }

    public static void end() { ATTACK.remove(); }

    public static boolean critical(Entity attacker, Entity target) {
        Attack attack = ATTACK.get();
        return attack != null && attack.player == attacker && attack.target == target && (attack.natural || attack.forced);
    }

    public static boolean primaryMelee(ServerPlayer player, LivingEntity target, DamageSource source) {
        Attack attack = ATTACK.get();
        return attack != null && attack.player == player && attack.target == target
            && source.getDirectEntity() == player && source.is(DamageTypes.PLAYER_ATTACK);
    }

    public static boolean immune(LivingEntity target, DamageSource source) {
        if (target instanceof ServerPlayer player) {
            OriginState s = OriginState.of(player);
            if (s.origin == Origin.NINJA && source.is(DamageTypeTags.IS_FALL)) return true;
            if (passesThrough(player, source.getDirectEntity())) return true;
        }
        return !target.level().isClientSide() && source.getDirectEntity() instanceof RuneMob mob && mob.ownedBy(target) && mob.role() != RuneMob.Role.HEX_GOLEM;
    }

    private static boolean physical(Entity projectile) {
        return projectile instanceof AbstractArrow || projectile instanceof Snowball || projectile instanceof net.minecraft.world.entity.projectile.ThrownEgg
            || projectile instanceof RuneProjectile rune && rune.getType() == RuneProjectile.SHURIKEN;
    }

    public static boolean passesThrough(Entity entity, Entity projectile) {
        return entity instanceof Player player && OriginState.of(player).origin == Origin.UNDEAD && physical(projectile);
    }

    public static float damage(LivingEntity target, DamageSource source, float amount) {
        if (target.level().isClientSide()) return amount;
        if (target instanceof ServerPlayer p) {
            OriginState s = OriginState.of(p);
            if ((s.origin == Origin.ICE || s.origin == Origin.VASTAYA) && source.is(DamageTypeTags.IS_FIRE)) amount *= 1.65f;
            if (s.origin == Origin.ROBOT && source.is(DamageTypeTags.IS_FALL)) amount = Math.max(0, amount - 3) * 2;
        }
        if (RuneCombat.isRuneDamage(source) || !(source.getEntity() instanceof ServerPlayer p)) return amount;
        OriginState s = OriginState.of(p);
        var tool = p.getMainHandItem().getItem();
        boolean melee = source.getDirectEntity() == p && source.is(DamageTypes.PLAYER_ATTACK);
        Attack attack = ATTACK.get();
        boolean directAttack = melee && attack != null && attack.player == p && attack.target == target;
        if (directAttack && attack.forced && !attack.natural) amount *= 1.5f;
        if (s.darkin && (melee && (tool instanceof SwordItem || tool instanceof HoeItem || tool instanceof PickaxeItem) || source.getDirectEntity() instanceof AbstractArrow)) amount *= 1.75f;
        if (s.origin == Origin.PIRATE && target instanceof Drowned) amount *= 1.65f;
        if (s.origin == Origin.UNDEAD && s.souls >= 21) amount *= 2;
        if (s.origin == Origin.NINJA && melee && tool instanceof HoeItem) amount += 4;
        if (s.origin == Origin.VASTAYA && target instanceof Witch) amount *= 1.7f;
        if (s.origin == Origin.VASTAYA && s.ambush && directAttack) amount *= 1.8f;
        if (s.origin == Origin.VOID && source.getDirectEntity() != null) {
            Mark mark = MARKS.getOrDefault(target, Map.of()).get(p.getUUID());
            if (mark != null && mark.until >= Powers.now(p) && mark.hits + 1 >= markThreshold(s)) amount += 5 + 2 * s.evolution;
        }
        return amount;
    }

    public static void landed(LivingEntity target, DamageSource source, boolean hit) {
        if (!hit || target.level().isClientSide()) return;
        if (target instanceof ServerPlayer p) {
            OriginState s = OriginState.of(p);
            if (source.getEntity() instanceof LivingEntity) s.lastCombat = Powers.now(p);
            if (s.origin == Origin.ROBOT && p.isAlive()) damageLimbs(p, s);
        }
        if (RuneCombat.isRuneDamage(source) || !(source.getEntity() instanceof ServerPlayer p)) return;
        OriginState s = OriginState.of(p);
        long now = Powers.now(p);
        s.lastCombat = now;
        boolean melee = source.getDirectEntity() == p && source.is(DamageTypes.PLAYER_ATTACK);
        Attack attack = ATTACK.get();
        if (melee && attack != null && attack.target == target && attack.player == p && attack.forced && !attack.natural) p.crit(target);
        switch (s.origin) {
            case PIRATE -> {
                if (melee && p.getRandom().nextFloat() < .14f) steal(target);
                if (melee && p.getRandom().nextFloat() < .19f) target.spawnAtLocation(Content.TREASURE);
            }
            case UNDEAD -> {
                if (s.soulStrike && melee) {
                    s.soulStrike = false;
                    p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + Math.min(12, 2 + target.getMaxHealth() * .2f)));
                    Powers.pulse(p, ParticleTypes.SOUL, 19);
                }
            }
            case VOID -> {
                Map<UUID, Mark> marks = MARKS.computeIfAbsent(target, key -> new HashMap<>());
                Mark mark = marks.get(p.getUUID());
                int count = mark == null || mark.until < now ? 1 : mark.hits + 1;
                if (count >= markThreshold(s)) {
                    marks.remove(p.getUUID());
                    Powers.effect(target, MobEffects.GLOWING, 150, 0);
                    Powers.effect(p, MobEffects.MOVEMENT_SPEED, 105, 1);
                    Powers.pulse(p, ParticleTypes.REVERSE_PORTAL, 20);
                } else marks.put(p.getUUID(), new Mark(count, now + 220));
            }
            case ICE -> { if (melee) Powers.effect(target, MobEffects.MOVEMENT_SLOWDOWN, 85, critical(p, target) ? 1 : 0); }
            case VASTAYA -> { if (melee && s.ambush) { s.ambush = false; p.removeEffect(MobEffects.INVISIBILITY); } }
            case ROBOT -> {
                s.rust = Math.min(100, s.rust + 1);
                if (s.impact && critical(p, target) && target.isAlive()) { s.impact = false; WorldMechanics.delayImpact(p, target); }
            }
            default -> { }
        }
    }

    private static int markThreshold(OriginState s) { return s.evolution >= 2 ? 3 : 4; }

    private static void damageLimbs(ServerPlayer p, OriginState s) {
        while (s.limbs < 4 && p.getHealth() <= switch (s.limbs) { case 0 -> 30; case 1 -> 20; case 2 -> 10; default -> 2; }) {
            int offset = s.limbs % 2 == 0 ? 0 : 1;
            RuneMob.summon(RuneMob.Role.LIMB, p.serverLevel(), p.blockPosition().offset(offset, 0, 0), p, 600);
            s.limbs++;
            Powers.updateBody(p, s);
        }
    }

    public static boolean allowDeath(LivingEntity entity, DamageSource source, float damage) {
        if (entity instanceof RuneMob dummy && dummy.role() == RuneMob.Role.DUMMY) { dummy.setHealth(dummy.getMaxHealth()); return false; }
        if (!(entity instanceof ServerPlayer p)) return true;
        OriginState s = OriginState.of(p);
        if (s.origin != Origin.UNDEAD || s.souls < 41 || source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return true;
        s.souls = 0;
        s.soulLock = Powers.now(p) + 2400;
        Powers.allowFlight(p, s, false);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        Powers.effect(p, MobEffects.DAMAGE_RESISTANCE, 100, 3);
        Powers.pulse(p, ParticleTypes.SOUL_FIRE_FLAME, 85);
        Powers.message(p, "Renascido no local. Coleta de almas bloqueada por dois minutos.");
        return false;
    }

    public static void dying(ServerPlayer p, DamageSource source) {
        OriginState s = OriginState.of(p);
        if (s.origin == Origin.VOID && source.getEntity() instanceof RuneMob mob && mob.role() == RuneMob.Role.JAX) s.evolution = Math.max(0, s.evolution - 1);
        if (s.origin != Origin.PIRATE) return;
        for (List<ItemStack> compartment : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack stack : compartment) if (stack.is(Content.SATCHEL) && s.savedSatchel.isEmpty()) s.savedSatchel = stack.copyWithCount(1);
        }
        ItemStack carried = p.containerMenu.getCarried();
        if (s.savedSatchel.isEmpty() && carried.is(Content.SATCHEL)) s.savedSatchel = carried.copyWithCount(1);
        p.containerMenu.setCarried(ItemStack.EMPTY);
        p.getInventory().clearContent();
    }

    public static void kill(ServerLevel world, Entity killer, LivingEntity target) {
        if (!(killer instanceof ServerPlayer p)) return;
        OriginState s = OriginState.of(p);
        long now = Powers.now(p);
        if (target instanceof RuneMob rune && rune.role() == RuneMob.Role.JAX) s.jaxVictory = true;
        if (s.origin == Origin.UNDEAD && target instanceof Villager villager) {
            var transformed = EntityType.ZOMBIE_VILLAGER.create(world);
            if (transformed != null) {
                transformed.moveTo(villager.position(), villager.getYRot(), villager.getXRot());
                transformed.setVillagerData(villager.getVillagerData());
                transformed.setVillagerXp(villager.getVillagerXp());
                transformed.setCustomName(villager.getCustomName());
                transformed.setPersistenceRequired();
                world.addFreshEntity(transformed);
            }
        }
        if (!enemy(p, target)) return;
        if (s.darkin) {
            long phase = s.cooldowns[1];
            Powers.reset(p);
            s.cooldowns[1] = phase > now ? Math.max(now + 300, phase - 400) : 0;
            p.heal(6);
        }
        if (s.origin == Origin.UNDEAD && now >= s.soulLock) {
            boolean eater = target instanceof RuneMob rune && rune.role() == RuneMob.Role.SOUL_EATER;
            boolean blocked = !eater && !world.getEntitiesOfClass(RuneMob.class, p.getBoundingBox().inflate(24), mob -> mob.role() == RuneMob.Role.SOUL_EATER && mob.isAlive()).isEmpty();
            if (!blocked) { s.souls = Math.min(50, s.souls + (eater ? 12 : critical(p, target) ? 2 : 1)); s.lastSoul = now; }
        }
        if (s.origin == Origin.VOID || s.origin == Origin.VASTAYA) {
            if (s.origin == Origin.VOID) s.voidKills++;
            p.getFoodData().eat(3, .65f);
        }
        if (s.origin == Origin.NOXUS) {
            p.heal(1);
            Powers.effect(p, MobEffects.ABSORPTION, 220, 0);
            for (LivingEntity ally : nearby(p, 10)) if (allied(p, ally)) Powers.effect(ally, MobEffects.DAMAGE_BOOST, 180, 0);
        }
        RuneNetwork.sync(p);
    }

    public static boolean enemy(ServerPlayer p, LivingEntity entity) {
        return !allied(p, entity) && (entity instanceof Monster || entity instanceof Player || entity instanceof RuneMob mob && mob.hostile());
    }

    public static boolean allied(ServerPlayer p, LivingEntity entity) {
        return entity == p || p.isAlliedTo(entity) || entity instanceof RuneMob mob && mob.ownedBy(p)
            || entity instanceof ServerPlayer ally && OriginState.of(ally).origin == OriginState.of(p).origin;
    }

    public static List<LivingEntity> nearby(ServerPlayer p, double distance) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(distance), entity -> entity != p && entity.isAlive());
    }

    public static boolean conceal(LivingEntity hunter, LivingEntity target) {
        if (!(target instanceof ServerPlayer p)) return false;
        OriginState s = OriginState.of(p);
        return hunter instanceof Mob && (s.charmUntil > Powers.now(p) || s.origin == Origin.UNDEAD && (hunter instanceof Zombie || hunter instanceof AbstractSkeleton));
    }

    public static void steal(LivingEntity target) {
        List<ItemStack> choices = new ArrayList<>();
        if (target instanceof Player p) {
            for (List<ItemStack> inventory : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand))
                for (ItemStack stack : inventory) if (!stack.isEmpty()) choices.add(stack);
        } else {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = target.getItemBySlot(slot);
                if (!stack.isEmpty()) choices.add(stack);
            }
        }
        if (!choices.isEmpty()) target.spawnAtLocation(choices.get(target.getRandom().nextInt(choices.size())).split(1));
    }

    public static boolean reflect(Entity target, Projectile projectile) {
        if (!(target instanceof LivingEntity wearer) || !wearer.getItemBySlot(EquipmentSlot.CHEST).is(Content.REFLECT_CHEST) || projectile.getOwner() == wearer) return false;
        Vec3Tools.reflect(wearer, projectile);
        return true;
    }

    private static class Vec3Tools {
        static void reflect(LivingEntity wearer, Projectile projectile) {
            var velocity = projectile.getDeltaMovement().scale(-1.08);
            if (velocity.lengthSqr() < .001) velocity = wearer.getLookAngle().scale(.7);
            projectile.setOwner(wearer);
            projectile.setDeltaMovement(velocity);
            projectile.setPos(projectile.position().add(velocity.normalize().scale(.45)));
            projectile.hasImpulse = true;
            wearer.getItemBySlot(EquipmentSlot.CHEST).hurtAndBreak(1, wearer, EquipmentSlot.CHEST);
        }
    }
}
