package com.altnoir.filthdomain.client;

import com.altnoir.filthdomain.FilthDomain;
import com.altnoir.filthdomain.content.miasma.MiasmaExposure;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.io.IOException;

final class MiasmaHud {
    private static final ResourceLocation AIR = FilthDomain.loc("hud/miasma_air");
    private static final ResourceLocation BURSTING = FilthDomain.loc("hud/miasma_air_bursting");
    private static final int BUBBLE_SIZE = 9;
    private static final int BUBBLE_SPACING = 8;
    private static final int ROW_HEIGHT = 10;

    private boolean texturesRegistered;

    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, FilthDomain.loc("miasma"), new MiasmaHud()::render);
    }

    private void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (minecraft.options.hideGui || player == null || minecraft.getCameraEntity() != player
                || !MiasmaExposure.isExposed(player)) {
            return;
        }

        int supply = MiasmaExposure.getAirForHud(player);
        int full = Mth.ceil((supply - 2) / (double) MiasmaExposure.AIR_PER_BUBBLE);
        int visible = Mth.ceil(supply / (double) MiasmaExposure.AIR_PER_BUBBLE);
        boolean airDrawn = player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply();
        // Vanilla only advances rightHeight for oxygen when that layer is visible.
        int row = minecraft.gui.rightHeight + (airDrawn ? 0 : ROW_HEIGHT);
        int capacity = MiasmaExposure.bubblesAtLevel(MiasmaExposure.capacityLevel(player));
        // Use the capacity's left edge so the row does not move as individual bubbles burst.
        if (91 - (capacity - 1) * BUBBLE_SPACING - BUBBLE_SIZE < -10) {
            row = Math.max(row, minecraft.gui.leftHeight);
        }
        int y = graphics.guiHeight() - row;
        minecraft.gui.rightHeight = row + ROW_HEIGHT;

        if (visible == 0) {
            return;
        }
        if (!texturesRegistered) {
            var textures = minecraft.getTextureManager();
            textures.register(AIR, new BrownAirTexture("air"));
            textures.register(BURSTING, new BrownAirTexture("air_bursting"));
            texturesRegistered = true;
        }

        int right = graphics.guiWidth() / 2 + 91;
        RenderSystem.enableBlend();
        for (int i = 0; i < visible; i++) {
            graphics.blit(i < full ? AIR : BURSTING, right - i * BUBBLE_SPACING - BUBBLE_SIZE, y,
                    BUBBLE_SIZE, BUBBLE_SIZE, 0.0F, 0.0F, 1, 1, 1, 1);
        }
        RenderSystem.disableBlend();
    }

    private static final class BrownAirTexture extends SimpleTexture {
        private BrownAirTexture(String sprite) {
            super(ResourceLocation.withDefaultNamespace("textures/gui/sprites/hud/" + sprite + ".png"));
        }

        @Override
        protected TextureImage getTextureImage(ResourceManager resources) {
            TextureImage texture = super.getTextureImage(resources);
            NativeImage image;
            try {
                image = texture.getImage();
            } catch (IOException ignored) {
                return texture;
            }
            // Recolor the active resource pack's sprite while retaining its transparency and shading.
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    int light = (54 * FastColor.ABGR32.red(pixel) + 183 * FastColor.ABGR32.green(pixel)
                            + 19 * FastColor.ABGR32.blue(pixel)) / 256;
                    image.setPixelRGBA(x, y, FastColor.ABGR32.color(FastColor.ABGR32.alpha(pixel),
                            light * 44 / 100, light * 72 / 100, Math.min(255, light * 115 / 100)));
                }
            }
            return texture;
        }
    }
}
