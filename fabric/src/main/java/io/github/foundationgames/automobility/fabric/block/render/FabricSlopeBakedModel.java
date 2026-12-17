package io.github.foundationgames.automobility.fabric.block.render;

import io.github.foundationgames.automobility.block.model.SlopeBakedModel;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBlockStateModel;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix4f;

import java.util.List;
import java.util.function.Predicate;

public class FabricSlopeBakedModel implements BlockStateModel, FabricBlockStateModel {
    private final SlopeBakedModel geometry;
    private final Matrix4f rotation;

    public FabricSlopeBakedModel(SlopeBakedModel geometry, Matrix4f rotation) {
        this.geometry = geometry;
        this.rotation = rotation;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockModelPart> parts) {
    }

    @Override
    public TextureAtlasSprite particleIcon() {
        return this.geometry.getFrameSprite(null, null);
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state,
                          RandomSource random, Predicate<Direction> cullTest) {
        var geo = new FabricGeometryBuilder(emitter, this.rotation);
        boolean left = false;
        boolean right = false;

        if (state.getBlock() instanceof HorizontalDirectionalBlock) {
            var dir = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            left = level.getBlockState(pos.relative(dir.getCounterClockWise(Direction.Axis.Y))) == state;
            right = level.getBlockState(pos.relative(dir.getClockWise(Direction.Axis.Y))) == state;
        }

        this.geometry.buildSlopeGeometry(this.geometry.getFrameSprite(level, pos), geo,
                this.geometry.getFrameColor(level, pos), left, right);
    }
}
