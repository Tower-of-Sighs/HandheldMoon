package cc.sighs.handheldmoon.dynamiclight;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Decorates only the entity renderer's buffers, leaving dispatcher shadows/fire/debug output alone. */
public final class EntityLightBufferSource implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final int coefficient;

    private EntityLightBufferSource(MultiBufferSource delegate, int coefficient) {
        // A nested entity render replaces its parent's tint instead of multiplying it again.
        this.delegate = delegate instanceof EntityLightBufferSource tinted ? tinted.delegate : delegate;
        this.coefficient = coefficient;
    }

    public static MultiBufferSource wrap(MultiBufferSource delegate, int coefficient) {
        if (coefficient == -1) {
            return delegate instanceof EntityLightBufferSource tinted ? tinted.delegate : delegate;
        }
        return new EntityLightBufferSource(delegate, coefficient);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        // Always re-query: BufferSource may have ended/restarted a shared builder since the last call.
        VertexConsumer consumer = delegate.getBuffer(type);
        if (type instanceof EntityLightMaterial material && !material.handheldmoon$acceptsEntityLight()) {
            return consumer;
        }
        boolean color = false;
        boolean light = false;
        for (VertexFormatElement element : type.format().getElements()) {
            color |= element.getUsage() == VertexFormatElement.Usage.COLOR;
            light |= element.getUsage() == VertexFormatElement.Usage.UV && element.getIndex() == 2;
        }
        return color && light ? new EntityLightVertexConsumer(consumer, coefficient) : consumer;
    }
}
