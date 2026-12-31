package com.pvptweaks.mixin;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseFireBlock.class)
public class FireRandomTickMixin {

    @Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$blockFireParticles(
            BlockState state, Level world, BlockPos pos, RandomSource random, CallbackInfo ci) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if ("none".equals(cfg.firePreset)) {
            ci.cancel();
            return;
        }
        float density = cfg.getFireEntityScale();
        if (density <= 0.0f) {
            ci.cancel();
            return;
        }
        if (density < 1.0f && random.nextFloat() > density) {
            ci.cancel();
        }
    }
}
