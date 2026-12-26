package cc.sighs.handheldmoon.mixin.embeddium;

import cc.sighs.handheldmoon.dynamiclight.DynamicLightRenderHelper;
import cc.sighs.handheldmoon.dynamiclight.EntityLightVertexConsumer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.vertex.attributes.CommonVertexAttribute;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Optional interface: the ordinary consumer never links Embeddium classes when it is absent. */
@Mixin(value = EntityLightVertexConsumer.class, remap = false)
public abstract class SodiumEntityLightVertexConsumerMixin implements VertexBufferWriter {
    @Shadow @Final protected VertexConsumer delegate;
    @Shadow @Final protected int coefficient;

    @Override
    public boolean canUseIntrinsics() {
        return VertexBufferWriter.tryOf(delegate) != null;
    }

    @Override
    public boolean isFullWriter() {
        return canUseIntrinsics();
    }

    @Override
    public void push(MemoryStack stack, long pointer, int count, VertexFormatDescription format) {
        VertexBufferWriter writer = VertexBufferWriter.of(delegate);
        if (!format.containsElement(CommonVertexAttribute.COLOR)) {
            writer.push(stack, pointer, count, format);
            return;
        }
        // The caller may reuse this buffer (glint/multiple consumers). Never tint it in place.
        int bytes = Math.multiplyExact(count, format.stride());
        int frame = stack.getPointer();
        boolean nativeCopy = bytes > Math.min(frame, 16384);
        long copy = nativeCopy ? MemoryUtil.nmemAllocChecked(bytes) : stack.nmalloc(4, bytes);
        try {
            MemoryUtil.memCopy(pointer, copy, bytes);
            int offset = format.getElementOffset(CommonVertexAttribute.COLOR);
            int abgr = (coefficient & 0xFF00FF00)
                    | (coefficient & 0xFF) << 16 | (coefficient >>> 16 & 0xFF);
            for (int i = 0; i < count; i++) {
                long color = copy + (long) i * format.stride() + offset;
                MemoryUtil.memPutInt(color, DynamicLightRenderHelper.multiplyArgb(MemoryUtil.memGetInt(color), abgr));
            }
            writer.push(stack, copy, count, format);
        } finally {
            if (nativeCopy) {
                MemoryUtil.nmemFree(copy);
            }
            stack.setPointer(frame);
        }
    }
}
