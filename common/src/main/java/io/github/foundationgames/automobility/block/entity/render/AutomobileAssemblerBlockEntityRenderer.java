package io.github.foundationgames.automobility.block.entity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.foundationgames.automobility.automobile.render.AutomobileRenderer;
import io.github.foundationgames.automobility.block.entity.AutomobileAssemblerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AutomobileAssemblerBlockEntityRenderer implements BlockEntityRenderer<AutomobileAssemblerBlockEntity, AutomobileAssemblerBlockEntityRenderer.State> {
    public static class State extends BlockEntityRenderState {
        private AutomobileAssemblerBlockEntity assembler;
        private float tickDelta;
    }

    public AutomobileAssemblerBlockEntityRenderer(BlockEntityRendererProvider.Context blockEntityCtx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AutomobileAssemblerBlockEntity entity, State state, float tickDelta, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickDelta, cameraPos, crumbling);
        state.assembler = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
        var entity = state.assembler;
        var textRenderer = Minecraft.getInstance().font;

        matrices.pushPose();
        matrices.translate(0.5, 0.75 - (entity.getWheels().model().radius() / 16), 0.5);
        AutomobileRenderer.render(matrices, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.tickDelta, entity);
        matrices.popPose();

        matrices.pushPose();
        matrices.translate(0.5, 0, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-state.blockState.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        matrices.translate(0, 0.372, 0.501);
        matrices.scale(0.008f, -0.008f, 0.008f);

        for (var text : entity.label) {
            collector.submitText(matrices, -0.5f * textRenderer.width(text), 0, text.getVisualOrderText(), true,
                    Font.DisplayMode.POLYGON_OFFSET, state.lightCoords, 0xFFFFFFFF, 0, 0);
            matrices.translate(0, 12, 0);
        }

        matrices.popPose();
    }
}
