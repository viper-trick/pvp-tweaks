package com.pvptweaks.glint;

/** Makes a copy of a render type that sets up something more before it draws. */
public interface GlintCopy extends Cloneable {
    Object pvptweaks$copyWith(Runnable extraSetup);
}
