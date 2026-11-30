package org.moliyy.tinkers_rainbow.entity;

import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;


public class FunnelEntity extends Entity {

    /**
     * 相对玩家视角的四个方位 (right, forward)：随视角旋转，并整体后移，
     * 避免浮游炮挡在准星前。right 向右为正，forward 向前为正。
     */
    private static final double[][] LOCAL_OFFSETS = {
            {1.05, -0.05},
            {-1.05, -0.05},
            {1.05, -2.15},
            {-1.05, -2.15}
    };

    private static final double ORBIT_HEIGHT = 1.35D;
    /** 光束每 10 tick 结算一次伤害；单次伤害 = 玩家当前攻击力（含手持武器）。 */
    private static final int FIRE_INTERVAL = 10;
    private static final double RANGE = 16.0D;

    private static final EntityDataAccessor<Integer> DATA_SLOT =
            SynchedEntityData.defineId(FunnelEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Vector3f> DATA_AIM =
            SynchedEntityData.defineId(FunnelEntity.class, EntityDataSerializers.VECTOR3);

    /** 当前目标位置（世界坐标），用于客户端绘制信标光束。 */
    private static final EntityDataAccessor<Vector3f> DATA_TARGET =
            SynchedEntityData.defineId(FunnelEntity.class, EntityDataSerializers.VECTOR3);

    /** 是否有有效目标（控制光束是否绘制）。 */
    private static final EntityDataAccessor<Boolean> DATA_HAS_TARGET =
            SynchedEntityData.defineId(FunnelEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerUUID;
    private int fireCooldown;

    public FunnelEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_SLOT, 0);
        builder.define(DATA_AIM, new Vector3f());
        builder.define(DATA_TARGET, new Vector3f());
        builder.define(DATA_HAS_TARGET, false);
    }

    /** 客户端渲染使用：目标位置（无目标时无意义）。 */
    public Vector3f getTargetPosition() {
        return this.entityData.get(DATA_TARGET);
    }

    /** 客户端渲染使用：当前是否有目标（决定是否画信标光束）。 */
    public boolean hasBeamTarget() {
        return this.entityData.get(DATA_HAS_TARGET);
    }

    public Vector3f getAimDirection() {
        return this.entityData.get(DATA_AIM);
    }

    public void setOwner(Player owner) {
        this.ownerUUID = owner.getUUID();
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setSlot(int slot) {
        this.entityData.set(DATA_SLOT, slot & 3);
    }

    public int getSlot() {
        return this.entityData.get(DATA_SLOT);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        Player owner = getOwnerPlayer();
        if (owner == null || owner.isRemoved() || !owner.isAlive()) {
            discard();
            return;
        }
        followOwner(owner);
        LivingEntity target = findTarget(owner);
        if (target != null) {
            Vec3 eye = target.getEyePosition();
            Vec3 direction = eye.subtract(position());
            if (direction.lengthSqr() > 1.0E-6D) {
                Vec3 normalized = direction.normalize();
                this.entityData.set(DATA_AIM,
                        new Vector3f((float) normalized.x, (float) normalized.y, (float) normalized.z));
            }
            // 同步目标位置与“有目标”标记，客户端据此绘制信标光束
            this.entityData.set(DATA_TARGET, new Vector3f((float) eye.x, (float) eye.y, (float) eye.z));
            this.entityData.set(DATA_HAS_TARGET, true);
            if (--fireCooldown <= 0) {
                fire(owner, target);
                fireCooldown = FIRE_INTERVAL;
            }
        } else {
            this.entityData.set(DATA_AIM, new Vector3f());
            this.entityData.set(DATA_HAS_TARGET, false);
        }
    }

    private Player getOwnerPlayer() {
        if (ownerUUID == null || !(level() instanceof ServerLevel server)) {
            return null;
        }
        return server.getPlayerByUUID(ownerUUID);
    }

    private void followOwner(Player owner) {
        double[] offset = LOCAL_OFFSETS[getSlot() & 3];
        double bob = Math.sin((owner.tickCount + getSlot() * 20) * 0.12D) * 0.12D;
        // 把 (right, forward) 依据玩家视角 yaw 旋转到世界坐标，浮游炮随视角一起转
        double yaw = Math.toRadians(owner.getYRot());
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double dx = cos * offset[0] - sin * offset[1];
        double dz = sin * offset[0] + cos * offset[1];
        Vec3 target = new Vec3(
                owner.getX() + dx,
                owner.getY() + ORBIT_HEIGHT + bob,
                owner.getZ() + dz);
        Vec3 current = position();
        Vec3 next = current.add(target.subtract(current).scale(0.35D));
        setPos(next.x, next.y, next.z);
        setDeltaMovement(Vec3.ZERO);
    }

    private LivingEntity findTarget(Player owner) {
        AABB box = getBoundingBox().inflate(RANGE);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity candidate : level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.isSpectator() && e instanceof Enemy)) {
            double dist = candidate.distanceToSqr(this);
            if (dist < bestDist) {
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }

    private void fire(Player owner, LivingEntity target) {
        double damage = owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (damage <= 0.0D || !target.isAlive() || target.isRemoved()) {
            return;
        }
        // 单次伤害 = 玩家当前攻击力（随玩家手持武器/攻击力属性实时变化）
        target.hurt(level().damageSources().indirectMagic(this, owner), (float) damage);
        // 光束本体由客户端 FunnelRenderer 用 BeaconRenderer 绘制，服务端不再发离散粒子
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUUID != null) {
            tag.putUUID("Owner", ownerUUID);
        }
        tag.putInt("Slot", getSlot());
        tag.putInt("FireCooldown", fireCooldown);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            ownerUUID = tag.getUUID("Owner");
        }
        setSlot(tag.getInt("Slot"));
        fireCooldown = tag.getInt("FireCooldown");
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }
}
