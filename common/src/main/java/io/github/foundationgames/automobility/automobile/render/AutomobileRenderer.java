package io.github.foundationgames.automobility.automobile.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.foundationgames.automobility.automobile.AutomobileEngine;
import io.github.foundationgames.automobility.automobile.WheelBase;
import io.github.foundationgames.automobility.automobile.render.attachment.front.FrontAttachmentRenderModel;
import io.github.foundationgames.automobility.automobile.render.attachment.rear.RearAttachmentRenderModel;
import io.github.foundationgames.automobility.entity.AutomobileEntity;
import io.github.foundationgames.automobility.util.AUtils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public enum AutomobileRenderer {;
    public static void render(
            PoseStack pose, SubmitNodeCollector collector, int light, int overlay,
            float tickDelta, RenderableAutomobile automobile
    ) {
        var frame = automobile.getFrame();
        var wheels = automobile.getWheels();
        var engine = automobile.getEngine();

        var skidEffectModel = AutomobileModels.getSkidEffectModel();
        var exhaustFumesModel = AutomobileModels.getExhaustFumesModel();

        pose.pushPose();

        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(automobile.getAutomobileYaw(tickDelta) + 180));

        float chassisRaise = wheels.model().radius() / 16;
        float bounce = automobile.getSuspensionBounce(tickDelta) * 0.048f;

        var frameModel = AutomobileModels.getModel(automobile.getFrame().model().modelId());
        var wheelModel = AutomobileModels.getModel(automobile.getWheels().model().modelId());
        var engineModel = AutomobileModels.getModel(automobile.getEngine().model().modelId());
        var rearAttachmentModel = AutomobileModels.getModel(automobile.getRearAttachmentType().model().modelId());
        var frontAttachmentModel = AutomobileModels.getModel(automobile.getFrontAttachmentType().model().modelId());

        pose.translate(0, -chassisRaise, 0);

        // Frame, engine, exhaust
        pose.pushPose();

        pose.translate(0, bounce + (automobile.engineRunning() ? (Math.cos((automobile.getTime() + tickDelta) * 2.7) / 156) : 0), 0);
        var frameTexture = frame.model().texture();
        var engineTexture = engine.model().texture();
        if (!frame.isEmpty() && frameModel != null) {
            draw(pose, collector, frameModel, frameTexture, light, overlay, () -> {});
        }

        var ePos = frame.model().enginePos().scale(1.0 / 16);
        pose.translate(ePos.x(), -ePos.y(), -ePos.z());
        pose.mulPose(Axis.YP.rotationDegrees(180));
        if (!engine.isEmpty() && engineModel != null) {
            draw(pose, collector, engineModel, engineTexture, light, overlay, () -> {});
        }

        RenderType exhaustType = null;
        Identifier[] exhaustTexes;
        if (automobile.getBoostTimer() > 0) {
            exhaustTexes = ExhaustFumesModel.FLAME_TEXTURES;
            int index = (int)(automobile.getTime() % exhaustTexes.length);
            exhaustType = RenderTypes.eyes(exhaustTexes[index]);
        } else if (automobile.engineRunning()) {
            exhaustTexes = ExhaustFumesModel.SMOKE_TEXTURES;
            int index = (int)Math.floor(((automobile.getTime() + tickDelta) / 1.5f) % exhaustTexes.length);
            exhaustType = RenderTypes.entityTranslucent(exhaustTexes[index]);
        }
        if (exhaustType != null) {
            for (AutomobileEngine.ExhaustPos exhaust : engine.model().exhausts()) {
                pose.pushPose();

                pose.translate(exhaust.x() / 16, -exhaust.y() / 16, exhaust.z() / 16);
                pose.mulPose(Axis.YP.rotationDegrees(exhaust.yaw()));
                pose.mulPose(Axis.XP.rotationDegrees(exhaust.pitch()));
                AutoModel.submit(pose, collector, exhaustType, (m, v) -> exhaustFumesModel.renderToBuffer(m, v, light, overlay, 0xFFFFFFFF));

                pose.popPose();
            }
        }
        pose.popPose();

        // WHEELS ----------------------------------------
        var wPoses = frame.model().wheelBase().wheels();

        if (!wheels.isEmpty() && wheelModel != null) {
            float wheelAngle = automobile.getWheelAngle(tickDelta);
            int wheelCount = automobile.getWheelCount();

            for (var pos : wPoses) {
                if (wheelCount <= 0) {
                    break;
                }

                float scale = pos.scale();
                float wheelRadius = wheels.model().radius() - (wheels.model().radius() * (scale - 1));
                pose.pushPose();

                pose.translate(pos.right() / 16, wheelRadius / 16, -pos.forward() / 16);

                if (pos.end() == WheelBase.WheelEnd.FRONT) pose.mulPose(Axis.YP.rotationDegrees(automobile.getSteering(tickDelta) * 27));
                pose.translate(0, -chassisRaise, 0);
                pose.mulPose(Axis.XP.rotationDegrees(wheelAngle));
                pose.scale(scale, scale, scale);

                pose.mulPose(Axis.YP.rotationDegrees(180 + pos.yaw()));

                draw(pose, collector, wheelModel, wheels.model().texture(), light, overlay, () -> {});

                pose.popPose();

                wheelCount--;
            }
        }

        // Rear Attachment
        var rearAtt = automobile.getRearAttachmentType();
        if (!rearAtt.isEmpty() && rearAttachmentModel != null) {
            pose.pushPose();
            pose.translate(0, chassisRaise, frame.model().rearAttachmentPos() / 16);
            pose.mulPose(Axis.YN.rotationDegrees(automobile.getAutomobileYaw(tickDelta) - automobile.getRearAttachmentYaw(tickDelta)));

            pose.translate(0, 0, rearAtt.model().pivotDistPx() / 16);
            var rearAttachment = automobile.getRearAttachment();
            float wheelRadians = (float) Math.toRadians(automobile.getWheelAngle(tickDelta));
            draw(pose, collector, rearAttachmentModel, rearAtt.model().texture(), light, overlay, () -> {
                if (rearAttachmentModel instanceof RearAttachmentRenderModel rm) {
                    rm.setRenderState(rearAttachment, wheelRadians, tickDelta);
                }
            });
            pose.popPose();
        }

        // Front Attachment
        var frontAtt = automobile.getFrontAttachmentType();
        if (!frontAtt.isEmpty() && frontAttachmentModel != null) {
            pose.pushPose();
            pose.translate(0, 0, frame.model().frontAttachmentPos() / -16);

            var frontAttachment = automobile.getFrontAttachment();
            draw(pose, collector, frontAttachmentModel, frontAtt.model().texture(), light, overlay, () -> {
                if (frontAttachmentModel instanceof FrontAttachmentRenderModel fm) {
                    fm.setRenderState(frontAttachment, chassisRaise, tickDelta);
                }
            });
            pose.popPose();
        }

        // Skid effects
        if ((automobile.getTurboCharge() > AutomobileEntity.SMALL_TURBO_TIME || automobile.debris()) && automobile.automobileOnGround()) {
            var skidTexes = SkidEffectModel.COOL_SPARK_TEXTURES;
            boolean bright = true;
            float r = 1;
            float g = 1;
            float b = 1;
            if (automobile.getTurboCharge() > AutomobileEntity.LARGE_TURBO_TIME) {
                skidTexes = SkidEffectModel.FLAME_TEXTURES;
            } else if (automobile.getTurboCharge() > AutomobileEntity.MEDIUM_TURBO_TIME) {
                skidTexes = SkidEffectModel.HOT_SPARK_TEXTURES;
            } else if (automobile.debris()) {
                skidTexes = SkidEffectModel.DEBRIS_TEXTURES;
                var c = automobile.debrisColor();
                r = c.x() * 0.85f;
                g = c.y() * 0.85f;
                b = c.z() * 0.85f;
                bright = false;
            }
            int index = (int)Math.floor(((automobile.getTime() + tickDelta) / 1.5f) % skidTexes.length);
            var skidType = bright ? RenderTypes.eyes(skidTexes[index]) : RenderTypes.entityCutout(skidTexes[index]);
            int skidColor = AUtils.colorToInt(0.6f, r, g, b);

            for (var pos : wPoses) {
                if (pos.end() == WheelBase.WheelEnd.BACK) {
                    float scale = pos.scale();
                    float heightOffset = wheels.model().radius();
                    float wheelRadius = wheels.model().radius() * scale;
                    float wheelWidth =  (wheels.model().width() / 16) * scale;
                    float back = (wheelRadius > 2) ? (float) (Math.sqrt((wheelRadius * wheelRadius) - Math.pow(wheelRadius - 2, 2)) - 0.85) / 16 : 0.08f;
                    pose.pushPose();

                    float[] skids;
                    switch (pos.side()) {
                        case RIGHT -> skids = new float[] {1};
                        case LEFT -> skids = new float[] {-1};
                        default -> skids = new float[] {-1, 1};
                    }

                    for (float s : skids) {
                        pose.pushPose();
                        pose.translate((pos.right() / 16) + (wheelWidth * s), heightOffset / 16, (-pos.forward() / 16) + back);
                        pose.scale(s, 1, -1);
                        AutoModel.submit(pose, collector, skidType, (m, v) -> skidEffectModel.renderToBuffer(m, v, light, overlay, skidColor));
                        pose.popPose();
                    }
                    pose.popPose();
                }
            }
        }
        // -----------------------------------------------

        pose.popPose();
    }

    private static void draw(PoseStack pose, SubmitNodeCollector collector, AutoModel model, Identifier texture,
                             int light, int overlay, Runnable prepare) {
        AutoModel.submit(pose, collector, model.renderType(texture), (m, v) -> {
            prepare.run();
            model.renderToBuffer(m, v, light, overlay, 0xFFFFFFFF);
        });
        if (model instanceof BaseModel base) {
            prepare.run();
            base.doOtherLayerRender(pose, collector, light, overlay);
        }
    }
}
