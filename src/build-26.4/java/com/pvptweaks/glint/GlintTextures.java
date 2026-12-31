package com.pvptweaks.glint;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Minecraft's glint (or the resource pack's) in another color. Loads again together with the resource packs. */
final class GlintTextures extends TextureProvider2d {
    private static final Identifier GLINT = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
    private final int color;

    private GlintTextures(int color) { this.color = color; }

    static void load(Identifier id, int color) {
        Minecraft.getInstance().getTextureManager().registerProvider(id, new GlintTextures(color));
    }

    @Override
    public TextureContents prepareState(ResourceManager resources, Identifier id) throws IOException {
        TextureContents contents = super.prepareState(resources, GLINT);
        NativeImage image = contents.image();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++)
                image.setPixel(x, y, MaceGlint.recolor(image.getPixel(x, y), color));
        }
        return contents;
    }
}
