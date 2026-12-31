package com.pvptweaks.glint;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Minecraft's glint (or the resource pack's) in another color. Loads again together with the resource packs. */
final class GlintTextures extends SimpleTexture {
    private final int color;

    private GlintTextures(int color) {
        super(ResourceLocation.withDefaultNamespace("textures/misc/enchanted_glint_item.png"));
        this.color = color;
    }

    static void load(ResourceLocation id, int color) {
        Minecraft.getInstance().getTextureManager().registerAndLoad(id, new GlintTextures(color));
    }

    @Override
    public TextureContents loadContents(ResourceManager resources) throws IOException {
        TextureContents contents = super.loadContents(resources);
        NativeImage image = contents.image();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++)
                image.setPixel(x, y, MaceGlint.recolor(image.getPixel(x, y), color));
        }
        return contents;
    }
}
