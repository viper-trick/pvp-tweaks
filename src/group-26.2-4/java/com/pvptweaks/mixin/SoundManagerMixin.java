package com.pvptweaks.mixin;

import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;

/** Empty on purpose: it replaces the one of group-26x, which these versions do not need. */
@Mixin(SoundManager.class)
public class SoundManagerMixin {}
