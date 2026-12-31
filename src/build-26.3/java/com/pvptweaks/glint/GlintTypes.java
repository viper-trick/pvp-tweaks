package com.pvptweaks.glint;

import com.pvptweaks.mixin.RenderTypeInvoker;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderPipelines;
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
        var setup = RenderSetup
                .builder(translucent ? RenderPipelines.ITEM_TRANSLUCENT_GLINT : RenderPipelines.ITEM_CUTOUT_GLINT);
        if (translucent) setup.setOitPipelines(RenderPipelines.OIT_ITEM_GLINT);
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
