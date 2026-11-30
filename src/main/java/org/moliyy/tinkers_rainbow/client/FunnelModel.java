package org.moliyy.tinkers_rainbow.client;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;

import org.joml.Matrix4f;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/**
 * 读取 Blockbench 导出的 {@code models/entity/funnel.json}（Java Block/Item elements 格式），
 * 把 31 个立方体元素转成可通过 VertexConsumer 直接绘制的面片；支持每个面独立的 UV 与 4 张材质贴图。
 */
public final class FunnelModel {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "models/entity/funnel.json");

    /** 面朝向索引，仅用于排序/调试。 */
    private record Face(float[] positions, float[] uv, int texture) {
    }

    private static final List<Face> FACES = new ArrayList<>();
    private static final Map<Integer, ResourceLocation> TEXTURES = new HashMap<>();
    private static boolean loaded = false;
    private static boolean failed = false;

    private FunnelModel() {
    }

    private static void load() {
        if (loaded || failed) {
            return;
        }
        loaded = true;
        try {
            Resource resource = Minecraft.getInstance().getResourceManager()
                    .getResource(MODEL).orElseThrow();
            try (Reader reader = resource.openAsReader()) {
                JsonObject root = GsonHelper.parse(reader);
                JsonArray textureSize = GsonHelper.getAsJsonArray(root, "texture_size", new JsonArray());
                float textureWidth = textureSize.size() >= 2 ? textureSize.get(0).getAsFloat() : 64.0F;
                float textureHeight = textureSize.size() >= 2 ? textureSize.get(1).getAsFloat() : 64.0F;

                JsonObject textures = GsonHelper.getAsJsonObject(root, "textures");
                int index = 0;
                for (Map.Entry<String, JsonElement> entry : textures.entrySet()) {
                    // 模型里的贴图 id 是 "命名空间:entity/funnel/xxx"，而 RenderType 需要完整资源路径
                    // "命名空间:textures/entity/funnel/xxx.png"，否则运行时会因 FileNotFoundException
                    // 退回 missingno（表现为通体红色/紫黑）。
                    ResourceLocation parsed = ResourceLocation.parse(entry.getValue().getAsString());
                    String path = parsed.getPath();
                    if (!path.startsWith("textures/")) {
                        path = "textures/" + path;
                    }
                    if (!path.endsWith(".png")) {
                        path = path + ".png";
                    }
                    ResourceLocation fullPath = ResourceLocation.fromNamespaceAndPath(parsed.getNamespace(), path);
                    // 预加载贴图：加载失败（缺失/路径错）时直接跳过，避免渲染阶段绑定到坏贴图
                    // 导致“通体红色”的 missingno，或异常打断实体渲染批次。
                    try {
                        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(fullPath);
                        if (texture.getId() != AbstractTexture.NOT_ASSIGNED) {
                            TEXTURES.put(index, fullPath);
                        } else {
                            TinkersRainbow.LOGGER.warn("Funnel texture failed to load: {}", fullPath);
                        }
                    } catch (Throwable throwable) {
                        TinkersRainbow.LOGGER.warn("Funnel texture failed to load: {}", fullPath, throwable);
                    }
                    index++;
                }

                for (JsonElement element : GsonHelper.getAsJsonArray(root, "elements")) {
                    JsonObject box = element.getAsJsonObject();
                    float[] from = toFloatArray(GsonHelper.getAsJsonArray(box, "from"));
                    float[] to = toFloatArray(GsonHelper.getAsJsonArray(box, "to"));
                    JsonObject faces = GsonHelper.getAsJsonObject(box, "faces");
                    addFace(faces, "north", from, to, textureWidth, textureHeight, 0);
                    addFace(faces, "south", from, to, textureWidth, textureHeight, 1);
                    addFace(faces, "west", from, to, textureWidth, textureHeight, 2);
                    addFace(faces, "east", from, to, textureWidth, textureHeight, 3);
                    addFace(faces, "up", from, to, textureWidth, textureHeight, 4);
                    addFace(faces, "down", from, to, textureWidth, textureHeight, 5);
                }
            }
        } catch (Exception exception) {
            failed = true;
            TinkersRainbow.LOGGER.warn("Failed to load funnel model", exception);
        }
    }

    private static float[] toFloatArray(JsonArray array) {
        float[] values = new float[array.size()];
        for (int i = 0; i < array.size(); i++) {
            values[i] = array.get(i).getAsFloat();
        }
        return values;
    }

    /**
     * 生成一个面的 4 个顶点（单位：格）。from/to 是 Blockbench 的 1/16 格坐标，
     * UV 是贴图像素坐标，按 texture_size 归一化。
     */
    private static void addFace(JsonObject faces, String direction, float[] from, float[] to,
                                float textureWidth, float textureHeight, int dirIndex) {
        if (!faces.has(direction)) {
            return;
        }
        JsonObject face = faces.getAsJsonObject(direction);
        JsonArray uv = GsonHelper.getAsJsonArray(face, "uv");
        float u1 = uv.get(0).getAsFloat() / textureWidth;
        float v1 = uv.get(1).getAsFloat() / textureHeight;
        float u2 = uv.get(2).getAsFloat() / textureWidth;
        float v2 = uv.get(3).getAsFloat() / textureHeight;
        String tex = GsonHelper.getAsString(face, "texture", "#0");
        int textureIndex = 0;
        try {
            textureIndex = Integer.parseInt(tex.replace("#", ""));
        } catch (NumberFormatException ignored) {
        }

        float x0 = from[0] / 16.0F, y0 = from[1] / 16.0F, z0 = from[2] / 16.0F;
        float x1 = to[0] / 16.0F, y1 = to[1] / 16.0F, z1 = to[2] / 16.0F;
        float[] positions;
        switch (direction) {
            case "north" -> positions = new float[]{x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0};
            case "south" -> positions = new float[]{x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1};
            case "west" -> positions = new float[]{x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0};
            case "east" -> positions = new float[]{x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1};
            case "up" -> positions = new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0};
            default -> positions = new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1};
        }
        FACES.add(new Face(positions, new float[]{u1, v1, u2, v1, u2, v2, u1, v2}, textureIndex));
    }

    /**
     * 把模型画到当前 PoseStack。调用方负责平移/缩放/旋转。
     *
     * <p>注意：{@code MultiBufferSource.BufferSource#getBuffer} 在请求新的 RenderType 时会结束上一个
     * “共享”类型的批次（把 BufferBuilder 收尾）。因此必须先按材质分组、每换一种材质才 getBuffer 一次，
     * 并立刻把该材质的全部面写完，绝不能在持有旧 consumer 时再取新 buffer —— 否则会触发
     * {@code IllegalStateException: Not building!}。</p>
     */
    public static void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        load();
        if (FACES.isEmpty() || TEXTURES.isEmpty()) {
            return;
        }
        Matrix4f pose = poseStack.last().pose();
        for (Map.Entry<Integer, ResourceLocation> entry : TEXTURES.entrySet()) {
            int textureIndex = entry.getKey();
            ResourceLocation texture = entry.getValue();
            if (texture == null) {
                continue;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (Face face : FACES) {
                if (face.texture() != textureIndex) {
                    continue;
                }
                for (int i = 0; i < 4; i++) {
                    consumer.addVertex(pose,
                                    face.positions()[i * 3], face.positions()[i * 3 + 1],
                                    face.positions()[i * 3 + 2])
                            .setColor(255, 255, 255, 255)
                            .setUv(face.uv()[i * 2], face.uv()[i * 2 + 1])
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(packedLight)
                            .setNormal(0.0F, 1.0F, 0.0F);
                }
            }
        }
    }
}
