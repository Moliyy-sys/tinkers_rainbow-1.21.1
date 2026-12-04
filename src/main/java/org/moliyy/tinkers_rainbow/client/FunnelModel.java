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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;

import org.joml.Matrix4f;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

public final class FunnelModel {

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "models/entity/funnel.json");
    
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

                    ResourceLocation parsed = ResourceLocation.parse(entry.getValue().getAsString());
                    String path = parsed.getPath();
                    if (!path.startsWith("textures/")) {
                        path = "textures/" + path;
                    }
                    if (!path.endsWith(".png")) {
                        path = path + ".png";
                    }
                    ResourceLocation fullPath = ResourceLocation.fromNamespaceAndPath(parsed.getNamespace(), path);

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
                    addFace(faces, "north", from, to, textureWidth, textureHeight);
                    addFace(faces, "south", from, to, textureWidth, textureHeight);
                    addFace(faces, "west", from, to, textureWidth, textureHeight);
                    addFace(faces, "east", from, to, textureWidth, textureHeight);
                    addFace(faces, "up", from, to, textureWidth, textureHeight);
                    addFace(faces, "down", from, to, textureWidth, textureHeight);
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


    private static void addFace(JsonObject faces, String direction, float[] from, float[] to,
                                float textureWidth, float textureHeight) {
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
