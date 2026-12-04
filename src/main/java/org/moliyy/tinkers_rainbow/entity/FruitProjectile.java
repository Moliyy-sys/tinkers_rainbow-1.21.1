package org.moliyy.tinkers_rainbow.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;


public class FruitProjectile extends ThrowableItemProjectile {

    public static final float DEFAULT_DAMAGE = 1.0F;
    private float damage = DEFAULT_DAMAGE;

    public FruitProjectile(EntityType<? extends FruitProjectile> type, Level level) {
        super(type, level);
    }

    public FruitProjectile(Level level, LivingEntity owner, ItemStack stack, float damage) {
        super(RainbowEntityTypes.FRUIT_PROJECTILE.get(), owner, level);
        this.setItem(stack.copyWithCount(1));
        this.damage = damage;
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return Items.APPLE;
    }

    public float getDamage() {
        return this.damage;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        DamageSource source = this.damageSources().thrown(this, owner == null ? this : owner);
        target.hurt(source, this.damage);
        this.discard();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("FruitDamage", this.damage);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("FruitDamage")) {
            this.damage = tag.getFloat("FruitDamage");
        }
    }
}
