package cc.sighs.handheldmoon.neoforge.mixin.dynamiclight;

import cc.sighs.handheldmoon.dynamiclight.DynamicLightRenderHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelRenderer.class)
public abstract class DynamicLightLevelRendererMixin {
    // Use the final light value even if another mod returns early from its own injection.
    @WrapMethod(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I")
    private static int handheldmoon$applyDynamicBlockLight(
            BlockAndTintGetter level,
            BlockState state,
            BlockPos pos,
            Operation<Integer> original
    ) {
        int packedLight = original.call(level, state, pos);
        return state.isSolidRender(level, pos)
                ? packedLight : DynamicLightRenderHelper.apply(pos, packedLight);
    }
}
