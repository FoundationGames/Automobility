package io.github.foundationgames.automobility.entity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.foundationgames.automobility.automobile.render.AutomobileRenderer;
import io.github.foundationgames.automobility.entity.AutomobileEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

public class AutomobileEntityRenderer extends EntityRenderer<AutomobileEntity, AutomobileEntityRenderer.State> {
    public static class State extends EntityRenderState {
        private AutomobileEntity automobile;
        private float tickDelta;
    }

    public AutomobileEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AutomobileEntity entity, State state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.automobile = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    protected AABB getBoundingBoxForCulling(AutomobileEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        var entity = state.automobile;

        pose.pushPose();
        float offsetY = entity.getDisplacement().getVerticalOffset(state.tickDelta, entity);
        var rotation = new Quaternionf();
        entity.getDisplacement().getAngular(state.tickDelta, rotation);

        pose.translate(0, offsetY, 0);
        pose.mulPose(rotation);

        AutomobileRenderer.render(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.tickDelta, entity);
        pose.popPose();
    }
}
