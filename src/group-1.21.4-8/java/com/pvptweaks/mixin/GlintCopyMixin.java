package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintCopy;
import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(RenderStateShard.class)
public abstract class GlintCopyMixin implements GlintCopy {
    @Shadow @Final @Mutable private Runnable setupState;

    @Override
    public Object pvptweaks$copyWith(Runnable extraSetup) {
        Runnable vanilla = setupState;
        try {
            // The copy keeps everything of the original; only its setup is swapped, on this object, around the cloning
            setupState = () -> {
                vanilla.run();
                extraSetup.run();
            };
            return super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        } finally {
            setupState = vanilla;
        }
    }
}
