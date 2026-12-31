package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.CrosshairRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public class CrosshairMixin {

    /** Only the crosshair itself is replaced: Minecraft still draws its attack indicator below it. */
    @WrapOperation(
            method = "extractCrosshair",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),
            require = 0)
    private void pvptweaks$drawCrosshair(GuiGraphicsExtractor context, RenderPipeline pipeline, Identifier sprite,
            int x, int y, int width, int height, Operation<Void> original) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.customCrosshairEnabled || mc.player == null || mc.player.isSpectator()) {
            original.call(context, pipeline, sprite, x, y, width, height);
            return;
        }
        Window window = mc.getWindow();
        float scale = (float) window.getGuiScale();
        context.pose().pushMatrix();
        context.pose().scale(1.0f / scale, 1.0f / scale);
        CrosshairRenderer.drawNative(context, window.getWidth() / 2, window.getHeight() / 2, cfg,
                window.getHeight() / 1080.0f);
        context.pose().popMatrix();
    }
}
