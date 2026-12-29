package com.pvptweaks.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.pvptweaks.glint.GlintTypes;
import com.pvptweaks.glint.MaceGlint;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An item and its glint are drawn at the same time, so our glints need buffers of their own like Minecraft's. */
@Mixin(RenderBuffers.class)
public abstract class GlintBuffersMixin {
    @Shadow
    private static void put(Object2ObjectLinkedOpenHashMap<RenderType, ByteBufferBuilder> buffers, RenderType type) {}

    @Inject(method = "put", at = @At("TAIL"))
    private static void pvptweaks$addGlints(Object2ObjectLinkedOpenHashMap<RenderType, ByteBufferBuilder> buffers, RenderType type,
                                            CallbackInfo ci) {
        if (type != RenderType.glint() && type != RenderType.glintTranslucent()) return;
        put(buffers, GlintTypes.get(type, MaceGlint.DENSITY));
        put(buffers, GlintTypes.get(type, MaceGlint.BREACH));
    }
}
