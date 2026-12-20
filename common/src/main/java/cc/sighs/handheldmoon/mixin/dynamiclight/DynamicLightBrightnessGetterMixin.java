package cc.sighs.handheldmoon.mixin.dynamiclight;

import cc.sighs.handheldmoon.dynamiclight.DynamicLightRenderHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelRenderer.BrightnessGetter.class)
public interface DynamicLightBrightnessGetterMixin {
    // Use the final light value even if another mod returns early from its own injection.
    @WrapMethod(method = "lambda$static$0", remap = false)
    private static int handheldmoon$applyDynamicBlockLight(
            BlockAndLightGetter level,
            BlockPos pos,
            Operation<Integer> original
    ) {
        int packedLight = original.call(level, pos);
        return level.getBlockState(pos).isSolidRender()
                ? packedLight : DynamicLightRenderHelper.apply(pos, packedLight);
    }
}
