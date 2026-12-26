package cc.sighs.handheldmoon.mixin.client;

import cc.sighs.handheldmoon.dynamiclight.EntityLightMaterial;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.CompositeState.class)
public abstract class EntityLightCompositeStateMixin implements EntityLightMaterial {
    @Accessor("lightmapState")
    protected abstract RenderStateShard.LightmapStateShard handheldmoon$lightmapState();

    @Override
    public boolean handheldmoon$acceptsEntityLight() {
        return ((BooleanRenderStateAccessor) handheldmoon$lightmapState()).handheldmoon$isEnabled();
    }
}
