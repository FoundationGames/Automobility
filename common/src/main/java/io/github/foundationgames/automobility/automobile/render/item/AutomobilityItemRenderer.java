package io.github.foundationgames.automobility.automobile.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.foundationgames.automobility.Automobility;
import io.github.foundationgames.automobility.automobile.AutomobileComponent;
import io.github.foundationgames.automobility.automobile.AutomobileEngine;
import io.github.foundationgames.automobility.automobile.AutomobileFrame;
import io.github.foundationgames.automobility.automobile.AutomobileWheel;
import io.github.foundationgames.automobility.automobile.render.AutoModel;
import io.github.foundationgames.automobility.automobile.render.AutomobileModels;
import io.github.foundationgames.automobility.automobile.render.AutomobileRenderer;
import io.github.foundationgames.automobility.automobile.render.BaseModel;
import io.github.foundationgames.automobility.item.AutomobileComponentItem;
import io.github.foundationgames.automobility.item.AutomobilityItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;
import java.util.function.Function;

/** Draws the vehicle and vehicle part items, selected by the "kind" field of their item definition. */
public class AutomobilityItemRenderer implements SpecialModelRenderer<ItemStack> {
    private final String kind;

    private AutomobilityItemRenderer(String kind) {
        this.kind = kind;
    }

    public static void register() {
        SpecialModelRenderers.ID_MAPPER.put(Automobility.rl("automobility"), Unbaked.CODEC);
    }

    @Override
    public ItemStack extractArgument(ItemStack stack) {
        return stack.copy();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> extents) {
        for (int i = 0; i < 8; i++) {
            extents.accept(new Vector3f((i & 1) == 0 ? -0.5f : 1.5f, (i & 2) == 0 ? -0.5f : 1.5f, (i & 4) == 0 ? -0.5f : 1.5f));
        }
    }

    @Override
    public void submit(ItemStack stack, ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector,
                       int light, int overlay, boolean foil, int outlineColor) {
        if (stack == null || Minecraft.getInstance().level == null) return;

        pose.pushPose();
        switch (this.kind) {
            case "automobile" -> vehicle(stack, pose, collector, light, overlay);
            case "frame" -> part(AutomobilityItems.AUTOMOBILE_FRAME.require(), stack, pose, collector, light, overlay,
                    t -> t.model().modelId(), t -> t.model().texture(), t -> 1 / ((t.model().lengthPx() / 16) * 0.77f));
            case "wheel" -> part(AutomobilityItems.AUTOMOBILE_WHEEL.require(), stack, pose, collector, light, overlay,
                    t -> t.model().modelId(), t -> t.model().texture(), t -> 6 / t.model().radius());
            case "engine" -> part(AutomobilityItems.AUTOMOBILE_ENGINE.require(), stack, pose, collector, light, overlay,
                    t -> t.model().modelId(), t -> t.model().texture(), t -> 1f);
            case "rear_attachment" -> part(AutomobilityItems.REAR_ATTACHMENT.require(), stack, pose, collector, light, overlay,
                    t -> t.model().modelId(), t -> t.model().texture(), t -> 1f);
            case "front_attachment" -> part(AutomobilityItems.FRONT_ATTACHMENT.require(), stack, pose, collector, light, overlay,
                    t -> t.model().modelId(), t -> t.model().texture(), t -> t.model().scale());
            default -> {
            }
        }
        pose.popPose();
    }

    private static void vehicle(ItemStack stack, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
        var data = stack.get(AutomobilityItems.COMPONENT_AUTOMOBILE_DATA.require());
        if (data == null) return;

        var registries = Minecraft.getInstance().level.registryAccess();
        var frame = registries.lookupOrThrow(AutomobileFrame.REGISTRY).get(data.frame());
        var wheel = registries.lookupOrThrow(AutomobileWheel.REGISTRY).get(data.wheel());
        var engine = registries.lookupOrThrow(AutomobileEngine.REGISTRY).get(data.engine());
        if (frame.isEmpty() || wheel.isEmpty() || engine.isEmpty()) return;

        float wheelDist = frame.get().value().model().lengthPx() / 16;
        float scale = 1 / (wheelDist * 0.77f);
        pose.scale(scale, scale, scale);
        AutomobileRenderer.render(pose, collector, light, overlay, 0f,
                new SimpleRenderableAutomobile(frame.get().value(), engine.get().value(), wheel.get().value()));
    }

    private static <T extends AutomobileComponent<T>, V> void part(
            AutomobileComponentItem<T, V> item, ItemStack stack, PoseStack pose, SubmitNodeCollector collector,
            int light, int overlay, Function<T, Identifier> modelId, Function<T, Identifier> texture, Function<T, Float> scaleOf) {
        var component = item.getComponent(stack, Minecraft.getInstance().level.registryAccess());
        if (!item.isVisible(component)) return;

        var model = AutomobileModels.getModel(modelId.apply(component));
        if (model == null) return;

        float scale = scaleOf.apply(component);
        pose.translate(0.5, 0, 0.5);
        pose.scale(scale, -scale, -scale);

        AutoModel.submit(pose, collector, model.renderType(texture.apply(component)), (m, v) -> {
            if (model instanceof BaseModel base) base.setDefaultState(0);
            model.renderToBuffer(m, v, light, overlay, 0xFFFFFFFF);
        });
        if (model instanceof BaseModel base) {
            base.setDefaultState(0);
            base.doOtherLayerRender(pose, collector, light, overlay);
        }
    }

    public record Unbaked(String kind) implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> CODEC = Codec.STRING.fieldOf("kind").xmap(Unbaked::new, Unbaked::kind);

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext context) {
            return new AutomobilityItemRenderer(this.kind);
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
