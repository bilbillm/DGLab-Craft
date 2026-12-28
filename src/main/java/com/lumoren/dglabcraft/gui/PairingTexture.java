package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.util.PairingQr;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** One texture per visible pairing token. Never load an exported, possibly expired PNG. */
final class PairingTexture implements AutoCloseable {
    private String code = "";
    private ResourceLocation texture;
    private int size;

    boolean update(String current) {
        if (current.equals(code)) return texture != null;
        close();
        code = current;
        if (current.isEmpty()) return false;
        NativeImage image = null;
        try {
            var matrix = PairingQr.modules(current);
            size = matrix.getWidth();
            image = new NativeImage(size, size, true);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    image.setPixelRGBA(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            DynamicTexture dynamic = new DynamicTexture(image);
            dynamic.setFilter(false, false);
            texture = Minecraft.getInstance().getTextureManager().register("dglabcraft_pairing", dynamic);
            return true;
        } catch (com.google.zxing.WriterException | RuntimeException error) {
            if (image != null) image.close();
            return false;
        }
    }

    boolean draw(GuiGraphics graphics, String current, int x, int y, int side) {
        if (texture == null || !code.equals(current)) return false;
        // Fit an integer number of pixels per QR module; never resample a 400px PNG.
        int scaled = (side / size) * size;
        if (scaled == 0) return false;
        x += (side - scaled) / 2;
        y += (side - scaled) / 2;
        side = scaled;
        graphics.fill(x - 4, y - 4, x + side + 4, y + side + 4, 0xFFFFFFFF);
        graphics.blit(texture, x, y, side, side, 0.0F, 0.0F, size, size, size, size);
        return true;
    }

    @Override public void close() {
        if (texture != null) Minecraft.getInstance().getTextureManager().release(texture);
        texture = null;
        code = "";
    }
}
