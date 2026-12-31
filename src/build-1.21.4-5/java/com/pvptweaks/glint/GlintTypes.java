package com.pvptweaks.glint;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.TriState;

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
        if (copies[kind] == null) {
            RenderStateShard texture = new RenderStateShard.TextureStateShard(MaceGlint.texture(kind), TriState.DEFAULT,
                    false);
            copies[kind] = (RenderType) ((GlintCopy) vanilla).pvptweaks$copyWith(texture::setupRenderState);
        }
        return copies[kind];
    }
}
