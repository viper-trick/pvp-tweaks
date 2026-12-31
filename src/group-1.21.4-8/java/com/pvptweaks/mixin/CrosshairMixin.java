package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.CrosshairRenderer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public class CrosshairMixin {

    /** Only the crosshair itself is replaced: Minecraft still draws its attack indicator below it. */
    @WrapOperation(
            method = "renderCrosshair",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIII)V"),
            require = 0)
    private void pvptweaks$drawCrosshair(GuiGraphics context, Function<ResourceLocation, RenderType> pipeline,
            ResourceLocation sprite,
            int x, int y, int width, int height, Operation<Void> original) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.customCrosshairEnabled || mc.player == null || mc.player.isSpectator()) {
            original.call(context, pipeline, sprite, x, y, width, height);
            return;
        }
        Window window = mc.getWindow();
        float scale = (float) window.getGuiScale();
        context.pose().pushPose();
        context.pose().scale(1.0f / scale, 1.0f / scale, 1.0f);
        CrosshairRenderer.drawNative(context, window.getWidth() / 2, window.getHeight() / 2, cfg,
                window.getHeight() / 1080.0f);
        context.pose().popPose();
    }
}
