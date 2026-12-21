package git.nova.mave_rats.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RatItemInHandModel {

    private static final ResourceLocation MODEL_LOCATION =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "rat_in_hand.json");
    private static final ResourceLocation BROWN_SPRITE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "entity/rat/rat_brown");
    private static final ResourceLocation GRAY_SPRITE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "entity/rat/rat_gray");
    private static final ResourceLocation WHITE_SPRITE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "entity/rat/rat_white");

    private static final ItemTransform.Deserializer ITEM_TRANSFORM_DESERIALIZER = new ItemTransform.Deserializer();

    private final List<BlockElement> elements;
    private final ItemTransforms transforms;
    private final Map<RatEntity.Variant, BakedMesh> meshes = new EnumMap<>(RatEntity.Variant.class);

    private RatItemInHandModel(List<BlockElement> elements, ItemTransforms transforms) {
        this.elements = elements;
        this.transforms = transforms;
    }

    public static RatItemInHandModel load() throws IOException {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Resource resource = resourceManager.getResourceOrThrow(MODEL_LOCATION);
        try (Reader reader = resource.openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            return parse(root);
        }
    }

    public void render(RatEntity.Variant variant, ItemDisplayContext displayContext, PoseStack poseStack,
                       VertexConsumer consumer, int packedLight, int packedOverlay) {
        List<BakedQuad> quads = meshFor(variant).quads;
        boolean leftHand = displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        transforms.getTransform(displayContext).apply(leftHand, poseStack);
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        PoseStack.Pose pose = poseStack.last();
        for (BakedQuad quad : quads) {
            consumer.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        }
        poseStack.popPose();
    }

    private BakedMesh meshFor(RatEntity.Variant variant) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(spriteFor(variant));
        BakedMesh mesh = meshes.get(variant);
        if (mesh == null || mesh.sprite != sprite) {
            mesh = new BakedMesh(sprite, bakeQuads(sprite));
            meshes.put(variant, mesh);
        }
        return mesh;
    }

    private static ResourceLocation spriteFor(RatEntity.Variant variant) {
        return switch (variant) {
            case GRAY -> GRAY_SPRITE;
            case WHITE -> WHITE_SPRITE;
            default -> BROWN_SPRITE;
        };
    }

    private List<BakedQuad> bakeQuads(TextureAtlasSprite sprite) {
        FaceBakery faceBakery = new FaceBakery();
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockElement element : elements) {
            for (Map.Entry<Direction, BlockElementFace> entry : element.faces.entrySet()) {
                quads.add(faceBakery.bakeQuad(
                        element.from,
                        element.to,
                        entry.getValue(),
                        sprite,
                        entry.getKey(),
                        BlockModelRotation.X0_Y0,
                        element.rotation,
                        element.shade
                ));
            }
        }
        return List.copyOf(quads);
    }

    private static RatItemInHandModel parse(JsonObject root) {
        String formatVersion = GsonHelper.getAsString(root, "format_version", "");
        if (!"1.9.0".equals(formatVersion)) {
            throw new JsonParseException("Unsupported format_version '" + formatVersion + "' (expected 1.9.0)");
        }

        List<BlockElement> elements = new ArrayList<>();
        if (root.has("elements")) {
            for (JsonElement element : root.getAsJsonArray("elements")) {
                elements.add(parseElement(element.getAsJsonObject()));
            }
        }
        ItemTransforms transforms = parseTransforms(root);
        return new RatItemInHandModel(elements, transforms);
    }

    private static BlockElement parseElement(JsonObject json) {
        Vector3f from = readVector3f(json, "from");
        Vector3f to = readVector3f(json, "to");
        BlockElementRotation rotation = parseRotation(json.get("rotation"));
        Map<Direction, BlockElementFace> faces = new EnumMap<>(Direction.class);
        JsonObject facesJson = GsonHelper.getAsJsonObject(json, "faces");
        for (Map.Entry<String, JsonElement> entry : facesJson.entrySet()) {
            Direction direction = Direction.byName(entry.getKey());
            if (direction == null) {
                throw new JsonParseException("Unknown facing: " + entry.getKey());
            }
            faces.put(direction, parseFace(entry.getValue().getAsJsonObject()));
        }
        if (faces.isEmpty()) {
            throw new JsonParseException("Expected between 1 and 6 unique faces, got 0");
        }
        boolean shade = GsonHelper.getAsBoolean(json, "shade", true);
        return new BlockElement(from, to, faces, rotation, shade);
    }

    @Nullable
    private static BlockElementRotation parseRotation(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        JsonObject json = element.getAsJsonObject();
        Vector3f origin = readVector3f(json, "origin");
        origin.mul(0.0625F);
        Direction.Axis axis = Direction.Axis.byName(GsonHelper.getAsString(json, "axis").toLowerCase(Locale.ROOT));
        if (axis == null) {
            throw new JsonParseException("Invalid rotation axis");
        }
        float angle = GsonHelper.getAsFloat(json, "angle");
        boolean rescale = GsonHelper.getAsBoolean(json, "rescale", false);
        return new BlockElementRotation(origin, axis, angle, rescale);
    }

    private static BlockElementFace parseFace(JsonObject json) {
        String cullName = GsonHelper.getAsString(json, "cullface", "");
        Direction cull = cullName.isEmpty() ? null : Direction.byName(cullName);
        int tintIndex = GsonHelper.getAsInt(json, "tintindex", -1);
        String texture = GsonHelper.getAsString(json, "texture");
        BlockFaceUV uv = parseUv(json);
        return new BlockElementFace(cull, tintIndex, texture, uv);
    }

    private static BlockFaceUV parseUv(JsonObject json) {
        float[] uvs = null;
        if (json.has("uv")) {
            JsonArray array = json.getAsJsonArray("uv");
            if (array.size() != 4) {
                throw new JsonParseException("Expected 4 uv values, found: " + array.size());
            }
            uvs = new float[4];
            for (int i = 0; i < uvs.length; i++) {
                uvs[i] = GsonHelper.convertToFloat(array.get(i), "uv[" + i + "]");
            }
        }
        int rotation = GsonHelper.getAsInt(json, "rotation", 0);
        return new BlockFaceUV(uvs, rotation);
    }

    private static Vector3f readVector3f(JsonObject json, String memberName) {
        JsonArray array = GsonHelper.getAsJsonArray(json, memberName);
        if (array.size() != 3) {
            throw new JsonParseException("Expected 3 " + memberName + " values, found: " + array.size());
        }
        return new Vector3f(
                GsonHelper.convertToFloat(array.get(0), memberName + "[0]"),
                GsonHelper.convertToFloat(array.get(1), memberName + "[1]"),
                GsonHelper.convertToFloat(array.get(2), memberName + "[2]")
        );
    }

    private static ItemTransforms parseTransforms(JsonObject root) {
        if (!root.has("display")) {
            return ItemTransforms.NO_TRANSFORMS;
        }
        JsonObject display = GsonHelper.getAsJsonObject(root, "display");

        ItemTransform thirdPersonRight = getTransform(display, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        ItemTransform thirdPersonLeft = getTransform(display, ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
        if (thirdPersonLeft == ItemTransform.NO_TRANSFORM) {
            thirdPersonLeft = thirdPersonRight;
        }

        ItemTransform firstPersonRight = getTransform(display, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        ItemTransform firstPersonLeft = getTransform(display, ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        if (firstPersonLeft == ItemTransform.NO_TRANSFORM) {
            firstPersonLeft = firstPersonRight;
        }

        return new ItemTransforms(
                thirdPersonLeft,
                thirdPersonRight,
                firstPersonLeft,
                firstPersonRight,
                getTransform(display, ItemDisplayContext.HEAD),
                getTransform(display, ItemDisplayContext.GUI),
                getTransform(display, ItemDisplayContext.GROUND),
                getTransform(display, ItemDisplayContext.FIXED),
                com.google.common.collect.ImmutableMap.of()
        );
    }

    private static ItemTransform getTransform(JsonObject display, ItemDisplayContext displayContext) {
        String name = displayContext.getSerializedName();
        if (!display.has(name)) {
            return ItemTransform.NO_TRANSFORM;
        }
        return ITEM_TRANSFORM_DESERIALIZER.deserialize(display.get(name), ItemTransform.class, null);
    }

    private record BakedMesh(TextureAtlasSprite sprite, List<BakedQuad> quads) {
    }
}
