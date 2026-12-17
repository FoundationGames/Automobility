package io.github.foundationgames.automobility.block.model;

import com.google.common.collect.ImmutableMap;
import io.github.foundationgames.automobility.Automobility;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.SpriteGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Which sprites a slope needs, and how to turn them into geometry. */
public record SlopeUnbakedModel(Type type, @Nullable Identifier plateInnerTex, @Nullable Identifier plateOuterTex) {
    public static final Identifier TEX_FRAME = Automobility.rl("block/slope_frame");
    public static final Identifier TEX_DASH_PANEL = Automobility.rl("block/dash_panel");
    public static final Identifier TEX_DASH_PANEL_OFF = Automobility.rl("block/dash_panel_off");
    public static final Identifier TEX_DASH_PANEL_FRAME = Automobility.rl("block/dash_panel_frame");

    public SlopeBakedModel bake(SpriteGetter sprites) {
        return new SlopeBakedModel(sprite(sprites, TEX_FRAME), createFrameTexOverrides(sprites),
                this.plateInnerTex != null ? sprite(sprites, this.plateInnerTex) : null,
                this.plateOuterTex != null ? sprite(sprites, this.plateOuterTex) : null, this.type);
    }

    // TODO: Something better than this that supports other mods and resource packs
    private static Map<BlockState, TextureAtlasSprite> createFrameTexOverrides(SpriteGetter sprites) {
        return ImmutableMap.of(
                Blocks.GRASS_BLOCK.defaultBlockState(), vanillaSprite(sprites, "block/grass_block_top"),
                Blocks.PODZOL.defaultBlockState(), vanillaSprite(sprites, "block/podzol_top"),
                Blocks.MYCELIUM.defaultBlockState(), vanillaSprite(sprites, "block/mycelium_top"),
                Blocks.CRIMSON_NYLIUM.defaultBlockState(), vanillaSprite(sprites, "block/crimson_nylium"),
                Blocks.WARPED_NYLIUM.defaultBlockState(), vanillaSprite(sprites, "block/warped_nylium")
        );
    }

    private static TextureAtlasSprite vanillaSprite(SpriteGetter sprites, String name) {
        return sprite(sprites, Identifier.withDefaultNamespace(name));
    }

    private static TextureAtlasSprite sprite(SpriteGetter sprites, Identifier id) {
        return sprites.get(new Material(TextureAtlas.LOCATION_BLOCKS, id), () -> "automobility slope");
    }

    public enum Type {
        BOTTOM, TOP, STEEP
    }
}
