package io.github.foundationgames.automobility.fabric.block.render;

import io.github.foundationgames.automobility.block.AutomobilityBlocks;
import io.github.foundationgames.automobility.block.model.SlopeUnbakedModel;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import org.joml.Matrix4f;

public enum FabricSlopeModels {;
    public static void register() {
        ModelLoadingPlugin.register(plugin -> {
            register(plugin, AutomobilityBlocks.SLOPE.require(), false, false);
            register(plugin, AutomobilityBlocks.STEEP_SLOPE.require(), true, false);
            register(plugin, AutomobilityBlocks.SLOPE_WITH_DASH_PANEL.require(), false, true);
            register(plugin, AutomobilityBlocks.STEEP_SLOPE_WITH_DASH_PANEL.require(), true, true);
        });
    }

    private static void register(ModelLoadingPlugin.Context plugin, Block block, boolean steep, boolean dash) {
        plugin.registerBlockStateResolver(block, context -> {
            for (var state : context.block().getStateDefinition().getPossibleStates()) {
                context.setModel(state, new Root(steep, dash));
            }
        });
    }

    private record Root(boolean steep, boolean dash) implements BlockStateModel.UnbakedRoot {
        @Override
        public BlockStateModel bake(BlockState state, ModelBaker baker) {
            var type = steep ? SlopeUnbakedModel.Type.STEEP :
                    state.getValue(BlockStateProperties.HALF) == Half.TOP ? SlopeUnbakedModel.Type.TOP : SlopeUnbakedModel.Type.BOTTOM;
            var panel = !dash ? null : state.getValue(BlockStateProperties.POWERED) ?
                    SlopeUnbakedModel.TEX_DASH_PANEL_OFF : SlopeUnbakedModel.TEX_DASH_PANEL;
            var sprites = new SlopeUnbakedModel(type, panel, dash ? SlopeUnbakedModel.TEX_DASH_PANEL_FRAME : null);
            float yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() - 180;

            return new FabricSlopeBakedModel(sprites.bake(baker.sprites()), new Matrix4f().rotateY((float) Math.toRadians(-yaw)));
        }

        @Override
        public Object visualEqualityGroup(BlockState state) {
            return state;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
        }
    }
}
