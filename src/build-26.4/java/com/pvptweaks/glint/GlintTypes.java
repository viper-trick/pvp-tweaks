package com.pvptweaks.glint;

import com.pvptweaks.mixin.RenderTypeInvoker;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.ItemRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;

/** Copies of Minecraft's glinting item render types that use our colored glint textures. */
public final class GlintTypes {
    private static final Map<RenderType, RenderType[]> COPIES = new IdentityHashMap<>();

    private GlintTypes() {}

    /** The render type to draw the current item with; {@code atlas} holds the item's own texture. */
    public static RenderType swap(RenderType vanilla, Identifier atlas) {
        int kind = MaceGlint.drawing;
        if (kind == MaceGlint.NONE) return vanilla;
        RenderType[] copies = COPIES.computeIfAbsent(vanilla, type -> new RenderType[3]);
        if (copies[kind] == null)
            copies[kind] = create(vanilla == RenderTypes.itemTranslucentGlint(atlas), atlas, kind);
        return copies[kind];
    }

    private static RenderType create(boolean translucent, Identifier atlas, int kind) {
        var setup = translucent
                ? RenderSetup.builder(stage -> RenderPipelines.item(
                        new RenderPipelines.ItemParameters(ItemRenderPipelineVariant.TRANSLUCENT_GLINT, stage)))
                : RenderSetup.nonOitBuilder(RenderPipelines.item(
                        new RenderPipelines.ItemParameters(ItemRenderPipelineVariant.CUTOUT_GLINT, null)));
        setup.withTexture("Sampler0", atlas)
                .withTexture("GlintSampler", MaceGlint.texture(kind))
                .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
        if (translucent) setup.sortOnUpload();
        return RenderTypeInvoker.pvptweaks$create("pvptweaks_item_glint_" + kind + (translucent ? "_translucent" : ""),
                setup.createRenderSetup());
    }
}
