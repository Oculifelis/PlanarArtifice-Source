package com.primalartifice.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.RenderTypeGroup;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.joml.Vector3f;

/**
 * Connected glass (compact CTM): a full cube whose frame disappears where it touches the same glass, so a wall reads as
 * one pane. Each face is cut into four 8x8 quadrants, and each quadrant takes the same quadrant of one of five tiles,
 * chosen by the two side neighbours and the diagonal: {@code all} (the full frame, nothing joined), {@code horizontal}
 * (top/bottom frame only), {@code vertical} (left/right frame only), {@code corners} (inner-corner pixels only) and
 * {@code inner} (no frame).
 *
 * <p>Block model JSON: {@code {"loader": "primalartifice:connected", "connects_to": "#ns:tag", "render_type": ...,
 * "textures": {"all", "horizontal", "vertical", "corners", "inner"}}}. A neighbour joins when it is in
 * {@code connects_to} and its own face on that side is not covered by the same tag. A tile whose texture is missing
 * falls back to {@code all}.
 */
public final class ConnectedModel implements IDynamicBakedModel {
    private static final ModelProperty<Long> KEY = new ModelProperty<>();
    private static final String[] TILES = {"all", "horizontal", "vertical", "corners", "inner"};
    private static final int ALL = 0, HORIZONTAL = 1, VERTICAL = 2, CORNERS = 3, INNER = 4;
    /** 5^i: the place value of quadrant i (face * 4 + quadrant) in a key; 5^24 fits in a long. */
    private static final long[] POW5 = new long[24];

    static {
        POW5[0] = 1;
        for (int i = 1; i < POW5.length; i++) {
            POW5[i] = POW5[i - 1] * 5;
        }
    }

    private final TagKey<Block> connectsTo;
    /** [face][quadrant][tile]: quadrants are top-left, top-right, bottom-left, bottom-right as the texture reads. */
    private final BakedQuad[][][] quads;
    private final TextureAtlasSprite particle;
    private final RenderTypeGroup group;
    private final ChunkRenderTypeSet renderTypes;
    private final boolean ao;
    private final Map<Long, List<List<BakedQuad>>> faces = new ConcurrentHashMap<>();

    private ConnectedModel(TagKey<Block> connectsTo, BakedQuad[][][] quads, TextureAtlasSprite particle,
                           RenderTypeGroup group, boolean ao) {
        this.connectsTo = connectsTo;
        this.quads = quads;
        this.particle = particle;
        this.group = group;
        this.renderTypes = group.isEmpty() ? null : ChunkRenderTypeSet.of(group.block());
        this.ao = ao;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        return ModelData.builder().with(KEY, key(level, pos)).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType renderType) {
        if (side == null) {
            return List.of();
        }
        Long key = data.get(KEY);
        return faces(key == null ? 0L : key).get(side.ordinal());
    }

    private List<List<BakedQuad>> faces(long key) {
        return faces.computeIfAbsent(key, k -> {
            BakedQuad[][] out = new BakedQuad[6][4];
            for (Direction face : Direction.values()) {
                for (int i = 0; i < 4; i++) {
                    out[face.ordinal()][i] = quads[face.ordinal()][i][(int) (k / POW5[face.ordinal() * 4 + i] % 5)];
                }
            }
            return java.util.Arrays.stream(out).map(List::of).toList();
        });
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return renderTypes != null ? renderTypes : IDynamicBakedModel.super.getRenderTypes(state, rand, data);
    }

    @Override
    public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
        return group.isEmpty() ? IDynamicBakedModel.super.getRenderTypes(stack, fabulous)
                : List.of(fabulous ? group.entityFabulous() : group.entity());
    }

    @Override
    public boolean useAmbientOcclusion() {
        return ao;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particle;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    public ItemTransforms getTransforms() {
        return ItemTransforms.NO_TRANSFORMS;
    }

    /** One base-5 digit per quadrant (its tile), 24 quadrants; 0 is the full frame everywhere. */
    private long key(BlockAndTintGetter level, BlockPos pos) {
        long key = 0;
        for (Direction face : Direction.values()) {
            Direction up = up(face), right = right(face);
            for (int q = 0; q < 4; q++) {
                Direction v = q < 2 ? up : up.getOpposite();
                Direction h = (q & 1) == 0 ? right.getOpposite() : right;
                boolean joinV = joins(level, pos.relative(v), face), joinH = joins(level, pos.relative(h), face);
                int tile = joinV && joinH ? (joins(level, pos.relative(v).relative(h), face) ? INNER : CORNERS)
                        : joinV ? VERTICAL : joinH ? HORIZONTAL : ALL;
                key += tile * POW5[face.ordinal() * 4 + q];
            }
        }
        return key;
    }

    private boolean joins(BlockAndTintGetter level, BlockPos at, Direction face) {
        return level.getBlockState(at).is(connectsTo) && !level.getBlockState(at.relative(face)).is(connectsTo);
    }

    /** The world direction that is "up" on the face's texture (vanilla's default face UVs). */
    private static Direction up(Direction face) {
        return switch (face) {
            case DOWN -> Direction.SOUTH;
            case UP -> Direction.NORTH;
            default -> Direction.UP;
        };
    }

    /** The world direction that is "right" on the face's texture. */
    private static Direction right(Direction face) {
        return switch (face) {
            case DOWN, UP, SOUTH -> Direction.EAST;
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case EAST -> Direction.NORTH;
        };
    }

    /** The element corners whose default UVs are the texture rectangle u0..u1, v0..v1 on this face. */
    private static Vector3f[] corners(Direction face, float u0, float v0, float u1, float v1) {
        return switch (face) {
            case DOWN -> new Vector3f[]{new Vector3f(u0, 0, 16 - v1), new Vector3f(u1, 0, 16 - v0)};
            case UP -> new Vector3f[]{new Vector3f(u0, 16, v0), new Vector3f(u1, 16, v1)};
            case NORTH -> new Vector3f[]{new Vector3f(16 - u1, 16 - v1, 0), new Vector3f(16 - u0, 16 - v0, 0)};
            case SOUTH -> new Vector3f[]{new Vector3f(u0, 16 - v1, 16), new Vector3f(u1, 16 - v0, 16)};
            case WEST -> new Vector3f[]{new Vector3f(0, 16 - v1, u0), new Vector3f(0, 16 - v0, u1)};
            case EAST -> new Vector3f[]{new Vector3f(16, 16 - v1, 16 - u1), new Vector3f(16, 16 - v0, 16 - u0)};
        };
    }

    public record Unbaked(TagKey<Block> connectsTo) implements IUnbakedGeometry<Unbaked> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            TextureAtlasSprite[] sprites = new TextureAtlasSprite[TILES.length];
            for (int t = 0; t < TILES.length; t++) {
                sprites[t] = spriteGetter.apply(context.getMaterial(TILES[t]));
            }
            // A tile whose texture is not there yet shows the full frame instead of the missing-texture checkerboard.
            for (int t = 1; t < sprites.length; t++) {
                if (sprites[t].contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                    sprites[t] = sprites[ALL];
                }
            }
            FaceBakery bakery = new FaceBakery();
            BakedQuad[][][] quads = new BakedQuad[6][4][sprites.length];
            for (Direction face : Direction.values()) {
                for (int q = 0; q < 4; q++) {
                    float u0 = (q & 1) * 8, v0 = (q >> 1) * 8;
                    Vector3f[] c = corners(face, u0, v0, u0 + 8, v0 + 8);
                    BlockElementFace element = new BlockElementFace(face, -1, "",
                            new BlockFaceUV(new float[]{u0, v0, u0 + 8, v0 + 8}, 0));
                    for (int t = 0; t < sprites.length; t++) {
                        quads[face.ordinal()][q][t] = bakery.bakeQuad(c[0], c[1], element, sprites[t], face,
                                BlockModelRotation.X0_Y0, null, true);
                    }
                }
            }
            ResourceLocation hint = context.getRenderTypeHint();
            RenderTypeGroup group = hint == null ? RenderTypeGroup.EMPTY : context.getRenderType(hint);
            return new ConnectedModel(connectsTo, quads, sprites[ALL], group, context.useAmbientOcclusion());
        }
    }

    public static final class Loader implements IGeometryLoader<Unbaked> {
        public static final Loader INSTANCE = new Loader();

        @Override
        public Unbaked read(JsonObject json, JsonDeserializationContext ctx) throws JsonParseException {
            String tag = GsonHelper.getAsString(json, "connects_to");
            if (tag.startsWith("#")) {
                tag = tag.substring(1);
            }
            return new Unbaked(TagKey.create(Registries.BLOCK, ResourceLocation.parse(tag)));
        }
    }
}
