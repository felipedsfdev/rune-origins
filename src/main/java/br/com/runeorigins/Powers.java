package br.com.runeorigins;

import br.com.runeorigins.rune.RuneSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import virtuoel.pehkui.api.ScaleTypes;

import java.util.Arrays;
import java.util.List;

public final class Powers {
    static final long SECOND = 20;
    private static final ResourceLocation BODY = RuneOrigins.id("body");
    private static final ResourceLocation SPRINT = RuneOrigins.id("sprint");
    private static final ResourceLocation TOOL_SPEED = RuneOrigins.id("tool_speed");
    private static final ResourceLocation STABILITY = RuneOrigins.id("stability");
    private static final ResourceLocation SKATE = RuneOrigins.id("skate");
    private static final List<Holder<MobEffect>> CHEMICAL_EFFECTS = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST,
        MobEffects.REGENERATION, MobEffects.NIGHT_VISION, MobEffects.DAMAGE_RESISTANCE, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN,
        MobEffects.CONFUSION, MobEffects.BLINDNESS, MobEffects.HUNGER, MobEffects.WITHER, MobEffects.LEVITATION);

    public static long now(ServerPlayer player) { return player.server.overworld().getGameTime(); }

    public static void choose(ServerPlayer player, Origin origin) {
        OriginState state = OriginState.of(player);
        endPhase(player);
        allowFlight(player, state, false);
        OriginState fresh = new OriginState();
        fresh.origin = origin;
        fresh.lastCombat = fresh.lastSoul = fresh.lastTech = fresh.lastRust = now(player);
        fresh.chemistry = fresh.chemicalMax;
        state.read(fresh.write(player.registryAccess()), player.registryAccess());
        if (origin == Origin.NINJA) {
            ItemStack bandana = new ItemStack(Items.CHAINMAIL_HELMET);
            if (player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) player.setItemSlot(EquipmentSlot.HEAD, bandana);
            else give(player, bandana);
        }
        updateBody(player, state);
        player.setHealth(player.getMaxHealth());
        WorldMechanics.initialSpawn(player);
        WorldMechanics.unlockRecipes(player);
        player.sendSystemMessage(Component.literal("Origem escolhida: " + origin.title));
        RuneNetwork.sync(player);
        RuneSelection.afterOrigin(player);
    }

    public static void copy(ServerPlayer old, ServerPlayer player, boolean alive) {
        OriginState state = OriginState.of(player);
        state.phased = false;
        if (!alive) {
            state.darkin = state.ambush = state.soulStrike = state.impact = false;
            state.sprintUntil = state.iceUntil = state.charmUntil = state.hackUntil = 0;
            state.hackedKeys = state.limbs = state.heat = 0;
            state.lastCombat = now(player);
            if (!state.savedSatchel.isEmpty()) {
                give(player, state.savedSatchel);
                state.savedSatchel = ItemStack.EMPTY;
            }
        }
        updateBody(player, state);
        if (!alive) player.setHealth(player.getMaxHealth());
    }

    public static void activate(ServerPlayer player, int slot) {
        OriginState s = OriginState.of(player);
        long now = now(player);
        if (slot >= s.origin.abilities.length || !player.isAlive() || s.cooldowns[slot] > now || s.phased || player.isSpectator()
            || (s.origin == Origin.ROBOT && s.limbs >= 4)) return;
        ServerLevel world = player.serverLevel();
        int cooldown = switch (s.origin) {
            case DARKIN -> {
                if (slot == 2) {
                    if (!s.altar) { message(player, "O altar ainda não despertou seu poder."); yield 0; }
                    setDarkin(player, !s.darkin);
                    yield 3;
                }
                if (!s.darkin) yield 0;
                if (slot == 1) {
                    if (player.isCreative()) yield 0;
                    s.phaseUntil = now + 60;
                    s.phased = true;
                    s.phaseMode = player.gameMode.getGameModeForPlayer().getId();
                    player.setGameMode(GameType.SPECTATOR);
                    yield 55;
                }
                pulse(player, ParticleTypes.SWEEP_ATTACK, 22);
                for (LivingEntity target : Combat.nearby(player, 5)) if (!Combat.allied(player, target)) target.hurt(player.damageSources().playerAttack(player), 10);
                yield 22;
            }
            case PIRATE -> {
                if (slot == 0) drink(player);
                else WorldMechanics.fireball(player);
                yield slot == 0 ? 48 : 30;
            }
            case UNDEAD -> {
                s.soulStrike = true;
                pulse(player, ParticleTypes.SOUL, 20);
                yield 24;
            }
            case VOID -> {
                for (int i = 0; i < 3 + s.evolution; i++) RuneMob.summon(RuneMob.Role.ENDERFISH, world, player.blockPosition().offset(i % 3 - 1, 0, i / 3), player, 700);
                pulse(player, ParticleTypes.PORTAL, 36);
                yield 42;
            }
            case NINJA -> {
                launch(player, 1.03);
                effect(player, MobEffects.INVISIBILITY, 100, 0);
                pulse(player, ParticleTypes.SMOKE, 24);
                yield 23;
            }
            case HEX -> {
                if (!hasJetArmor(player)) { message(player, "Equipe uma peça de armadura de ferro, ouro ou diamante."); yield 0; }
                launch(player, 1.35);
                effect(player, MobEffects.SLOW_FALLING, 160, 0);
                pulse(player, ParticleTypes.ELECTRIC_SPARK, 30);
                yield 25;
            }
            case ZAUN -> {
                switch (slot) {
                    case 0 -> effect(player, CHEMICAL_EFFECTS.get(player.getRandom().nextInt(CHEMICAL_EFFECTS.size())), 220, 1);
                    case 1 -> WorldMechanics.cloud(player);
                    case 2 -> {
                        if (s.injection != 0 && now - s.injection < 2400) s.chemicalMax = Math.max(300, s.chemicalMax - 160);
                        s.injection = now;
                        s.chemistry = Math.min(s.chemistry, s.chemicalMax);
                        effect(player, MobEffects.MOVEMENT_SPEED, 140, 1);
                        effect(player, MobEffects.DAMAGE_BOOST, 140, 1);
                        if (player.getRandom().nextBoolean()) player.hurt(player.damageSources().magic(), 3);
                        player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() / 2);
                    }
                    case 3 -> { for (LivingEntity target : Combat.nearby(player, 7)) target.removeAllEffects(); }
                }
                pulse(player, ParticleTypes.SNEEZE, 24);
                yield slot == 2 ? 60 : slot == 3 ? 40 : 25;
            }
            case ROBOT -> {
                if (slot == 0) { s.sprintUntil = now + 200; effect(player, MobEffects.MOVEMENT_SPEED, 200, 3); }
                else s.impact = true;
                yield slot == 0 ? 55 : 22;
            }
            case NOXUS -> {
                if (slot == 2) effect(player, MobEffects.BAD_OMEN, 120000, 0);
                else {
                    effect(player, MobEffects.DAMAGE_RESISTANCE, 220, 0);
                    effect(player, slot == 0 ? MobEffects.DAMAGE_BOOST : MobEffects.MOVEMENT_SPEED, 220, 0);
                }
                yield slot == 2 ? 240 : 34;
            }
            case ICE -> { s.iceUntil = now + 240; yield 42; }
            case YORDLE -> {
                if (slot == 0) {
                    s.charmUntil = now + 160;
                    for (LivingEntity target : Combat.nearby(player, 20)) if (target instanceof Mob mob && mob.getTarget() == player) mob.setTarget(null);
                    pulse(player, ParticleTypes.HEART, 21);
                } else if (slot == 1) {
                    for (LivingEntity target : Combat.nearby(player, 9)) if (target instanceof Animal animal && animal.getAge() == 0 && !animal.isInLove()) animal.setInLove(player);
                    pulse(player, ParticleTypes.HEART, 28);
                } else if (slot == 2) RuneMob.summon(RuneMob.Role.HEAL_TOWER, world, player.blockPosition(), player, 360);
                else {
                    openBag(player);
                    yield 1;
                }
                yield slot == 1 ? 85 : 40;
            }
            case VASTAYA -> {
                if (slot == 0) { s.ambush = true; effect(player, MobEffects.INVISIBILITY, 100, 0); }
                else for (LivingEntity target : Combat.nearby(player, 8)) if (slot == 2 || !Combat.allied(player, target))
                    effect(target, slot == 1 ? MobEffects.MOVEMENT_SLOWDOWN : MobEffects.GLOWING, slot == 1 ? 90 : 200, slot == 1 ? 7 : 0);
                pulse(player, ParticleTypes.HAPPY_VILLAGER, 20);
                yield slot == 2 ? 22 : 30;
            }
            case NONE -> 0;
        };
        if (cooldown > 0) s.cooldowns[slot] = now + cooldown * SECOND;
        RuneNetwork.sync(player);
    }

    public static void tick(ServerPlayer p) {
        OriginState s = OriginState.of(p);
        long now = now(p);
        double travel = s.lastPosition == null ? 0 : p.position().subtract(s.lastPosition).horizontalDistanceSqr();
        s.lastPosition = p.position();
        if (p.tickCount % 20 == 0) RuneNetwork.sync(p);
        if (s.origin == Origin.NONE || !p.isAlive()) return;
        if (s.phased && now >= s.phaseUntil) endPhase(p);
        if (p.isSpectator() || p.isCreative()) return;
        if (s.origin != Origin.NINJA && s.origin != Origin.YORDLE && s.origin != Origin.PIRATE && s.origin != Origin.NOXUS && s.origin != Origin.ROBOT) {
            if (p.tickCount % 10 == 0) checkEquipment(p);
        } else checkEquipment(p);
        if (p.tickCount % 10 == 0) updateBody(p, s);
        if (p.isUsingItem() && !canUse(p, p.getUseItem())) p.stopUsingItem();
        switch (s.origin) {
            case DARKIN -> tickDarkin(p, s, now);
            case PIRATE -> tickPirate(p, s, now);
            case UNDEAD -> tickUndead(p, s, now);
            case VOID -> tickVoid(p, s);
            case NINJA -> tickNinja(p);
            case HEX -> tickHex(p, s, now);
            case ZAUN -> tickZaun(p, s, now);
            case ROBOT -> tickRobot(p, s, now, travel);
            case NOXUS -> tickNoxus(p, s, now);
            case ICE -> tickIce(p, s, now);
            case YORDLE -> {
                if (p.isInWater() && !p.isPassenger() && !p.isFallFlying() && !p.isShiftKeyDown() && p.getDeltaMovement().y < .08) {
                    p.setDeltaMovement(p.getDeltaMovement().x, .085, p.getDeltaMovement().z);
                    p.hurtMarked = true;
                }
            }
            case VASTAYA -> {
                if (p.tickCount % 20 == 0) effect(p, MobEffects.HERO_OF_THE_VILLAGE, 80, 0);
                if (p.tickCount % 40 == 0 && WorldMechanics.inForeignStructure(p)) {
                    effect(p, MobEffects.WEAKNESS, 85, 0);
                    effect(p, MobEffects.MOVEMENT_SLOWDOWN, 85, 0);
                }
            }
            default -> { }
        }
        if (s.origin == Origin.HEX || s.origin == Origin.YORDLE) WorldMechanics.techGear(p);
        if (p.tickCount % 20 == 0) WorldMechanics.discover(p);
    }

    private static void tickDarkin(ServerPlayer p, OriginState s, long now) {
        if (!s.darkin || p.tickCount % 20 != 0) return;
        effect(p, MobEffects.MOVEMENT_SPEED, 50, 1);
        effect(p, MobEffects.WITHER, 91, 0);
        if (now - s.darkSince >= 500) {
            effect(p, MobEffects.CONFUSION, 100, 0);
            effect(p, MobEffects.BLINDNESS, 65, 0);
        }
    }

    private static void tickPirate(ServerPlayer p, OriginState s, long now) {
        if (p.isEyeInFluid(FluidTags.WATER)) {
            p.setAirSupply(0);
            if (p.tickCount % 20 == 0) p.hurt(p.damageSources().drown(), 2);
        }
        if (p.tickCount % 20 != 0) return;
        if (p.getInventory().items.stream().anyMatch(stack -> stack.getCount() >= 64 && Content.isIngot(stack))) {
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, 55, 1);
            if (p.tickCount % 40 == 0) p.hurt(p.damageSources().generic(), 1);
        }
    }

    private static void tickUndead(ServerPlayer p, OriginState s, long now) {
        if (p.tickCount % 20 == 0) {
            if (p.level().isDay() && !p.level().isRainingAt(p.blockPosition()) && p.level().canSeeSky(p.blockPosition().above()) && !umbrella(p)) p.igniteForSeconds(3);
            if (s.souls > 0 && now - s.lastSoul >= 500) {
                int lost = (int) Math.min(s.souls, (now - s.lastSoul - 400) / 100);
                s.souls -= lost;
                s.lastSoul += 100L * lost;
            }
            if (s.souls >= 1) effect(p, MobEffects.DAMAGE_BOOST, 60, 0);
            if (s.souls >= 11) {
                effect(p, MobEffects.MOVEMENT_SPEED, 60, 0);
                effect(p, MobEffects.JUMP, 60, 0);
            }
        }
        allowFlight(p, s, s.souls >= 31);
    }

    private static void tickVoid(ServerPlayer p, OriginState s) {
        if (p.tickCount % 20 != 0) return;
        p.causeFoodExhaustion(s.evolution == 0 ? .36f : .20f);
        if (WorldMechanics.light(p) >= 11 && s.evolution < 3) effect(p, MobEffects.WEAKNESS, 45, s.evolution == 0 ? 1 : 0);
        if (s.evolution >= 2) effect(p, MobEffects.NIGHT_VISION, 240, 0);
        if (s.evolution >= 3) effect(p, MobEffects.DAMAGE_RESISTANCE, 55, 0);
    }

    private static void tickNinja(ServerPlayer p) {
        if (p.horizontalCollision && !p.onGround() && !p.isInWater()) {
            Vec3 velocity = p.getDeltaMovement();
            if (!p.isShiftKeyDown() && velocity.y < .17) {
                p.setDeltaMovement(velocity.x, .18, velocity.z);
                p.hurtMarked = true;
            }
            p.resetFallDistance();
            effect(p, MobEffects.JUMP, 8, 2);
        }
        if (p.tickCount % 20 != 0) return;
        effect(p, MobEffects.NIGHT_VISION, 260, 0);
        if (WorldMechanics.light(p) >= 13) {
            effect(p, MobEffects.WEAKNESS, 48, 0);
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, 48, 0);
        }
        WorldMechanics.spiritTree(p);
    }

    private static void tickHex(ServerPlayer p, OriginState s, long now) {
        if (now - s.lastTech < 200) return;
        s.lastTech = now;
        if (!consume(p, Items.REDSTONE, 1)) p.hurt(p.damageSources().magic(), 1);
    }

    private static void tickZaun(ServerPlayer p, OriginState s, long now) {
        if (s.chemistry > 0) s.chemistry--;
        if (p.tickCount % 20 != 0) return;
        p.causeFoodExhaustion(.32f);
        if (s.chemistry < 160) {
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, 55, 1);
            if (s.chemistry < 80) effect(p, MobEffects.CONFUSION, 115, 1);
            if (s.chemistry == 0) effect(p, MobEffects.BLINDNESS, 45, 1);
        }
        if (s.chemicalMax < 1200 && now - s.injection > 4800 && p.tickCount % 200 == 0) s.chemicalMax = Math.min(1200, s.chemicalMax + 20);
    }

    private static void tickRobot(ServerPlayer p, OriginState s, long now, double travel) {
        if (s.hackUntil <= now) s.hackedKeys = 0;
        if (s.sprintUntil != 0 && s.sprintUntil <= now) {
            s.sprintUntil = 0;
            effect(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 7);
        } else if (s.sprintUntil > now && p.tickCount % 15 == 0 && travel > .005 && travel < 16) {
            p.spawnAtLocation(Items.REDSTONE);
            pulse(p, ParticleTypes.ELECTRIC_SPARK, 9);
        }
        if (s.limbs >= 4) {
            p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
            p.hurtMarked = true;
        }
        if (p.tickCount % 20 != 0) return;
        boolean wet = p.isInWater() || (!umbrella(p) && p.level().isRainingAt(p.blockPosition()));
        if (wet) { p.hurt(p.damageSources().drown(), 2); s.rust = Math.min(100, s.rust + 3); }
        else if (travel > .003 && travel < 16 && now - s.lastRust >= 80) {
            s.lastRust = now;
            s.rust = Math.min(100, s.rust + 1);
        }
        if (s.rust >= 30) effect(p, MobEffects.MOVEMENT_SLOWDOWN, 45, s.rust >= 70 ? 1 : 0);
        if (s.rust >= 55) effect(p, MobEffects.DIG_SLOWDOWN, 48, s.rust >= 90 ? 2 : 0);
        if (s.rust >= 80) effect(p, MobEffects.WEAKNESS, 48, 0);
        WorldMechanics.robotLight(p);
    }

    private static void tickNoxus(ServerPlayer p, OriginState s, long now) {
        if (p.tickCount % 20 != 0) return;
        long peace = now - s.lastCombat;
        if (peace >= 2400) effect(p, MobEffects.WEAKNESS, 50, 0);
        if (peace >= 3600) effect(p, MobEffects.MOVEMENT_SLOWDOWN, 50, 0);
        if (peace >= 4800) effect(p, MobEffects.BLINDNESS, 50, 0);
        WorldMechanics.banner(p);
    }

    private static void tickIce(ServerPlayer p, OriginState s, long now) {
        if (s.iceUntil > now && p.tickCount % 3 == 0) WorldMechanics.freezeSteps(p);
        if (p.tickCount % 20 != 0) return;
        boolean warm = p.level().getBiome(p.blockPosition()).value().getBaseTemperature() >= 1.0f || p.level().dimensionType().ultraWarm();
        s.heat = warm && !Content.useCoolingCharge(p) ? Math.min(100, s.heat + 5) : Math.max(0, s.heat - 12);
        if (s.heat >= 25) effect(p, MobEffects.WEAKNESS, 50, s.heat >= 65 ? 1 : 0);
        if (s.heat >= 55) effect(p, MobEffects.DIG_SLOWDOWN, 50, 0);
        if (s.heat >= 80) p.hurt(p.damageSources().onFire(), 1);
    }

    public static boolean canMine(Player p) {
        ItemStack tool = p.getMainHandItem();
        OriginState s = OriginState.of(p);
        if (p.isCreative()) return true;
        if (s.origin == Origin.ROBOT && s.limbs >= 4) return false;
        if (!(tool.getItem() instanceof PickaxeItem pick)) return true;
        if (s.origin == Origin.HEX && (pick.getTier() == net.minecraft.world.item.Tiers.WOOD || pick.getTier() == net.minecraft.world.item.Tiers.STONE || pick.getTier() == net.minecraft.world.item.Tiers.GOLD)) return false;
        return s.origin != Origin.YORDLE || (pick.getTier() != net.minecraft.world.item.Tiers.DIAMOND && pick.getTier() != net.minecraft.world.item.Tiers.NETHERITE);
    }

    public static boolean canUse(Player p, ItemStack stack) {
        if (p.isCreative()) return true;
        OriginState s = OriginState.of(p);
        if (s.origin == Origin.ROBOT && s.limbs >= 4 && !stack.is(Content.ROBOT_PART) && !stack.is(Content.OIL)) return false;
        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) {
            if (s.origin == Origin.PIRATE || s.origin == Origin.NINJA || s.origin == Origin.NOXUS) return false;
        }
        if (stack.getItem() instanceof ShieldItem && s.origin == Origin.PIRATE) return false;
        if (stack.getItem() instanceof PotionItem && !(stack.getItem() instanceof net.minecraft.world.item.ThrowablePotionItem) && s.origin == Origin.NOXUS) return false;
        if (stack.get(net.minecraft.core.component.DataComponents.FOOD) != null) {
            if (s.origin == Origin.UNDEAD) return stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE);
            if (s.origin == Origin.ROBOT) return Content.mineral(stack) > 0;
        }
        return permittedArmor(s.origin, stack, p.getEquipmentSlotForItem(stack));
    }

    private static void checkEquipment(ServerPlayer p) {
        Origin origin = OriginState.of(p).origin;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            ItemStack stack = p.getItemBySlot(slot);
            if (!permittedArmor(origin, stack, slot)) {
                p.setItemSlot(slot, ItemStack.EMPTY);
                give(p, stack);
                message(p, "Sua origem não pode vestir essa armadura.");
            }
        }
    }

    public static boolean permittedArmor(Origin origin, ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty() || slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return true;
        if (origin == Origin.YORDLE) return slot == EquipmentSlot.HEAD || Content.isRetractable(stack);
        if (origin != Origin.NINJA || !(stack.getItem() instanceof ArmorItem armor)) return true;
        var material = armor.getMaterial();
        return material == net.minecraft.world.item.ArmorMaterials.LEATHER || material == net.minecraft.world.item.ArmorMaterials.CHAIN;
    }

    private static boolean hasJetArmor(Player p) {
        for (ItemStack stack : p.getArmorSlots()) if (stack.getItem() instanceof ArmorItem armor) {
            var material = armor.getMaterial();
            if (material == net.minecraft.world.item.ArmorMaterials.IRON || material == net.minecraft.world.item.ArmorMaterials.GOLD || material == net.minecraft.world.item.ArmorMaterials.DIAMOND) return true;
        }
        return false;
    }

    static void updateBody(ServerPlayer p, OriginState s) {
        float scale = s.origin == Origin.YORDLE ? 1f / 1.8f : s.origin == Origin.ROBOT ? 2.5f / 1.8f : 1f;
        var data = ScaleTypes.BASE.getScaleData(p);
        if (Math.abs(data.getTargetScale() - scale) > .001f) data.setTargetScale(scale);
        modifier(p, Attributes.MAX_HEALTH, BODY, s.origin == Origin.ROBOT ? switch (s.limbs) { case 0 -> 20; case 1 -> 10; case 2 -> 0; case 3 -> -10; default -> -18; } : 0,
            AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.KNOCKBACK_RESISTANCE, STABILITY, s.origin == Origin.ROBOT ? .5 : 0, AttributeModifier.Operation.ADD_VALUE);
        modifier(p, Attributes.MOVEMENT_SPEED, SPRINT, s.origin == Origin.PIRATE && p.isSprinting() ? -.23f : s.origin == Origin.ROBOT && s.limbs >= 4 ? -1f : 0,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modifier(p, Attributes.MOVEMENT_SPEED, SKATE, s.origin == Origin.ICE && p.level().getBlockState(p.getOnPos()).is(net.minecraft.tags.BlockTags.ICE) ? .29 : 0,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        ItemStack tool = p.getMainHandItem();
        modifier(p, Attributes.ATTACK_SPEED, TOOL_SPEED, s.darkin && tool.getItem() instanceof PickaxeItem ? 2.2 : s.origin == Origin.NINJA && tool.getItem() instanceof SwordItem ? .8 : 0,
            AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void modifier(LivingEntity entity, Holder<Attribute> key, ResourceLocation id, double value, AttributeModifier.Operation operation) {
        var attribute = entity.getAttribute(key);
        if (attribute == null) return;
        AttributeModifier old = attribute.getModifier(id);
        if (old != null && old.amount() == value) return;
        if (old != null) attribute.removeModifier(id);
        if (value != 0) attribute.addTransientModifier(new AttributeModifier(id, value, operation));
    }

    static void allowFlight(ServerPlayer p, OriginState s, boolean allow) {
        if (s.flight == allow) return;
        s.flight = allow;
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().mayfly = allow;
            if (!allow) p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
    }

    public static void setDarkin(ServerPlayer p, boolean enabled) {
        OriginState s = OriginState.of(p);
        if (!enabled) endPhase(p);
        s.darkin = enabled;
        s.darkSince = now(p);
        if (!enabled) {
            p.removeEffect(MobEffects.WITHER);
            p.removeEffect(MobEffects.BLINDNESS);
            p.removeEffect(MobEffects.CONFUSION);
        }
        updateBody(p, s);
        pulse(p, ParticleTypes.CRIMSON_SPORE, 42);
        RuneNetwork.sync(p);
    }

    public static void endPhase(ServerPlayer p) {
        OriginState s = OriginState.of(p);
        if (!s.phased) return;
        s.phased = false;
        if (p.isSpectator()) p.setGameMode(GameType.byId(s.phaseMode));
        p.setCamera(p);
        WorldMechanics.safePhaseExit(p);
        p.resetFallDistance();
    }

    private static void openBag(ServerPlayer player) {
        OriginState s = OriginState.of(player);
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new HopperMenu(id, inventory, s.bag), Component.literal("Mochila de Yordle")));
    }

    static void launch(ServerPlayer p, double speed) {
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, speed, v.z);
        p.resetFallDistance();
        p.hurtMarked = true;
    }

    static void reset(ServerPlayer p) { Arrays.fill(OriginState.of(p).cooldowns, 0); }

    static void drink(ServerPlayer p) {
        effect(p, MobEffects.DAMAGE_BOOST, 240, 1);
        effect(p, MobEffects.DAMAGE_RESISTANCE, 240, 0);
        effect(p, MobEffects.CONFUSION, 190, 0);
    }

    public static void effect(LivingEntity entity, Holder<MobEffect> effect, int ticks, int amp) {
        entity.addEffect(new MobEffectInstance(effect, ticks, amp, false, true));
    }

    public static void pulse(ServerPlayer p, ParticleOptions particle, int count) {
        p.serverLevel().sendParticles(particle, p.getX(), p.getY() + .8, p.getZ(), count, .7, .55, .7, .035);
    }

    public static void message(Player p, String text) { p.displayClientMessage(Component.literal(text), true); }

    public static void give(Player p, ItemStack stack) {
        if (!p.addItem(stack) && !stack.isEmpty()) p.drop(stack, false);
    }

    public static boolean consume(Player p, net.minecraft.world.item.Item item, int count) {
        int available = p.getInventory().countItem(item);
        if (available < count) return false;
        for (ItemStack stack : p.getInventory().items) if (stack.is(item)) {
            int removed = Math.min(count, stack.getCount());
            stack.shrink(removed);
            count -= removed;
            if (count == 0) break;
        }
        return true;
    }

    static boolean umbrella(Player p) { return p.getMainHandItem().is(Content.UMBRELLA) || p.getOffhandItem().is(Content.UMBRELLA); }
}
