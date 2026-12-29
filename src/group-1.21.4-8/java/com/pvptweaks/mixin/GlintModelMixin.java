package com.pvptweaks.mixin;

import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Decides which glint an item gets while its model is put together. */
@Mixin(ItemModelResolver.class)
public class GlintModelMixin {
    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void pvptweaks$chooseGlint(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level,
                                       LivingEntity owner, int seed, CallbackInfo ci) {
        MaceGlint.building = MaceGlint.of(stack, context, owner);
        // The GUI keeps a picture per identity, so each color needs its own
        if (MaceGlint.building != MaceGlint.NONE) state.appendModelIdentityElement("pvptweaks:glint/" + MaceGlint.building);
    }

    @Inject(method = "appendItemLayers", at = @At("RETURN"))
    private void pvptweaks$forgetGlint(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level,
                                       LivingEntity owner, int seed, CallbackInfo ci) {
        MaceGlint.building = MaceGlint.NONE;
    }
}
