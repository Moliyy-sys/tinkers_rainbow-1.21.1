package org.moliyy.tinkers_rainbow.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.entity.FunnelEntity;


public class FunnelRenderer extends EntityRenderer<FunnelEntity> {

    private static final float MODEL_SCALE = 0.45F;
    /** 模型几何中心在 Blockbench 坐标中的位置（单位：格）。 */
    private static final float CENTER_X = 0.5F;
    private static final float CENTER_Y = 0.5F;
    private static final float CENTER_Z = 0.5F;
    private static final Vector3f TIP_AXIS = new Vector3f(0.0F, -1.0F, 0.0F);

    private static final ResourceLocation PLACEHOLDER =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID,
                    "textures/entity/funnel/dark_metal.png");

    public FunnelRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull FunnelEntity entity) {
        return PLACEHOLDER;
    }

    @Override
    public void render(FunnelEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        // 以实体中心为旋转中心
        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        Vector3f aim = entity.getAimDirection();
        if (aim.lengthSquared() > 0.01F) {
            Quaternionf rotation = new Quaternionf().rotationTo(TIP_AXIS, aim.normalize());
            poseStack.mulPose(rotation);
        }
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
        poseStack.translate(-CENTER_X, -CENTER_Y, -CENTER_Z);

        FunnelModel.render(poseStack, buffers, 0x00F000F0);
        poseStack.popPose();

        renderBeam(entity, partialTick, poseStack, buffers);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }


    private void renderBeam(FunnelEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        if (!entity.hasBeamTarget()) {
            return;
        }
        Vector3f target = entity.getTargetPosition();
        double startX = entity.getX();
        double startY = entity.getY() + entity.getBbHeight() * 0.5D;
        double startZ = entity.getZ();
        Vec3 direction = new Vec3(target.x - startX, target.y - startY, target.z - startZ);
        double distance = direction.length();
        if (distance < 1.0E-4D) {
            return;
        }
        Vector3f unit = new Vector3f(
                (float) (direction.x / distance),
                (float) (direction.y / distance),
                (float) (direction.z / distance));

        poseStack.pushPose();
        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);

        poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), unit));

        poseStack.translate(-0.5D, 0.0D, -0.5D);
        BeaconRenderer.renderBeaconBeam(poseStack, buffers, BeaconRenderer.BEAM_LOCATION,
                partialTick, 1.0F, entity.level().getGameTime(), 0, (int) Math.ceil(distance),
                0xFFFFFFFF, 0.12F, 0.25F);
        poseStack.popPose();
    }
}
