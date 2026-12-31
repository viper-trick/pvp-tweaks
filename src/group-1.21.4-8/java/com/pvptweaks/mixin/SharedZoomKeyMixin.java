package com.pvptweaks.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.PvpTweaksClient;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Up to 1.21.8 a key can do only one thing, and C already belongs to "Save Hotbar Activator".
 * This lets the zoom key work next to whatever else uses the same key, as in later versions.
 */
@Mixin(KeyMapping.class)
public abstract class SharedZoomKeyMixin {

    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private int clickCount;

    @Inject(method = "click", at = @At("TAIL"))
    private static void pvptweaks$click(InputConstants.Key key, CallbackInfo ci) {
        if (pvptweaks$isHiddenZoom(key)) ((SharedZoomKeyMixin) (Object) PvpTweaksClient.zoomKeyBinding).clickCount++;
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void pvptweaks$set(InputConstants.Key key, boolean held, CallbackInfo ci) {
        if (pvptweaks$isHiddenZoom(key)) PvpTweaksClient.zoomKeyBinding.setDown(held);
    }

    @Unique
    private static boolean pvptweaks$isHiddenZoom(InputConstants.Key key) {
        KeyMapping zoom = PvpTweaksClient.zoomKeyBinding;
        return zoom != null && !zoom.isUnbound() && MAP.get(key) != zoom
                && KeyBindingHelper.getBoundKeyOf(zoom).equals(key);
    }
}
