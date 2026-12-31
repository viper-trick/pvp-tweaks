package com.pvptweaks.glint;

import com.pvptweaks.mixin.RenderTypeInvoker;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.TextureTransform;

/** Copies of Minecraft's glint render types that use our colored textures. */
public final class GlintTypes {
    private static final Map<RenderType, RenderType[]> COPIES = new IdentityHashMap<>();

    private GlintTypes() {}

    /** The glint to draw the current item with. */
    public static RenderType swap(RenderType vanilla) {
        return MaceGlint.drawing == MaceGlint.NONE ? vanilla : get(vanilla, MaceGlint.drawing);
    }

    public static RenderType get(RenderType vanilla, int kind) {
        RenderType[] copies = COPIES.computeIfAbsent(vanilla, type -> new RenderType[3]);
        if (copies[kind] == null) copies[kind] = create(vanilla == RenderTypes.glintTranslucent(), kind);
        return copies[kind];
    }

    private static RenderType create(boolean translucent, int kind) {
        var setup = RenderSetup.builder(RenderPipelines.GLINT)
                .withTexture("Sampler0", MaceGlint.texture(kind))
                .setTextureTransform(TextureTransform.GLINT_TEXTURING);
        if (translucent) setup.setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET);
        return RenderTypeInvoker.pvptweaks$create("pvptweaks_glint_" + kind + (translucent ? "_translucent" : ""),
                setup.createRenderSetup());
    }
}
