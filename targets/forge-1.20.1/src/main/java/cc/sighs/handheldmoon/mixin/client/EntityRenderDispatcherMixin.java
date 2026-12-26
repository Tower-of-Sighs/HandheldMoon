package cc.sighs.handheldmoon.mixin.client;

import cc.sighs.handheldmoon.dynamiclight.DynamicLightEntityTint;
import cc.sighs.handheldmoon.dynamiclight.EntityLightBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private <E extends Entity> void handheldmoon$tintEntityBuffers(
            EntityRenderer<E> renderer, E entity, float yaw, float partialTick,
            PoseStack pose, MultiBufferSource buffers, int light) {
        renderer.render(entity, yaw, partialTick, pose,
                EntityLightBufferSource.wrap(buffers, DynamicLightEntityTint.entityTint(entity)), light);
    }
}
