package com.pvptweaks.mixin;

import com.pvptweaks.gui.PvpTweaksHubScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    protected GameMenuScreenMixin() { super(Component.empty()); }

    @Inject(method = "init", at = @At("TAIL"))
    private void pvptweaks$addTopButton(CallbackInfo ci) {
        if (((PauseScreen) (Object) this).showsPauseMenu()) {
            // Above the "Game Menu" text
            this.addRenderableWidget(Button.builder(Component.literal("§d⚔ PVP Tweaks"),
                    b -> Minecraft.getInstance().setScreenAndShow(new PvpTweaksHubScreen(this)))
                    .bounds(this.width / 2 - 102, 12, 204, 20).build());
        }
    }
}
