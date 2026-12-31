package com.pvptweaks.mixin;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.util.ShieldSampleStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityShieldMixin {

    /** Only the player on the screen gets the sample, not other players, mobs or the game's own server. */
    private boolean pvptweaks$isMe() {
        return (Object) this == Minecraft.getInstance().player;
    }

    private boolean shouldFakeActive() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        return cfg.shieldSampleShield && cfg.shieldSampleActive && PvpTweaksConfig.adjusterOpen && pvptweaks$isMe();
    }

    @Inject(method = "isBlocking", remap = true, at = @At("RETURN"), cancellable = true)
    private void pvptweaks$sampleIsBlocking(CallbackInfoReturnable<Boolean> cir) {
        if (shouldFakeActive()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getOffhandItem", remap = true, at = @At("RETURN"), cancellable = true)
    private void pvptweaks$sampleShield(CallbackInfoReturnable<ItemStack> cir) {
        ItemStack current = cir.getReturnValue();
        if (current != null && !current.isEmpty()) return;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (cfg.shieldSampleShield && PvpTweaksConfig.adjusterOpen && pvptweaks$isMe()) {
            cir.setReturnValue(ShieldSampleStack.INSTANCE);
        }
    }

    @Inject(method = "getUseItem", remap = true, at = @At("RETURN"), cancellable = true)
    private void pvptweaks$sampleUseItem(CallbackInfoReturnable<ItemStack> cir) {
        if (shouldFakeActive()) {
            cir.setReturnValue(ShieldSampleStack.INSTANCE);
        }
    }

    @Inject(method = "getUseItemRemainingTicks", remap = true, at = @At("RETURN"), cancellable = true)
    private void pvptweaks$sampleUseTicks(CallbackInfoReturnable<Integer> cir) {
        if (shouldFakeActive()) {
            cir.setReturnValue(100);
        }
    }
}
