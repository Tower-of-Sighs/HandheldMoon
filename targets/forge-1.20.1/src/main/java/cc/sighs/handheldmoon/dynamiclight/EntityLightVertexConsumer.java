package cc.sighs.handheldmoon.dynamiclight;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;

/** Owns one render's tint; never changes a shared model or relies on global render state. */
public class EntityLightVertexConsumer implements VertexConsumer {
    protected final VertexConsumer delegate;
    protected final int coefficient;

    public EntityLightVertexConsumer(VertexConsumer delegate, int coefficient) {
        this.delegate = delegate;
        this.coefficient = coefficient;
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        delegate.color(red * (coefficient >>> 16 & 255) / 255,
                green * (coefficient >>> 8 & 255) / 255, blue * (coefficient & 255) / 255, alpha);
        return this;
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                       float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        // Keep BufferBuilder's ordinary fast vertex method available without Embeddium too.
        delegate.vertex(x, y, z, red * (coefficient >>> 16 & 255) / 255.0f,
                green * (coefficient >>> 8 & 255) / 255.0f, blue * (coefficient & 255) / 255.0f,
                alpha, u, v, overlay, light, normalX, normalY, normalZ);
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        delegate.endVertex();
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        delegate.defaultColor(red * (coefficient >>> 16 & 255) / 255,
                green * (coefficient >>> 8 & 255) / 255, blue * (coefficient & 255) / 255, alpha);
    }

    @Override
    public void unsetDefaultColor() {
        delegate.unsetDefaultColor();
    }

    @Override
    public VertexConsumer misc(VertexFormatElement element, int... rawData) {
        delegate.misc(element, rawData);
        return this;
    }

    @Override
    public int applyBakedLighting(int light, ByteBuffer data) {
        return delegate.applyBakedLighting(light, data);
    }

    @Override
    public void applyBakedNormals(Vector3f normal, ByteBuffer data, Matrix3f transform) {
        delegate.applyBakedNormals(normal, data, transform);
    }
}
