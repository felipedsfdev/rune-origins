package br.com.runeorigins;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class RuneMob extends PathfinderMob implements RangedAttackMob, Merchant {
    public enum Role {
        DARKIN_HUNTER("Caçador de Darkin", 30, 6, .66f, 1.95f, 0x725554, 0xf7d691), CULTIST("Cultista corrompido", 24, 4, .62f, 1.87f, 0x392126, 0xde3558),
        PIRATE("Pirata do porto", 20, 4, .62f, 1.89f, 0x483024, 0xf0ab45), RAIDER("Saqueador do cais", 22, 4, .62f, 1.87f, 0x4d3630, 0xf0763a),
        GOLD_MERCHANT("Mercante do ouro", 26, 0, .65f, 1.93f, 0x653758, 0xffd97e), SOUL_EATER("Devorador de almas", 58, 5, 1.15f, 2.45f, 0x1d3b44, 0x64ffe4),
        ENDERFISH("Enderfish", 11, 3, .48f, .38f, 0x301547, 0xd257f3), JAX("Guardião Jax", 100, 12, .82f, 2.3f, 0x3e234a, 0xf5b85e),
        SPIRIT_GUARDIAN("Guardião espiritual", 62, 8, .93f, 2.38f, 0x41514a, 0x9ef2b6), HEX_GOLEM("Golem hextec", 150, 14, 1.4f, 2.84f, 0x374357, 0x3ce2fa),
        ITEM_SPIDER("Aranha coletora", 18, 2, .73f, .43f, 0x33435b, 0x5ae6e4), BLAST_BOT("Robô de escavação", 38, 0, .72f, 1.14f, 0x4a4c47, 0xe88a60),
        HEX_HOUND("Cão de ensaio", 36, 7, .82f, .92f, 0x38404c, 0x4bc3f5), TRANSPORTER("Transportador", 24, 0, .62f, 1.87f, 0x2c4a3b, 0xa5f470),
        INFECTED("Zumbi infectado", 26, 5, .65f, 1.91f, 0x3e4d2c, 0xc4f85a), MECHANIC("Mecânico", 25, 0, .62f, 1.88f, 0x4b4234, 0xecc05e),
        HACKER("Hacker", 26, 4, .63f, 1.86f, 0x283e49, 0x77efdf), DRONE("Drone de oficina", 18, 0, .48f, .40f, 0x435670, 0x7af4eb),
        SENTINEL("Sentinela demaciano", 100, 14, 1.25f, 2.75f, 0x83898a, 0xf7cf81), PORO("Poro", 12, 3, .57f, .48f, 0xe4dfe9, 0xfd9db9),
        FROST_BEAST("Fera glacial", 40, 8, 1.14f, 1.72f, 0x546e90, 0xb1f0ff), SQUIRREL("Esquilo", 12, 1, .43f, .46f, 0x986144, 0xfde2aa),
        FOOT("Pé gigante", 70, 0, 1.55f, 1.22f, 0x795a4b, 0xcb9d80), DUMMY("Boneco de treino", 20, 0, .64f, 1.82f, 0x9d743d, 0xe9d094),
        HEAL_TOWER("Torre de cura", 28, 0, .77f, 1.42f, 0x5d4f87, 0xffc8e5), LIMB("Membro caído", 1, 0, .42f, .40f, 0x465966, 0xc26745);

        public final String title;
        public final int health, damage, base, accent;
        public final float width, height;
        Role(String title, int health, int damage, float width, float height, int base, int accent) {
            this.title = title; this.health = health; this.damage = damage; this.width = width; this.height = height; this.base = base; this.accent = accent;
        }
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final Map<Role, EntityType<RuneMob>> TYPES = new EnumMap<>(Role.class);
    private static final Map<EntityType<?>, Role> ROLES = new HashMap<>();
    private final SimpleContainer cargo = new SimpleContainer(5);
    private final Set<ResourceLocation> excluded = new HashSet<>();
    private final Set<ResourceLocation> selectedItems = new HashSet<>();
    private UUID owner;
    private long expire, nextExplosion, loveUntil, restockAt;
    private int explosions, strength, experience;
    private boolean upgraded, subdued;
    private BlockPos deposit;
    private MerchantOffers offers;
    private Player customer;

    public RuneMob(EntityType<? extends RuneMob> type, Level world) { super(type, world); }

    public static void register() {
        for (Role role : Role.values()) {
            MobCategory category = passive(role) ? MobCategory.CREATURE : MobCategory.MONSTER;
            var builder = EntityType.Builder.of(RuneMob::new, category).sized(role.width, role.height).clientTrackingRange(8);
            EntityType<RuneMob> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, RuneOrigins.id(role.id()), builder.build(null));
            TYPES.put(role, type);
            ROLES.put(type, role);
            FabricDefaultAttributeRegistry.register(type, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, role.health)
                .add(Attributes.ATTACK_DAMAGE, role.damage).add(Attributes.MOVEMENT_SPEED, role == Role.ENDERFISH ? .36 : .27)
                .add(Attributes.FOLLOW_RANGE, role == Role.SENTINEL || role == Role.JAX ? 40 : 26)
                .add(Attributes.KNOCKBACK_RESISTANCE, role == Role.HEX_GOLEM || role == Role.DUMMY ? .85 : .05));
            if (role != Role.HEAL_TOWER && role != Role.LIMB && role != Role.DUMMY) {
                String name = role.id() + "_spawn_egg";
                var egg = new SpawnEggItem(type, role.base, role.accent, new Item.Properties());
                Content.ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, RuneOrigins.id(name), egg));
            }
        }
    }

    private static boolean passive(Role role) {
        return switch (role) { case GOLD_MERCHANT, TRANSPORTER, MECHANIC, DRONE, SQUIRREL, PORO, DUMMY, LIMB, HEAL_TOWER, ITEM_SPIDER -> true; default -> false; };
    }

    public Role role() { return ROLES.get(getType()); }

    public static RuneMob summon(Role role, ServerLevel level, BlockPos position, LivingEntity owner, int lifetime) {
        RuneMob mob = TYPES.get(role).create(level);
        if (mob == null) return null;
        mob.moveTo(position.getX() + .5, position.getY(), position.getZ() + .5, level.random.nextFloat() * 360, 0);
        if (owner != null) mob.owner = owner.getUUID();
        if (lifetime > 0) mob.expire = level.getGameTime() + lifetime;
        if (role == Role.DRONE || role == Role.LIMB || role == Role.HEAL_TOWER) mob.setNoGravity(true);
        if (role == Role.LIMB || role == Role.DUMMY || role == Role.HEAL_TOWER) mob.setNoAi(true);
        mob.setPersistenceRequired();
        return level.addFreshEntity(mob) ? mob : null;
    }

    @Override protected void registerGoals() {
        Role role = role();
        if (role == Role.DRONE || role == Role.HEAL_TOWER || role == Role.LIMB || role == Role.DUMMY || role == Role.FOOT) return;
        goalSelector.addGoal(0, new FloatGoal(this));
        if (role == Role.PIRATE || role == Role.HEX_GOLEM) goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 28, 48, 17));
        else if (!passive(role) || role == Role.PORO) goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.12, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .82));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 9));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        if (!passive(role)) targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 8, true, false, this::wants));
    }

    private boolean wants(LivingEntity target) {
        if (target == this || !target.isAlive() || target.getUUID().equals(owner) && role() != Role.HEX_GOLEM) return false;
        if (target instanceof ServerPlayer p) {
            OriginState s = OriginState.of(p);
            if (p.isCreative() || p.isSpectator() || s.charmUntil > Powers.now(p)) return false;
            return switch (role()) {
                case DARKIN_HUNTER -> s.darkin;
                case CULTIST -> !s.darkin;
                case SENTINEL -> s.origin == Origin.NOXUS;
                case ENDERFISH -> s.origin != Origin.VOID;
                case HEX_GOLEM -> owner != null && getRandom().nextInt(20) == 0;
                case SPIRIT_GUARDIAN -> owner == null && !subdued;
                case FROST_BEAST -> warm() || getLastHurtByMob() == p;
                case BLAST_BOT -> owner == null;
                default -> !passive(role());
            };
        }
        if (target instanceof RuneMob runic && runic.role() == role() && role() != Role.HEX_GOLEM) return false;
        return switch (role()) {
            case ENDERFISH -> target instanceof Monster || target instanceof RuneMob other && !passive(other.role());
            case HEX_GOLEM -> target instanceof Monster || target instanceof IronGolem || target instanceof RuneMob other && !passive(other.role());
            case SPIRIT_GUARDIAN -> owner != null && (target instanceof Monster || target instanceof RuneMob other && !passive(other.role()));
            case FROST_BEAST -> warm() || getLastHurtByMob() == target;
            default -> false;
        };
    }

    private boolean warm() { return level().getBiome(blockPosition()).value().getBaseTemperature() >= .65f; }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        Role role = role();
        long now = level.getGameTime();
        if (expire > 0 && now >= expire) { discard(); return; }
        if (role == Role.DRONE) setNoGravity(true);
        if (role == Role.LIMB || role == Role.HEAL_TOWER || role == Role.DUMMY) {
            setDeltaMovement(Vec3.ZERO);
            if (role != Role.DUMMY) setNoGravity(true);
        }
        if (getTarget() != null && !wants(getTarget()) && role != Role.PORO && role != Role.HEX_GOLEM) setTarget(null);
        if (customer != null && (!customer.isAlive() || customer.distanceToSqr(this) > 30)) setTradingPlayer(null);
        if (tickCount % 12 == 0 && owner != null && role != Role.DRONE && role != Role.LIMB && role != Role.HEAL_TOWER && role != Role.DUMMY && role != Role.BLAST_BOT) follow(level);
        switch (role) {
            case CULTIST -> {
                if (tickCount % 25 == 0) {
                    ServerPlayer darkin = level.getNearestPlayer(getX(), getY(), getZ(), 15, entity -> entity instanceof ServerPlayer p && OriginState.of(p).darkin) instanceof ServerPlayer found ? found : null;
                    if (darkin != null) {
                        setTarget(null);
                        if (distanceToSqr(darkin) > 9) getNavigation().moveTo(darkin, 1.1);
                        else { Powers.effect(darkin, MobEffects.DAMAGE_BOOST, 90, 0); Powers.effect(darkin, MobEffects.REGENERATION, 90, 0); }
                    }
                }
            }
            case HEX_GOLEM -> { if (tickCount % 30 == 0) heal(2.5f); }
            case BLAST_BOT -> blast(level, now);
            case DRONE, ITEM_SPIDER, SQUIRREL -> { if (tickCount % 10 == 0) collect(level); }
            case HEAL_TOWER -> {
                if (tickCount % 25 == 0) {
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5))) Powers.effect(target, MobEffects.REGENERATION, 85, 0);
                    level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 9, 2, .4, 2, .008);
                }
            }
            case FOOT -> stomp(level);
            case PORO -> merge(level, now);
            case DUMMY -> { if (tickCount % 12 == 0) setHealth(getMaxHealth()); }
            case SPIRIT_GUARDIAN -> { if (subdued) { getNavigation().stop(); setTarget(null); } }
            default -> { }
        }
    }

    private void follow(ServerLevel level) {
        if (level.getEntity(owner) instanceof LivingEntity leader && leader.distanceToSqr(this) > 9 && getTarget() == null) getNavigation().moveTo(leader, 1.15);
    }

    private void blast(ServerLevel level, long now) {
        if (nextExplosion == 0) { nextExplosion = now + 75; explosions = 4; }
        if (now < nextExplosion) return;
        level.explode(this, getX(), getY() + .25, getZ(), 2.5f, Level.ExplosionInteraction.BLOCK);
        if (--explosions <= 0) discard();
        nextExplosion = now + 75;
    }

    private void stomp(ServerLevel level) {
        ServerPlayer target = level.getNearestPlayer(getX(), getY(), getZ(), 24, entity -> entity instanceof ServerPlayer p
            && !p.isCreative() && !p.isSpectator() && OriginState.of(p).origin == Origin.YORDLE && OriginState.of(p).charmUntil <= Powers.now(p)) instanceof ServerPlayer p ? p : null;
        if (target == null) return;
        if (onGround() && tickCount % 18 == 0) {
            Vec3 aim = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(aim.x * .65, .72, aim.z * .65);
            hasImpulse = true;
        }
        double difference = getY() - target.getY();
        if (getDeltaMovement().y < -.18 && difference > .15 && difference < 1.55 && getBoundingBox().inflate(.03, .1, .03).intersects(target.getBoundingBox())) target.kill();
    }

    private void merge(ServerLevel level, long now) {
        if (loveUntil <= now || tickCount % 15 != 0) return;
        for (RuneMob mate : level.getEntitiesOfClass(RuneMob.class, getBoundingBox().inflate(7), other -> other != this && other.role() == Role.PORO && other.loveUntil > now)) {
            if (distanceToSqr(mate) > 2) { getNavigation().moveTo(mate, 1.0); return; }
            strength += mate.strength + 1;
            loveUntil = 0;
            scalePoro();
            setHealth(getMaxHealth());
            mate.discard();
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + .55, getZ(), 15, .45, .45, .45, .02);
            return;
        }
    }

    private void scalePoro() {
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3 + strength * 2.5);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(12 + strength * 7);
        virtuoel.pehkui.api.ScaleTypes.BASE.getScaleData(this).setTargetScale(Math.min(2.4f, 1 + .22f * strength));
    }

    private void collect(ServerLevel level) {
        Entity leader = owner == null ? null : level.getEntity(owner);
        if (upgraded && deposit != null && level.hasChunkAt(deposit) && level.getBlockEntity(deposit) instanceof Container target && !cargo.isEmpty()) {
            Vec3 position = Vec3.atCenterOf(deposit).add(0, 1, 0);
            if (position.distanceToSqr(position()) < 3) deposit(target);
            else if (cargo.countItem(Content.ROBOT_PART) > 0 || leader == null || leader.distanceToSqr(this) < 64) { steer(position); return; }
        }
        ItemEntity closest = null;
        double range = 85;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9), this::accepts)) {
            if (distanceToSqr(item) < range) { closest = item; range = distanceToSqr(item); }
        }
        if (closest != null) {
            if (range < 1.65) {
                ItemStack stack = closest.getItem();
                if (role() == Role.SQUIRREL) {
                    ItemStack previous = cargo.getItem(0);
                    if (previous.isEmpty()) { cargo.setItem(0, stack.copy()); closest.discard(); }
                    else if (ItemStack.isSameItemSameComponents(previous, stack)) {
                        int count = Math.min(previous.getMaxStackSize() - previous.getCount(), stack.getCount());
                        previous.grow(count); stack.shrink(count);
                        if (stack.isEmpty()) closest.discard();
                    }
                } else {
                    ItemStack remainder = cargo.addItem(stack.copy());
                    if (remainder.isEmpty()) closest.discard(); else closest.setItem(remainder);
                }
            } else steer(closest.position().add(0, .35, 0));
        } else if (role() == Role.DRONE) {
            if (leader != null && distanceToSqr(leader) > 5) steer(leader.position().add(0, 1.15, 0));
            else setDeltaMovement(getDeltaMovement().scale(.25));
        }
    }

    private boolean accepts(ItemEntity item) {
        ItemStack stack = item.getItem();
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (excluded.contains(key) || item.hasPickUpDelay()) return false;
        if (role() == Role.SQUIRREL) {
            ItemStack held = cargo.getItem(0);
            return owner != null && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize());
        }
        if (!cargo.canAddItem(stack)) return false;
        return role() == Role.ITEM_SPIDER || stack.is(Content.ROBOT_PART) && upgraded || selectedItems.contains(key)
            || stack.is(Items.GRAVEL) || stack.is(Items.DIRT) || stack.is(Items.COBWEB) || stack.is(Items.ROTTEN_FLESH);
    }

    private void steer(Vec3 target) {
        if (role() != Role.DRONE) { getNavigation().moveTo(target.x, target.y, target.z, 1.0); return; }
        Vec3 step = target.subtract(position()).normalize().scale(.28);
        if (!level().noCollision(this, getBoundingBox().move(step))) step = step.add(0, .25, 0);
        setDeltaMovement(step);
        setYRot((float) (Math.atan2(-step.x, step.z) * 180 / Math.PI));
        hasImpulse = true;
    }

    private void deposit(Container target) {
        for (int from = 0; from < cargo.getContainerSize(); from++) {
            ItemStack source = cargo.getItem(from);
            if (source.isEmpty()) continue;
            for (int into = 0; into < target.getContainerSize() && !source.isEmpty(); into++) {
                if (!target.canPlaceItem(into, source)) continue;
                ItemStack existing = target.getItem(into);
                if (existing.isEmpty()) { target.setItem(into, source.copy()); source.setCount(0); }
                else if (ItemStack.isSameItemSameComponents(source, existing)) {
                    int count = Math.min(existing.getMaxStackSize() - existing.getCount(), source.getCount());
                    existing.grow(count); source.shrink(count);
                }
            }
        }
        target.setChanged();
    }

    public boolean bindChest(ServerPlayer p, BlockPos chest) {
        if (role() != Role.DRONE || !upgraded || !p.getUUID().equals(owner)) return false;
        deposit = chest.immutable();
        Powers.message(p, "Baú de entrega vinculado ao drone.");
        return true;
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        Role role = role();
        ItemStack held = player.getItemInHand(hand);
        if (role == Role.DRONE || role == Role.SQUIRREL || role == Role.SPIRIT_GUARDIAN || role == Role.PORO || role == Role.ITEM_SPIDER || merchantRole()) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            Origin origin = OriginState.of(p).origin;
            if (merchantRole()) {
                if (role == Role.MECHANIC && p.isShiftKeyDown() && origin == Origin.ROBOT && Powers.consume(p, Items.EMERALD, 3)) {
                    OriginState.of(p).rust = 0;
                    Powers.message(p, "Ferrugem removida pelo mecânico.");
                    return InteractionResult.SUCCESS;
                }
                if (customer != null && customer != p) return InteractionResult.FAIL;
                if (restockAt < level().getGameTime()) { getOffers().forEach(MerchantOffer::resetUses); restockAt = level().getGameTime() + 24000; }
                setTradingPlayer(p);
                openTradingScreen(p, getDisplayName(), 1);
                return InteractionResult.SUCCESS;
            }
            if (role == Role.PORO && (held.is(Items.COOKIE) || held.is(Items.SWEET_BERRIES))) {
                loveUntil = level().getGameTime() + 600;
                take(p, held);
                return InteractionResult.SUCCESS;
            }
            if (role == Role.SPIRIT_GUARDIAN && subdued && held.is(Items.HONEY_BOTTLE)) {
                owner = p.getUUID(); subdued = false; setHealth(getMaxHealth()); take(p, held);
                Powers.message(p, "O guardião espiritual agora segue você.");
                return InteractionResult.SUCCESS;
            }
            if (owner == null && ((role == Role.DRONE && origin == Origin.ROBOT && (held.is(Items.REDSTONE) || held.is(Content.HEX_GEM)))
                || (role == Role.SQUIRREL && origin == Origin.YORDLE && (held.is(Items.WHEAT_SEEDS) || held.is(Items.SWEET_BERRIES))))) {
                owner = p.getUUID();
                upgraded = held.is(Content.HEX_GEM);
                take(p, held);
                setPersistenceRequired();
                Powers.message(p, "Companheiro domesticado.");
                return InteractionResult.SUCCESS;
            }
            if (role == Role.DRONE && p.getUUID().equals(owner) && held.is(Content.HEX_GEM) && !upgraded) {
                upgraded = true; take(p, held);
                Powers.message(p, "Drone aprimorado. Agache com um item para excluí-lo ou com a gema em um baú para vincular a entrega.");
                return InteractionResult.SUCCESS;
            }
            if (role == Role.DRONE && upgraded && p.getUUID().equals(owner) && p.isShiftKeyDown() && !held.isEmpty()) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(held.getItem());
                boolean removed = excluded.remove(key);
                if (!removed) excluded.add(key);
                Powers.message(p, removed ? "Item voltou à coleta." : "Item excluído da coleta.");
                return InteractionResult.SUCCESS;
            }
            if (role == Role.DRONE && p.getUUID().equals(owner) && !held.isEmpty()) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(held.getItem());
                boolean removed = selectedItems.remove(key);
                if (!removed) selectedItems.add(key);
                Powers.message(p, removed ? "Item retirado da coleta personalizada." : "Item adicionado à coleta personalizada.");
                return InteractionResult.SUCCESS;
            }
            if ((role == Role.DRONE || role == Role.ITEM_SPIDER) && (owner == null || p.getUUID().equals(owner))) {
                p.openMenu(new SimpleMenuProvider((id, inv, viewer) -> new HopperMenu(id, inv, cargo), getDisplayName()));
                return InteractionResult.SUCCESS;
            }
            if (role == Role.SQUIRREL && p.getUUID().equals(owner) && !cargo.isEmpty()) {
                Powers.give(p, cargo.removeItemNoUpdate(0));
                return InteractionResult.SUCCESS;
            }
        }
        if (role == Role.DUMMY && player.isShiftKeyDown() && player.getUUID().equals(owner)) {
            if (player instanceof ServerPlayer p) { Powers.give(p, new ItemStack(Content.DUMMY_KIT)); discard(); }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static void take(Player p, ItemStack stack) { if (!p.isCreative()) stack.shrink(1); }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return false;
        if (role() == Role.LIMB) {
            if (source.getEntity() instanceof Player p) { Powers.give(p, new ItemStack(Content.ROBOT_PART)); discard(); return true; }
            return false;
        }
        if (role() == Role.DUMMY) {
            if (source.getEntity() instanceof ServerPlayer p) Powers.message(p, String.format(java.util.Locale.ROOT, "Dano do golpe: %.2f", Combat.damage(this, source, amount)));
            return super.hurt(source, Math.min(amount, Math.max(.01f, getHealth() - .1f)));
        }
        if (role() == Role.SPIRIT_GUARDIAN && owner == null && !subdued && amount >= getHealth()) {
            subdued = true;
            setHealth(1f);
            setTarget(null);
            if (source.getEntity() instanceof ServerPlayer p) Powers.message(p, "Guardião vencido. Ofereça mel ou finalize a luta.");
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override public boolean doHurtTarget(Entity target) {
        if (role() == Role.SOUL_EATER && target instanceof ServerPlayer p) {
            return target.hurt(damageSources().mobAttack(this), 5 + OriginState.of(p).souls * .24f);
        }
        boolean hit = super.doHurtTarget(target);
        if (!hit) return false;
        if (target instanceof ServerPlayer p) {
            OriginState s = OriginState.of(p);
            if (role() == Role.DARKIN_HUNTER && s.darkin && getRandom().nextFloat() < .34f) Powers.setDarkin(p, false);
            if (role() == Role.RAIDER && getRandom().nextFloat() < .23f) Combat.steal(p);
            if (role() == Role.HACKER && s.origin == Origin.ROBOT) {
                int available = (~s.hackedKeys) & 15;
                if (available != 0) {
                    int pick = getRandom().nextInt(Integer.bitCount(available));
                    for (int i = 0; i < 4; i++) if ((available & 1 << i) != 0 && pick-- == 0) { s.hackedKeys |= 1 << i; break; }
                }
                s.hackUntil = Powers.now(p) + 180;
                RuneNetwork.sync(p);
            }
        }
        if (role() == Role.INFECTED && target instanceof LivingEntity living) {
            var effect = switch (random.nextInt(4)) { case 0 -> MobEffects.POISON; case 1 -> MobEffects.WEAKNESS; case 2 -> MobEffects.CONFUSION; default -> MobEffects.MOVEMENT_SLOWDOWN; };
            Powers.effect(living, effect, 105, 0);
        }
        return true;
    }

    @Override public void performRangedAttack(LivingEntity target, float pull) { WorldMechanics.arrow(this, target, role() == Role.HEX_GOLEM ? 5.2f : 2.0f); }
    @Override protected int decreaseAirSupply(int air) { return role() == Role.PIRATE || role() == Role.DRONE ? air : super.decreaseAirSupply(air); }
    @Override public boolean shouldDropExperience() { return role() != Role.DUMMY && role() != Role.HEAL_TOWER && super.shouldDropExperience(); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    public boolean ownedBy(LivingEntity player) { return player.getUUID().equals(owner); }
    public boolean hostile() { return !passive(role()) && owner == null; }

    private boolean merchantRole() { return role() == Role.GOLD_MERCHANT || role() == Role.TRANSPORTER || role() == Role.MECHANIC; }
    @Override public void setTradingPlayer(Player player) { customer = player; }
    @Override public Player getTradingPlayer() { return customer; }
    @Override public MerchantOffers getOffers() {
        if (offers != null) return offers;
        offers = new MerchantOffers();
        switch (role()) {
            case GOLD_MERCHANT -> {
                trade(Items.GOLD_INGOT, 3, Items.EMERALD, 2); trade(Items.EMERALD, 3, Items.GOLD_INGOT, 4);
                trade(Content.TREASURE, 5, Content.CERTIFICATE, 1); trade(Content.TREASURE, 7, Items.DIAMOND, 1);
                trade(Items.GOLD_INGOT, 5, Content.SATCHEL, 1); trade(Content.TREASURE, 3, Content.RUM, 2);
            }
            case TRANSPORTER -> { trade(Items.EMERALD, 4, Content.PERMIT, 1); trade(Items.COPPER_INGOT, 13, Content.PERMIT, 1); }
            case MECHANIC -> { trade(Items.EMERALD, 2, Content.OIL, 1); trade(Items.EMERALD, 4, Content.ROBOT_PART, 1); trade(Items.GOLD_INGOT, 5, Content.HEX_GEM, 1); }
            default -> { }
        }
        return offers;
    }

    private void trade(Item cost, int price, Item result, int size) { offers.add(new MerchantOffer(new ItemCost(cost, price), new ItemStack(result, size), 16, 2, .05f)); }
    @Override public void overrideOffers(MerchantOffers value) { offers = value; }
    @Override public void notifyTrade(MerchantOffer offer) { offer.increaseUses(); experience += offer.getXp(); }
    @Override public void notifyTradeUpdated(ItemStack stack) { }
    @Override public int getVillagerXp() { return experience; }
    @Override public void overrideXp(int xp) { experience = xp; }
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }
    @Override public boolean isClientSide() { return level().isClientSide; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        if (deposit != null) tag.putLong("Deposit", deposit.asLong());
        tag.putLongArray("Clocks", new long[]{expire, nextExplosion, loveUntil, restockAt});
        tag.putInt("Explosions", explosions); tag.putInt("Strength", strength); tag.putBoolean("Upgraded", upgraded); tag.putBoolean("Subdued", subdued);
        tag.putInt("TradeXp", experience);
        if (offers != null) MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), offers).result().ifPresent(data -> tag.put("Trades", data));
        tag.put("Cargo", cargo.createTag(registryAccess()));
        ListTag list = new ListTag();
        for (ResourceLocation item : excluded) list.add(StringTag.valueOf(item.toString()));
        tag.put("Excluded", list);
        ListTag selected = new ListTag();
        for (ResourceLocation item : selectedItems) selected.add(StringTag.valueOf(item.toString()));
        tag.put("SelectedItems", selected);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        deposit = tag.contains("Deposit") ? BlockPos.of(tag.getLong("Deposit")) : null;
        long[] clocks = tag.getLongArray("Clocks");
        if (clocks.length >= 4) { expire = clocks[0]; nextExplosion = clocks[1]; loveUntil = clocks[2]; restockAt = clocks[3]; }
        explosions = tag.getInt("Explosions"); strength = tag.getInt("Strength"); upgraded = tag.getBoolean("Upgraded"); subdued = tag.getBoolean("Subdued");
        experience = tag.getInt("TradeXp");
        if (tag.contains("Trades")) MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag.get("Trades")).result().ifPresent(value -> offers = value);
        cargo.fromTag(tag.getList("Cargo", 10), registryAccess());
        for (var item : tag.getList("Excluded", 8)) { ResourceLocation id = ResourceLocation.tryParse(item.getAsString()); if (id != null) excluded.add(id); }
        for (var item : tag.getList("SelectedItems", 8)) { ResourceLocation id = ResourceLocation.tryParse(item.getAsString()); if (id != null) selectedItems.add(id); }
        if (role() == Role.PORO && strength != 0) scalePoro();
    }
}
