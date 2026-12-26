package cc.sighs.handheldmoon.mixin.client;

import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderStateShard.BooleanStateShard.class)
public interface BooleanRenderStateAccessor {
    @Accessor("enabled")
    boolean handheldmoon$isEnabled();
}
