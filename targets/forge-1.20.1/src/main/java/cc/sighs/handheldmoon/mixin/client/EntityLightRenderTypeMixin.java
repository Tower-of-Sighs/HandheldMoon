package cc.sighs.handheldmoon.mixin.client;

import cc.sighs.handheldmoon.dynamiclight.EntityLightMaterial;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.RenderType$CompositeRenderType")
public abstract class EntityLightRenderTypeMixin extends RenderStateShard implements EntityLightMaterial {
    @Accessor("state")
    protected abstract RenderType.CompositeState handheldmoon$state();

    private EntityLightRenderTypeMixin(String name, Runnable setup, Runnable clear) {
        super(name, setup, clear);
    }

    @Override
    public boolean handheldmoon$acceptsEntityLight() {
        return !name.startsWith("text") && !name.startsWith("forge_text")
                && !name.equals("entity_translucent_emissive")
                && ((EntityLightMaterial) (Object) handheldmoon$state()).handheldmoon$acceptsEntityLight();
    }
}
