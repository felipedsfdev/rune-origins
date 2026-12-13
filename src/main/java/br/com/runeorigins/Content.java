package br.com.runeorigins;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Content {
    static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final TagKey<Item> INGOTS = TagKey.create(Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "ingots"));
    private static final Holder<ArmorMaterial> HEXTECH = armorMaterial("hextech", 3, 5, 6, 2);
    private static final Holder<ArmorMaterial> RETRACTABLE = armorMaterial("retractable", 2, 4, 5, 2);
    public static final Item TREASURE = simple("pirate_trinket");
    public static final Item RUM = usable("pirate_rum", 16);
    public static final Item CERTIFICATE = usable("certificate", 16);
    public static final Item SATCHEL = usable("satchel", 1);
    public static final Item UMBRELLA = simple("umbrella", 1);
    public static final Item VOID_CRYSTAL = usable("void_crystal", 64);
    public static final Item SPIRIT_PETAL = simple("spirit_petal");
    public static final Item SPIRIT_TONIC = usable("spirit_tonic", 16);
    public static final Item SHURIKEN = usable("shuriken", 32);
    public static final Item TECH_BOOK = usable("tech_book", 1);
    public static final Item CHEM_BOOK = usable("chem_book", 1);
    public static final Item PERMIT = usable("piltover_pass", 16);
    public static final Item OIL = usable("oil", 16);
    public static final Item ROBOT_PART = usable("robot_part", 16);
    public static final Item HEX_GEM = simple("hex_gem");
    public static final Item COOLING_ORB = usable("cooling_orb", 1);
    public static final Item ICE_WALL = usable("ice_wall", 16);
    public static final Item REPAIR_KIT = usable("repair_kit", 16);
    public static final Item TORCH_GLOVE = newItem("torch_glove", new Item(new Item.Properties().durability(256)));
    public static final Item FROST_SWORD = newItem("frost_sword", new SwordItem(Tiers.IRON, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4f))));
    public static final Item FROST_AXE = newItem("frost_axe", new AxeItem(Tiers.IRON, new Item.Properties().attributes(AxeItem.createAttributes(Tiers.IRON, 6, -3.1f))));
    public static final Item FROST_SPEAR = newItem("frost_spear", new SwordItem(Tiers.IRON, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON, 2, -2.0f))));
    public static final Item SOUL_FANG = relic("soul_fang", 4, -2.2f);
    public static final Item SOUL_BRANCH = relic("soul_branch", 5, -2.9f);
    public static final Item RUIN_BLADE = relic("ruin_blade", 6, -2.65f);
    public static final Item NIGHT_CLAW = relic("night_claw", 3, -1.9f);
    public static final Item NIGHT_GOGGLES = armor("night_goggles", ArmorItem.Type.HELMET);
    public static final Item DIVE_HELMET = armor("dive_helmet", ArmorItem.Type.HELMET);
    public static final Item GRAVITY_LEGS = armor("gravity_legs", ArmorItem.Type.LEGGINGS);
    public static final Item REFLECT_CHEST = armor("reflect_chest", ArmorItem.Type.CHESTPLATE);
    public static final Item MISSILE_CHEST = newItem("missile_chest", new MissileArmor());
    public static final Item QUENCH_BOOTS = armor("quench_boots", ArmorItem.Type.BOOTS);
    public static final Item RETRACT_HELMET = armor("retract_helmet", ArmorItem.Type.HELMET);
    public static final Item RETRACT_CHEST = armor("retract_chest", ArmorItem.Type.CHESTPLATE);
    public static final Item RETRACT_LEGS = armor("retract_legs", ArmorItem.Type.LEGGINGS);
    public static final Item RETRACT_BOOTS = armor("retract_boots", ArmorItem.Type.BOOTS);

    public static final Block ALTAR = block("darkin_altar", 4, 7);
    public static final Block SPIRIT_SOURCE = newBlock("spirit_source", new Block(BlockBehaviour.Properties.of().strength(5).noLootTable().lightLevel(state -> 13)), true);
    public static final Block SPIRIT_WOOD = block("spirit_wood", 2, 0);
    public static final Block VOID_ORE = newBlock("void_ore", new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(2, 5), BlockBehaviour.Properties.of().strength(3.5f, 6).requiresCorrectToolForDrops().lightLevel(state -> 4)), true);
    public static final Block HEX_CACHE = block("hex_cache", 3, 7);
    public static final Block PORTAL_A = newBlock("hex_gate_a", new GateBlock(true), true);
    public static final Block PORTAL_B = newBlock("hex_gate_b", new GateBlock(false), true);
    public static final Block TURRET_KIT = block("turret_kit", 3, 0);
    public static final Block CHEM_STAND = newBlock("chemical_stand", new BrewingStandBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BREWING_STAND)), true);
    public static final Block CHEM_GREEN = block("chemical_green", 2, 8);
    public static final Block CHEM_VIOLET = block("chemical_violet", 2, 8);
    public static final Block CHEM_AMBER = block("chemical_amber", 2, 8);
    public static final Block NOX_BANNER = block("noxian_banner", 2, 4);
    public static final Block FERTILE_SOIL = newBlock("fertile_soil", new FarmBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND).randomTicks()) {
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            WorldMechanics.fertile(level, pos, random);
        }
    }, true);
    public static final Block DUMMY_KIT = block("dummy_kit", 1, 0);
    public static final Block LIMB = block("fallen_limb", 1, 0);
    public static final Block LAMP = newBlock("robot_light", new Block(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable().replaceable().lightLevel(state -> 13)) {
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) { return net.minecraft.world.phys.shapes.Shapes.empty(); }

        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            level.removeBlock(pos, false);
        }
    }, false);

    private Content() { }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, RuneOrigins.id("origins"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.runeorigins.origins")).icon(() -> new ItemStack(VOID_CRYSTAL))
            .displayItems((context, entries) -> ITEMS.values().forEach(entries::accept)).build());
    }

    private static Item simple(String name) { return simple(name, 64); }
    private static Item simple(String name, int stacks) { return newItem(name, new Item(new Item.Properties().stacksTo(stacks))); }
    private static Item usable(String name, int stacks) { return newItem(name, new RuneItem(name, new Item.Properties().stacksTo(stacks))); }
    private static Item relic(String name, int damage, float speed) { return newItem(name, new SwordItem(Tiers.DIAMOND, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, damage, speed)))); }
    private static Item armor(String name, ArmorItem.Type type) {
        return newItem(name, new ArmorItem(name.startsWith("retract_") ? RETRACTABLE : HEXTECH, type, new Item.Properties().durability(type.getDurability(20))));
    }

    private static Holder<ArmorMaterial> armorMaterial(String name, int head, int legs, int chest, int feet) {
        Map<ArmorItem.Type, Integer> armor = Map.of(ArmorItem.Type.HELMET, head, ArmorItem.Type.LEGGINGS, legs,
            ArmorItem.Type.CHESTPLATE, chest, ArmorItem.Type.BOOTS, feet, ArmorItem.Type.BODY, chest);
        ArmorMaterial material = new ArmorMaterial(armor, 13, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON,
            () -> net.minecraft.world.item.crafting.Ingredient.of(Items.COPPER_INGOT), java.util.List.of(new ArmorMaterial.Layer(RuneOrigins.id(name))), 1, 0);
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, RuneOrigins.id(name), material);
    }
    private static <T extends Item> T newItem(String name, T item) {
        ITEMS.put(name, item);
        return Registry.register(BuiltInRegistries.ITEM, RuneOrigins.id(name), item);
    }
    private static Block block(String name, float hardness, int light) {
        return newBlock(name, new Block(BlockBehaviour.Properties.of().strength(hardness, 6).lightLevel(state -> light)), true);
    }
    private static <T extends Block> T newBlock(String name, T block, boolean item) {
        BLOCKS.put(name, block);
        Registry.register(BuiltInRegistries.BLOCK, RuneOrigins.id(name), block);
        if (item) newItem(name, new BlockItem(block, new Item.Properties()));
        return block;
    }

    public static CompoundTag data(ItemStack stack) { return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    public static boolean isRetractable(ItemStack s) { return s.is(RETRACT_HELMET) || s.is(RETRACT_CHEST) || s.is(RETRACT_LEGS) || s.is(RETRACT_BOOTS); }
    public static boolean isIngot(ItemStack s) { return s.is(INGOTS) || BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_ingot"); }
    public static boolean knowsTech(Player p) { return OriginState.of(p).techBookRead; }

    public static net.minecraft.world.food.FoodProperties cooked(Player p, ItemStack food, net.minecraft.world.food.FoodProperties original) {
        if (OriginState.of(p).origin != Origin.VASTAYA) return original;
        var cooked = food.is(Items.BEEF) ? Items.COOKED_BEEF : food.is(Items.CHICKEN) ? Items.COOKED_CHICKEN
            : food.is(Items.PORKCHOP) ? Items.COOKED_PORKCHOP : food.is(Items.MUTTON) ? Items.COOKED_MUTTON
            : food.is(Items.RABBIT) ? Items.COOKED_RABBIT : food.is(Items.COD) ? Items.COOKED_COD
            : food.is(Items.SALMON) ? Items.COOKED_SALMON : null;
        return cooked == null ? original : cooked.components().get(DataComponents.FOOD);
    }

    private static final class GateBlock extends Block {
        private final boolean first;
        GateBlock(boolean first) { super(BlockBehaviour.Properties.of().strength(3, 6).lightLevel(state -> 6)); this.first = first; }

        @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
            if (level instanceof ServerLevel server && !state.is(previous.getBlock())) WorldState.get(server).gate(pos, first, true);
        }

        @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
            if (level instanceof ServerLevel server && !state.is(replacement.getBlock())) WorldState.get(server).gate(pos, first, false);
            super.onRemove(state, level, pos, replacement, moving);
        }
    }

    public static int mineral(ItemStack s) {
        if (s.is(Items.COAL) || s.is(Items.COPPER_INGOT) || s.is(Items.RAW_COPPER) || s.is(Items.REDSTONE) || s.is(Items.QUARTZ) || s.is(Items.LAPIS_LAZULI)) return 2;
        if (s.is(Items.IRON_INGOT) || s.is(Items.GOLD_INGOT) || s.is(Items.RAW_GOLD) || s.is(Items.RAW_IRON) || s.is(Items.AMETHYST_SHARD) || s.is(Items.EMERALD)) return 4;
        if (s.is(Items.DIAMOND) || s.is(Items.NETHERITE_SCRAP) || s.is(VOID_CRYSTAL)) return 6;
        if (s.is(Items.NETHERITE_INGOT) || s.is(HEX_GEM)) return 9;
        return isIngot(s) ? 3 : 0;
    }

    public static boolean eatMineral(ServerPlayer p, ItemStack stack) {
        int nutrition = mineral(stack);
        if (nutrition == 0 || !p.getFoodData().needsFood() || p.isShiftKeyDown() || stack.is(VOID_CRYSTAL)) return false;
        stack.shrink(1);
        p.getFoodData().eat(nutrition, nutrition >= 6 ? .8f : nutrition >= 4 ? .55f : .3f);
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_GOLEM_REPAIR, net.minecraft.sounds.SoundSource.PLAYERS, 1, .95f);
        return true;
    }

    public static boolean useCoolingCharge(ServerPlayer p) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = p.getItemInHand(hand);
            int charge = data(stack).getInt("Charge");
            if (!stack.is(COOLING_ORB) || charge < 1) continue;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, nbt -> nbt.putInt("Charge", charge - 1));
            return true;
        }
        return false;
    }

    private static final class MissileArmor extends ArmorItem {
        MissileArmor() { super(HEXTECH, Type.CHESTPLATE, new Item.Properties().durability(Type.CHESTPLATE.getDurability(20))); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!player.isShiftKeyDown()) return super.use(level, player, hand);
            if (player instanceof ServerPlayer p && !p.getCooldowns().isOnCooldown(this) && Powers.consume(p, Items.FIRE_CHARGE, 1)) {
                WorldMechanics.missiles(p);
                p.getCooldowns().addCooldown(this, 200);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }

    private static final class RuneItem extends Item {
        private final String kind;
        RuneItem(String kind, Properties settings) { super(settings); this.kind = kind; }

        @Override public int getUseDuration(ItemStack stack, LivingEntity living) { return this == SHURIKEN ? 24 : 0; }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return this == SHURIKEN ? UseAnim.BOW : UseAnim.NONE; }

        @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int remaining) {
            if (this != SHURIKEN || !(living instanceof ServerPlayer p)) return;
            int charge = getUseDuration(stack, p) - remaining;
            if (charge >= 5) {
                WorldMechanics.shuriken(p, Math.min(1f, charge / 20f));
                if (!p.isCreative()) stack.shrink(1);
                p.getCooldowns().addCooldown(this, 8);
            }
        }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (this == SHURIKEN) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            ServerPlayer p = (ServerPlayer) player;
            OriginState s = OriginState.of(p);
            boolean used = switch (kind) {
                case "pirate_rum" -> { Powers.drink(p); yield true; }
                case "certificate" -> { s.certificate = Powers.now(p) + 12000; Powers.message(p, "Certificado válido por dez minutos."); yield true; }
                case "piltover_pass" -> { s.permit = Powers.now(p) + 12000; Powers.message(p, "Acesso a Piltover válido por dez minutos."); yield true; }
                case "spirit_tonic" -> { Powers.reset(p); RuneNetwork.sync(p); yield true; }
                case "oil" -> { if (s.origin != Origin.ROBOT) yield false; s.rust = Math.max(0, s.rust - 65); yield true; }
                case "robot_part" -> { if (s.origin != Origin.ROBOT || s.limbs == 0) yield false; s.limbs--; Powers.updateBody(p, s); p.heal(10); yield true; }
                case "void_crystal" -> WorldMechanics.evolve(p);
                case "ice_wall" -> { WorldMechanics.throwIce(p); yield true; }
                case "repair_kit" -> {
                    ItemStack equipment = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                    if (!equipment.isDamaged()) { Powers.message(p, "Segure o equipamento danificado na outra mão."); yield false; }
                    equipment.setDamageValue(0);
                    yield true;
                }
                case "satchel" -> {
                    if (s.origin != Origin.PIRATE) { Powers.message(p, "O saco pertence à tripulação pirata."); yield false; }
                    var storage = new SatchelInventory(stack);
                    p.openMenu(new SimpleMenuProvider((id, inv, viewer) -> new HopperMenu(id, inv, storage), Component.literal("Saco protegido de pirata")));
                    yield false;
                }
                case "tech_book" -> {
                    s.techBookRead = true;
                    WorldMechanics.unlockRecipes(p);
                    p.sendSystemMessage(Component.literal("Projetos hextec descobertos. Consulte o livro de receitas para construir os equipamentos."));
                    yield false;
                }
                case "chem_book" -> {
                    WorldMechanics.unlockRecipes(p);
                    p.sendSystemMessage(Component.literal("Bancada química: use pó de blaze como combustível. Cristal do Vazio + poção estranha: levitação. Gema hextec + poção estranha: pressa. Pétala espiritual + poção estranha: absorção."));
                    yield false;
                }
                case "cooling_orb" -> {
                    int charge = data(stack).getInt("Charge");
                    if (charge >= 180 || !Powers.consume(p, Items.ICE, 1)) yield false;
                    int updated = Math.min(180, charge + 60);
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("Charge", updated));
                    Powers.message(p, "Esfera glacial: " + updated + " s de carga.");
                    yield false;
                }
                default -> false;
            };
            if (used && !p.isCreative()) stack.shrink(1);
            return InteractionResultHolder.success(stack);
        }
    }
}
