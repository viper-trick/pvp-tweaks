package com.pvptweaks.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** OptionInstance.set() rejects a gamma above 1.0, so fullbright writes the value directly. */
@Mixin(OptionInstance.class)
public interface OptionInstanceAccessor {
    @Accessor("value")
    void pvptweaks$setRawValue(Object value);
}
