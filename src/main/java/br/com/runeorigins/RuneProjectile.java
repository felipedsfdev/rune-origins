package br.com.runeorigins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class RuneProjectile extends ThrowableItemProjectile {
    public static final EntityType<RuneProjectile> SHURIKEN = register("thrown_shuriken");
    public static final EntityType<RuneProjectile> ICE = register("thrown_ice");

    private static EntityType<RuneProjectile> register(String name) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, RuneOrigins.id(name), EntityType.Builder.<RuneProjectile>of(RuneProjectile::new, MobCategory.MISC)
            .sized(.25f, .25f).clientTrackingRange(6).updateInterval(2).build(null));
    }

    public static void register() { }

    public RuneProjectile(EntityType<? extends RuneProjectile> type, Level level) { super(type, level); }

    @Override protected Item getDefaultItem() { return getType() == ICE ? Content.ICE_WALL : Content.SHURIKEN; }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide || isRemoved()) return;
        if (getType() == ICE) {
            BlockPos center = hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : BlockPos.containing(hit.getLocation());
            WorldMechanics.iceWall(level(), center, getDirection());
        } else if (hit instanceof EntityHitResult collision) {
            float damage = (float) (2 + Math.min(6, 2.4 * getDeltaMovement().length()));
            collision.getEntity().hurt(damageSources().thrown(this, getOwner()), damage);
        }
        discard();
    }
}
