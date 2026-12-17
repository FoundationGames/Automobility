package io.github.foundationgames.automobility.automobile.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

public abstract class AutoModel {
    private final Function<Identifier, RenderType> renderType;

    protected AutoModel(Function<Identifier, RenderType> renderType) {
        this.renderType = renderType;
    }

    public final RenderType renderType(Identifier texture) {
        return this.renderType.apply(texture);
    }

    public abstract void renderToBuffer(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color);

    /**
     * Queues geometry for later drawing. The drawing code runs after all submissions, so anything that poses a
     * shared model has to happen inside it.
     */
    public static void submit(PoseStack matrices, SubmitNodeCollector collector, RenderType type, Drawing drawing) {
        collector.submitCustomGeometry(matrices, type, (pose, vertices) -> {
            var stack = new PoseStack();
            stack.last().set(pose);
            drawing.draw(stack, vertices);
        });
    }

    @FunctionalInterface
    public interface Drawing {
        void draw(PoseStack matrices, VertexConsumer vertices);
    }
}
