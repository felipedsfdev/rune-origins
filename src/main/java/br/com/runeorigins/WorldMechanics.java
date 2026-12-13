package br.com.runeorigins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class WorldMechanics {
    private record Impact(long time, UUID source, UUID target) { }
    private static final Map<ServerLevel, List<Impact>> IMPACTS = new WeakHashMap<>();
    private static final TagKey<Structure> VILLAGES = structure("villages");
    private static final TagKey<Structure> IGLU = structure("igloos");
    private static final TagKey<Structure> SHIPS = structure("pirate_ships");
    private static final Item[] BURIED = {Items.RAW_COPPER, Items.RAW_IRON, Items.RAW_GOLD, Items.LAPIS_LAZULI, Items.EMERALD, Items.DIAMOND};
    private static final Item[] CACHE = {Items.IRON_HELMET, Items.GOLDEN_PICKAXE, Items.DIAMOND_SWORD, Items.DIAMOND_BOOTS,
        Items.IRON_CHESTPLATE, Items.IRON_AXE, Items.DIAMOND_PICKAXE, Content.REFLECT_CHEST, Content.RETRACT_LEGS, Content.NIGHT_GOGGLES, Content.TORCH_GLOVE};

    private static TagKey<Structure> structure(String id) { return TagKey.create(Registries.STRUCTURE, RuneOrigins.id(id)); }

    static int light(ServerPlayer p) {
        return Math.max(p.level().getBrightness(LightLayer.BLOCK, p.blockPosition()), p.level().getBrightness(LightLayer.SKY, p.blockPosition()) - p.level().getSkyDarken());
    }

    static void tick(ServerLevel level) {
        List<Impact> pending = IMPACTS.get(level);
        if (pending == null || pending.isEmpty()) return;
        List<Impact> due = new ArrayList<>();
        pending.removeIf(impact -> {
            if (impact.time > level.getGameTime()) return false;
            due.add(impact);
            return true;
        });
        for (Impact impact : due) {
            Entity source = level.getEntity(impact.source);
            if (level.getEntity(impact.target) instanceof LivingEntity target && target.isAlive()) {
                target.hurt(source instanceof ServerPlayer p ? level.damageSources().playerAttack(p) : level.damageSources().magic(), 7);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + .5, target.getZ(), 21, .35, .45, .35, .05);
            }
        }
    }

    static void delayImpact(ServerPlayer source, LivingEntity target) {
        ServerLevel level = source.serverLevel();
        IMPACTS.computeIfAbsent(level, key -> new ArrayList<>()).add(new Impact(level.getGameTime() + 36, source.getUUID(), target.getUUID()));
    }

    static void initialSpawn(ServerPlayer p) {
        OriginState s = OriginState.of(p);
        if (s.firstSpawn) return;
        s.firstSpawn = true;
        ServerLevel level = p.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        TagKey<Structure> landmark = switch (s.origin) {
            case PIRATE -> p.getRandom().nextInt(4) == 0 ? SHIPS : structure("pirate_harbors");
            case NOXUS -> VILLAGES;
            case ICE -> IGLU;
            default -> null;
        };
        BlockPos destination = switch (s.origin) {
            case PIRATE, NOXUS, ICE -> level.findNearestMapStructure(landmark, spawn, 20, false);
            case VASTAYA -> {
                var jungle = level.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_JUNGLE), spawn, 4096, 32, 64);
                yield jungle != null ? jungle.getFirst() : null;
            }
            default -> null;
        };
        if (destination == null) return;
        if (landmark != null) {
            var chunk = level.getChunkAt(destination);
            var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            var starts = level.structureManager().startsForStructure(chunk.getPos(), type -> registry.wrapAsHolder(type).is(landmark));
            if (!starts.isEmpty()) destination = starts.getFirst().getBoundingBox().getCenter();
        }
        if (s.origin == Origin.ICE) {
            for (BlockPos bed : BlockPos.withinManhattan(destination, 9, 6, 9)) {
                if (!level.getBlockState(bed).is(BlockTags.BEDS)) continue;
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos byBed = bed.relative(direction);
                    if (level.getBlockState(byBed).isAir() && level.getBlockState(byBed.above()).isAir() && level.getBlockState(byBed.below()).isSolid()) {
                        p.teleportTo(level, byBed.getX() + .5, byBed.getY(), byBed.getZ() + .5, Set.of(), p.getYRot(), p.getXRot());
                        return;
                    }
                }
            }
        }
        if (s.origin == Origin.PIRATE) {
            if (landmark != SHIPS) {
                BlockPos waterline = new BlockPos(destination.getX(), level.getSeaLevel() + 1, destination.getZ());
                for (BlockPos deck : BlockPos.withinManhattan(waterline, 14, 4, 14)) {
                    if (!level.getBlockState(deck).is(Blocks.SPRUCE_PLANKS) || !level.getBlockState(deck.below()).is(Blocks.DARK_OAK_PLANKS)
                        || !level.getBlockState(deck.above()).isAir() || !level.getBlockState(deck.above(2)).isAir()) continue;
                    p.teleportTo(level, deck.getX() + .5, deck.getY() + 1, deck.getZ() + .5, Set.of(), p.getYRot(), p.getXRot());
                    return;
                }
            }
            BlockPos berth = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destination);
            if (!level.getBlockState(berth.below()).getFluidState().isEmpty()) {
                var boat = net.minecraft.world.entity.EntityType.BOAT.create(level);
                if (boat != null) {
                    boat.setPos(berth.getX() + .5, berth.getY(), berth.getZ() + .5);
                    level.addFreshEntity(boat);
                    p.teleportTo(level, boat.getX(), boat.getY(), boat.getZ(), Set.of(), p.getYRot(), p.getXRot());
                    p.startRiding(boat, true);
                    return;
                }
            }
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destination);
        p.teleportTo(level, pos.getX() + .5, pos.getY() + .1, pos.getZ() + .5, Set.of(), p.getYRot(), p.getXRot());
    }

    static boolean inForeignStructure(ServerPlayer p) {
        var structures = p.serverLevel().structureManager();
        BlockPos pos = p.blockPosition();
        return structures.getStructureWithPieceAt(pos, holder -> !holder.is(VILLAGES)).isValid();
    }

    static void discover(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        var structures = level.structureManager();
        StructureStart wreck = structures.getStructureWithPieceAt(p.blockPosition(), SHIPS);
        if (!wreck.isValid() && p.isInWater()) wreck = structures.getStructureWithPieceAt(p.blockPosition().below(3), SHIPS);
        if (wreck.isValid()) {
            WorldState state = WorldState.get(level);
            long key = wreck.getChunkPos().toLong();
            if (state.pirateShips.add(key)) {
                state.setDirty();
                RuneMob.summon(RuneMob.Role.PIRATE, level, p.blockPosition().offset(2, 0, 2), null, 0);
                RuneMob.summon(RuneMob.Role.PIRATE, level, p.blockPosition().offset(-2, 0, -2), null, 0);
            }
        }
        Block block = level.getBlockState(p.getOnPos()).getBlock();
        if (block == Content.CHEM_GREEN) Powers.effect(p, MobEffects.POISON, 90, 1);
        if (block == Content.CHEM_VIOLET) Powers.effect(p, MobEffects.LEVITATION, 65, 1);
        if (block == Content.CHEM_AMBER) Powers.effect(p, MobEffects.WEAKNESS, 100, 1);
    }

    static void broke(net.minecraft.world.entity.player.Player p, BlockPos pos, BlockState state) {
        if (!(p instanceof ServerPlayer player) || p.isCreative()) return;
        OriginState s = OriginState.of(player);
        if (s.origin == Origin.PIRATE && state.is(BlockTags.SAND) && p.getRandom().nextInt(100) == 0)
            Block.popResource(p.level(), pos, new ItemStack(BURIED[p.getRandom().nextInt(BURIED.length)]));
        if (s.origin == Origin.NINJA && state.is(Content.SPIRIT_WOOD) && p.getRandom().nextInt(4) == 0)
            Block.popResource(p.level(), pos, new ItemStack(Content.SPIRIT_PETAL));
    }

    static InteractionResult useBlock(ServerPlayer p, InteractionHand hand, BlockHitResult hit) {
        ServerLevel level = p.serverLevel();
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        ItemStack held = p.getItemInHand(hand);
        OriginState s = OriginState.of(p);
        if (!Powers.canUse(p, held)) return InteractionResult.FAIL;
        if (p.isShiftKeyDown() && held.is(Content.HEX_GEM) && level.getBlockEntity(pos) instanceof net.minecraft.world.Container) {
            for (RuneMob drone : level.getEntitiesOfClass(RuneMob.class, p.getBoundingBox().inflate(16))) if (drone.bindChest(p, pos)) return InteractionResult.SUCCESS;
        }
        if (s.origin == Origin.HEX && p.isShiftKeyDown() && held.is(Items.FIRE_CHARGE) && state.is(Blocks.DROPPER) && level.hasNeighborSignal(pos)) {
            if (!level.getBlockState(pos.above()).isAir()) return InteractionResult.FAIL;
            if (RuneMob.summon(RuneMob.Role.BLAST_BOT, level, pos.above(), p, 0) != null) {
                level.removeBlock(pos, false);
                if (!p.isCreative()) held.shrink(1);
                Powers.message(p, "Robô de escavação ativado. Afaste-se antes do primeiro pulso.");
            }
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof CraftingHooks.FurnaceOwner furnace) furnace.runeOrigins$undead(s.origin == Origin.UNDEAD);
        if (state.is(Content.ALTAR) && s.origin == Origin.DARKIN) {
            s.altar = true;
            Powers.setDarkin(p, true);
            Powers.message(p, "O altar despertou sua forma Darkin.");
            return InteractionResult.SUCCESS;
        }
        if (state.is(Content.CHEM_STAND) || state.is(Blocks.BREWING_STAND)) {
            BrewingHooks.access(level, pos, s.origin == Origin.ZAUN);
            return InteractionResult.PASS;
        }
        if (state.is(Content.HEX_CACHE)) {
            if (level.removeBlock(pos, false)) {
                Powers.give(p, new ItemStack(CACHE[p.getRandom().nextInt(CACHE.length)]));
                Powers.pulse(p, ParticleTypes.ELECTRIC_SPARK, 44);
            }
            return InteractionResult.SUCCESS;
        }
        if (state.is(Content.PORTAL_A) || state.is(Content.PORTAL_B)) return gate(p, pos, state.is(Content.PORTAL_A));
        if (state.is(Content.TURRET_KIT)) return turret(p, pos, hit.getDirection().getAxis().isHorizontal() ? hit.getDirection() : p.getDirection());
        if (state.is(Content.DUMMY_KIT)) {
            if (RuneMob.summon(RuneMob.Role.DUMMY, level, pos, p, 0) != null) level.removeBlock(pos, false);
            return InteractionResult.SUCCESS;
        }
        if (held.is(Content.TORCH_GLOVE)) {
            BlockPos place = pos.relative(hit.getDirection());
            BlockState torch = Blocks.TORCH.defaultBlockState();
            if (level.getBlockState(place).canBeReplaced() && torch.canSurvive(level, place)) {
                level.setBlockAndUpdate(place, torch);
                held.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
                return InteractionResult.SUCCESS;
            }
        }
        if ((held.is(Items.IRON_BLOCK) || held.is(Items.CARVED_PUMPKIN)) && state.is(Blocks.DIAMOND_BLOCK) && p.isShiftKeyDown()) {
            if (golem(p, pos)) return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    static InteractionResult useEntity(ServerPlayer p, InteractionHand hand, Entity entity) {
        OriginState s = OriginState.of(p);
        ItemStack stack = p.getItemInHand(hand);
        if (s.origin == Origin.ROBOT && entity instanceof RuneMob part && part.role() == RuneMob.Role.LIMB) {
            Powers.give(p, new ItemStack(Content.ROBOT_PART));
            part.discard();
            return InteractionResult.SUCCESS;
        }
        if (!Powers.canUse(p, stack)) return InteractionResult.FAIL;
        if (entity instanceof AbstractVillager && s.origin == Origin.ZAUN && s.permit < Powers.now(p)) {
            Powers.message(p, "Consiga um acesso a Piltover com o Transportador.");
            return InteractionResult.FAIL;
        }
        if (s.origin == Origin.YORDLE && entity instanceof ServerPlayer robot && OriginState.of(robot).origin == Origin.ROBOT && robot.getPassengers().isEmpty() && !robot.isSpectator()) {
            return p.startRiding(robot, true) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (s.origin == Origin.NOXUS && entity instanceof net.minecraft.world.entity.animal.Animal && !stack.isEmpty()) return InteractionResult.FAIL;
        return InteractionResult.PASS;
    }

    private static InteractionResult gate(ServerPlayer p, BlockPos pos, boolean first) {
        ServerLevel world = p.serverLevel();
        WorldState state = WorldState.get(world);
        state.gate(pos, first, true);
        if (!world.hasNeighborSignal(pos)) { Powers.message(p, "O portal precisa de redstone ativa."); return InteractionResult.SUCCESS; }
        Block expected = first ? Content.PORTAL_B : Content.PORTAL_A;
        Set<Long> destinations = first ? state.secondGate : state.firstGate;
        List<BlockPos> candidates = destinations.stream().map(BlockPos::of).sorted(Comparator.comparingDouble(pos::distSqr)).toList();
        for (BlockPos destination : candidates) {
            if (!world.getBlockState(destination).is(expected)) { destinations.remove(destination.asLong()); state.setDirty(); continue; }
            if (!world.hasNeighborSignal(destination)) continue;
            BlockPos exit = destination.above();
            if (!world.getBlockState(exit).getCollisionShape(world, exit).isEmpty() || !world.getBlockState(exit.above()).getCollisionShape(world, exit.above()).isEmpty()) continue;
            p.connection.teleport(exit.getX() + .5, exit.getY(), exit.getZ() + .5, p.getYRot(), p.getXRot());
            Powers.pulse(p, ParticleTypes.PORTAL, 35);
            return InteractionResult.SUCCESS;
        }
        Powers.message(p, "O portal correspondente precisa de energia e espaço para a saída.");
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult turret(ServerPlayer p, BlockPos pos, Direction facing) {
        ServerLevel level = p.serverLevel();
        BlockPos back = pos.relative(facing.getOpposite());
        BlockPos far = back.relative(facing.getOpposite());
        if (!level.getBlockState(back).canBeReplaced() || !level.getBlockState(far).canBeReplaced()) {
            Powers.message(p, "Deixe dois blocos livres atrás do kit.");
            return InteractionResult.SUCCESS;
        }
        level.setBlockAndUpdate(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, facing));
        if (level.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser) dispenser.setItem(0, new ItemStack(Items.ARROW, 64));
        level.setBlockAndUpdate(back, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, facing.getOpposite()));
        level.setBlockAndUpdate(far, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, facing));
        return InteractionResult.SUCCESS;
    }

    private static boolean golem(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        Direction side = p.getDirection().getClockWise();
        BlockPos a = pos.relative(side), b = pos.relative(side.getOpposite()), base = pos.below();
        if (!level.getBlockState(a).is(Blocks.GOLD_BLOCK) || !level.getBlockState(b).is(Blocks.REDSTONE_BLOCK) || !level.getBlockState(base).is(Blocks.IRON_BLOCK)) return false;
        for (BlockPos block : List.of(a, b, base, pos)) level.removeBlock(block, false);
        RuneMob.summon(RuneMob.Role.HEX_GOLEM, level, base, p, 0);
        return true;
    }

    static void techGear(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        ItemStack helmet = p.getItemBySlot(EquipmentSlot.HEAD), boots = p.getItemBySlot(EquipmentSlot.FEET);
        if (helmet.is(Content.NIGHT_GOGGLES)) Powers.effect(p, MobEffects.NIGHT_VISION, 260, 0);
        if (helmet.is(Content.DIVE_HELMET)) Powers.effect(p, MobEffects.WATER_BREATHING, 45, 0);
        if (p.getItemBySlot(EquipmentSlot.LEGS).is(Content.GRAVITY_LEGS) && !p.onGround() && !p.isShiftKeyDown()) {
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.max(.015, v.y * .5), v.z);
            p.resetFallDistance();
            p.hurtMarked = true;
        }
        if (boots.is(Content.QUENCH_BOOTS)) {
            for (BlockPos pos : List.of(p.blockPosition(), p.blockPosition().below())) {
                BlockState state = p.level().getBlockState(pos);
                if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) p.level().removeBlock(pos, false);
                if (state.is(Blocks.LAVA)) p.level().setBlockAndUpdate(pos, state.getFluidState().isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.BASALT.defaultBlockState());
            }
            p.clearFire();
        }
    }

    static boolean fireEquippedMissiles(ServerPlayer p) {
        if (!p.getItemBySlot(EquipmentSlot.CHEST).is(Content.MISSILE_CHEST) || p.getCooldowns().isOnCooldown(Content.MISSILE_CHEST)
            || !Powers.consume(p, Items.FIRE_CHARGE, 1)) return false;
        missiles(p);
        p.getCooldowns().addCooldown(Content.MISSILE_CHEST, 200);
        return true;
    }

    static void fireball(LivingEntity p) {
        Vec3 look = p.getLookAngle();
        LargeFireball fire = new LargeFireball(p.level(), p, look, 1);
        fire.setPos(p.getX() + look.x * 1.3, p.getEyeY() + look.y * 1.3, p.getZ() + look.z * 1.3);
        p.level().addFreshEntity(fire);
    }

    static void missiles(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = -1; i <= 1; i++) {
            Vec3 vector = look.yRot(i * .16f);
            SmallFireball missile = new SmallFireball(p.level(), p, vector);
            missile.setPos(p.getX() + vector.x * 1.25, p.getEyeY() + vector.y * 1.25, p.getZ() + vector.z * 1.25);
            p.level().addFreshEntity(missile);
        }
    }

    public static void arrow(LivingEntity source, LivingEntity target, float damage) {
        Arrow arrow = new Arrow(source.level(), source, new ItemStack(Items.ARROW), null);
        Vec3 aim = target.getEyePosition().subtract(arrow.position());
        arrow.setBaseDamage(damage);
        arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        arrow.shoot(aim.x, aim.y + aim.horizontalDistance() * .07, aim.z, 1.65f, 2f);
        source.level().addFreshEntity(arrow);
    }

    static void shuriken(ServerPlayer p, float charge) { projectile(p, RuneProjectile.SHURIKEN, 1 + 2 * charge); }
    static void throwIce(ServerPlayer p) { projectile(p, RuneProjectile.ICE, 1.35f); }

    private static void projectile(ServerPlayer p, net.minecraft.world.entity.EntityType<RuneProjectile> type, float speed) {
        RuneProjectile shot = new RuneProjectile(type, p.level());
        shot.setOwner(p);
        shot.setPos(p.getX(), p.getEyeY() - .1, p.getZ());
        shot.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, speed, .7f);
        p.level().addFreshEntity(shot);
    }

    static void cloud(ServerPlayer p) {
        Vec3 pos = p.position().add(p.getLookAngle().scale(1.8));
        AreaEffectCloud cloud = new AreaEffectCloud(p.level(), pos.x, p.getY(), pos.z);
        cloud.setOwner(p);
        cloud.setParticle(ParticleTypes.SNEEZE);
        cloud.setRadius(3);
        cloud.setWaitTime(5);
        cloud.setDuration(160);
        cloud.setRadiusPerTick(-.01f);
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 105, 1));
        p.level().addFreshEntity(cloud);
    }

    static void iceWall(Level level, BlockPos center, Direction direction) {
        Direction side = direction.getClockWise();
        for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) {
            if (y == 2 && x != 0) continue;
            BlockPos pos = center.relative(side, x).above(y);
            if (level.getBlockState(pos).canBeReplaced() && level.isUnobstructed(Blocks.FROSTED_ICE.defaultBlockState(), pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                level.scheduleTick(pos, Blocks.FROSTED_ICE, 110);
            }
        }
    }

    static void freezeSteps(ServerPlayer p) {
        ServerLevel world = p.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-2, -1, -2), p.blockPosition().offset(2, 0, 2))) {
            if (!world.getBlockState(pos).is(Blocks.WATER) || !world.getFluidState(pos).isSource() || !world.getBlockState(pos.above()).isAir()) continue;
            if (pos.distSqr(p.blockPosition()) > 5) continue;
            world.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
            world.scheduleTick(pos, Blocks.FROSTED_ICE, 55 + p.getRandom().nextInt(35));
        }
    }

    static void spiritTree(ServerPlayer p) {
        boolean wood = false;
        for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-8, -3, -8), p.blockPosition().offset(8, 5, 8))) {
            BlockState state = p.level().getBlockState(pos);
            if (state.is(Content.SPIRIT_SOURCE)) {
                Powers.effect(p, MobEffects.REGENERATION, 90, 0);
                if (p.tickCount % 60 == 0) p.getFoodData().eat(1, .35f);
                return;
            }
            if (state.is(Content.SPIRIT_WOOD)) wood = true;
        }
        if (wood) { Powers.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 55, 0); Powers.effect(p, MobEffects.WEAKNESS, 55, 0); }
    }

    static void banner(ServerPlayer p) {
        for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-6, -3, -6), p.blockPosition().offset(6, 3, 6))) {
            if (!p.level().getBlockState(pos).is(Content.NOX_BANNER)) continue;
            Powers.effect(p, MobEffects.DAMAGE_BOOST, 65, 0);
            Powers.effect(p, MobEffects.DAMAGE_RESISTANCE, 65, 0);
            return;
        }
    }

    static void robotLight(ServerPlayer p) {
        BlockPos pos = BlockPos.containing(p.getEyePosition());
        if (p.level().getBlockState(pos).isAir() && p.level().getBrightness(LightLayer.BLOCK, pos) < 11) {
            p.level().setBlock(pos, Content.LAMP.defaultBlockState(), 3);
            p.level().scheduleTick(pos, Content.LAMP, 26);
        }
    }

    static void fertile(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos plant = pos.above();
        BlockState above = level.getBlockState(plant);
        if (above.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock crop && crop.isValidBonemealTarget(level, plant, above))
            crop.performBonemeal(level, random, plant, above);
        BlockPos neighbor = pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
        if (level.getBlockState(neighbor).is(Blocks.FARMLAND)) {
            level.setBlockAndUpdate(neighbor, Content.FERTILE_SOIL.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
        } else if (level.getBlockState(neighbor).is(Blocks.DIRT) && level.getBlockState(neighbor.above()).isAir() && random.nextInt(5) == 0) {
            level.setBlockAndUpdate(neighbor, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
        }
    }

    static boolean evolve(ServerPlayer p) {
        OriginState s = OriginState.of(p);
        if (s.origin != Origin.VOID) return false;
        boolean ready = switch (s.evolution) {
            case 0 -> s.voidKills >= 5;
            case 1 -> s.voidKills >= 15 && p.level().dimension() == Level.END && Powers.consume(p, Items.ENDER_PEARL, 2);
            case 2 -> s.voidKills >= 30 && s.jaxVictory;
            default -> false;
        };
        if (ready) {
            s.evolution++;
            Powers.pulse(p, ParticleTypes.REVERSE_PORTAL, 60);
            Powers.message(p, "Metamorfose do Vazio " + s.evolution + "/3.");
        } else Powers.message(p, switch (s.evolution) {
            case 0 -> "Primeira evolução: derrote cinco inimigos.";
            case 1 -> "Segunda evolução: derrote 15 inimigos e use o cristal no End com duas pérolas.";
            case 2 -> "Terceira evolução: derrote 30 inimigos e vença o Guardião Jax.";
            default -> "Sua evolução está completa.";
        });
        return ready;
    }

    static void safePhaseExit(ServerPlayer p) {
        if (p.level().noCollision(p)) return;
        BlockPos start = p.blockPosition();
        for (BlockPos pos : BlockPos.withinManhattan(start, 6, 12, 6)) {
            Vec3 move = Vec3.atBottomCenterOf(pos).subtract(p.position());
            if (p.level().noCollision(p, p.getBoundingBox().move(move))) {
                p.connection.teleport(pos.getX() + .5, pos.getY(), pos.getZ() + .5, p.getYRot(), p.getXRot());
                return;
            }
        }
        BlockPos top = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, start);
        p.connection.teleport(top.getX() + .5, top.getY(), top.getZ() + .5, p.getYRot(), p.getXRot());
    }

    static void unlockRecipes(ServerPlayer p) {
        p.awardRecipes(p.server.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.id().getNamespace().equals(RuneOrigins.ID)
            && CraftingHooks.allowed(p, recipe.id())).toList());
    }
}
