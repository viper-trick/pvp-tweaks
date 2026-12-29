package com.pvptweaks.mixin;

import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws the sample item of a held slider in the hand. The real items are put back right after. */
@Mixin(FirstPersonHandsAndItems.class)
public class SliderHandMixin {
    @Shadow private ItemStack mainHandItem;
    @Shadow private ItemStack offHandItem;
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;
    @Unique private ItemStack pvptweaks$main, pvptweaks$off;
    @Unique private float pvptweaks$mainHeight, pvptweaks$oldMainHeight, pvptweaks$offHeight, pvptweaks$oldOffHeight;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void pvptweaks$showSample(CallbackInfo ci) {
        ItemStack main = SliderPreview.handItem(false), off = SliderPreview.handItem(true);
        if (main != null) {
            pvptweaks$main = mainHandItem;
            pvptweaks$mainHeight = mainHandHeight;
            pvptweaks$oldMainHeight = oMainHandHeight;
            mainHandItem = main;
            mainHandHeight = oMainHandHeight = 1f;
        }
        if (off != null) {
            pvptweaks$off = offHandItem;
            pvptweaks$offHeight = offHandHeight;
            pvptweaks$oldOffHeight = oOffHandHeight;
            offHandItem = off;
            offHandHeight = oOffHandHeight = 1f;
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void pvptweaks$hideSample(CallbackInfo ci) {
        if (pvptweaks$main != null) {
            mainHandItem = pvptweaks$main;
            mainHandHeight = pvptweaks$mainHeight;
            oMainHandHeight = pvptweaks$oldMainHeight;
            pvptweaks$main = null;
        }
        if (pvptweaks$off != null) {
            offHandItem = pvptweaks$off;
            offHandHeight = pvptweaks$offHeight;
            oOffHandHeight = pvptweaks$oldOffHeight;
            pvptweaks$off = null;
        }
    }

    /** A loaded crossbow hides the other hand, and with it the sample. */
    @Inject(method = "isChargedCrossbow", at = @At("HEAD"), cancellable = true)
    private static void pvptweaks$showBothHands(CallbackInfoReturnable<Boolean> cir) {
        if (SliderPreview.handItem(false) != null || SliderPreview.handItem(true) != null) cir.setReturnValue(false);
    }
}
