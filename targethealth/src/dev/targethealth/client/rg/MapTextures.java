// Ported from Ravenguard by Mooncake39 (MIT License), changed for NIC.
package dev.targethealth.client.rg;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.IntBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The pictures CustomMap draws with. They are made from Ravengard's own ones while the game runs, so none of them are
 * part of this mod.
 */
final class MapTextures {
    private static final Logger LOGGER = LoggerFactory.getLogger("targethealth");
    static final Identifier PICTURE = id("picture");
    /** Doors, your route and rooms you clicked, on top of the picture. */
    static final Identifier OVERLAY = id("overlay");
    /** The same for the minimap, which shows less. */
    static final Identifier MINIMAP_OVERLAY = id("minimap_overlay");
    static final Identifier BACKGROUND = id("background");
    /** The minimap's frame without its N, which is a picture of its own so it can turn. */
    static final Identifier FRAME = id("frame");
    static final Identifier NORTH = id("north");
    static final Identifier YOU = id("player_marker");
    static final Identifier[] TEAMMATES = {id("teammate_marker"), id("teammate_marker2")};
    static final Identifier DEATH = id("death_marker");
    static final Identifier BLUE_PORTAL = id("portal_blue");
    static final Identifier RED_PORTAL = id("portal_red");
    static final Identifier RING = id("ring");

    static final int FRAME_SIZE = 155;
    static final int DEATH_SIZE = 43;
    /** The arrows of you and your teammates. */
    static final int ARROW_SIZE = 48;
    static final int PORTAL_SIZE = 31;
    static final int RING_SIZE = 128;
    /** The N on the frame: its left side, width and height. */
    private static final int NORTH_LEFT = 70;
    static final int NORTH_WIDTH = 15;
    static final int NORTH_HEIGHT = 17;
    private static final int GRAY = 0xFF9AA0B8;

    private static DynamicTexture overlay;
    private static DynamicTexture minimapOverlay;

    private MapTextures() {
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("targethealth", "map/" + name);
    }

    /** Sharp pixels like the rest of the game, except for the ring and the arrows, which are turned and shown at any size. */
    private static final class MapTexture extends DynamicTexture {
        private MapTexture(Identifier id, NativeImage image) {
            super(id::toString, image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(id == RING || id == YOU || id == TEAMMATES[0] || id == TEAMMATES[1] ? FilterMode.LINEAR : FilterMode.NEAREST);
        }
    }

    /** Called once when a map is loaded. */
    static void use(MapPicture map) {
        Minecraft client = Minecraft.getInstance();
        register(client, PICTURE, picture(map.pixels));
        overlay = register(client, OVERLAY, picture(new int[map.pixels.length]));
        minimapOverlay = register(client, MINIMAP_OVERLAY, picture(new int[map.pixels.length]));
        loadIcons(client);
    }

    /** One color for each block, where 0 is nothing. */
    static void paintOverlay(int[] colors, int[] minimapColors) {
        if (overlay != null) {
            overlay.setPixels(picture(colors));
            overlay.upload();
            minimapOverlay.setPixels(picture(minimapColors));
            minimapOverlay.upload();
        }
    }

    private static DynamicTexture register(Minecraft client, Identifier id, NativeImage image) {
        MapTexture texture = new MapTexture(id, image);
        client.getTextureManager().register(id, texture);
        return texture;
    }

    private static NativeImage picture(int[] pixels) {
        return draw(MapPicture.SIZE, MapPicture.SIZE, (x, y) -> pixels[y * MapPicture.SIZE + x]);
    }

    private static NativeImage draw(int width, int height, IntBinaryOperator color) {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setPixel(x, y, color.applyAsInt(x, y));
            }
        }
        return image;
    }

    private static void loadIcons(Minecraft client) {
        register(client, BACKGROUND, read(client, "background", FRAME_SIZE, 0xFF20202C));
        NativeImage frame = read(client, "frame", FRAME_SIZE, 0);
        register(client, NORTH, draw(NORTH_WIDTH, NORTH_HEIGHT, (x, y) -> isNorth(x, y) ? frame.getPixel(NORTH_LEFT + x, y) : 0));
        // The bar next to the N goes where it was
        register(client, FRAME, draw(FRAME_SIZE, FRAME_SIZE, (x, y) -> frame.getPixel(
                y < NORTH_HEIGHT && x >= NORTH_LEFT && x < NORTH_LEFT + NORTH_WIDTH ? NORTH_LEFT - NORTH_WIDTH + (x - NORTH_LEFT) : x, y)));
        frame.close();
        register(client, YOU, arrow(0xE93A3F, 0x981A1E, 0x3A0A0D));
        register(client, TEAMMATES[0], arrow(0x3F97FF, 0x1A5DB4, 0x081E3A));
        register(client, TEAMMATES[1], arrow(0x62DC52, 0x2F8724, 0x0A2407));
        register(client, DEATH, read(client, "death_marker", DEATH_SIZE, 0xFFFF3050));
        register(client, BLUE_PORTAL, read(client, "portal_blue", PORTAL_SIZE, 0xFF80CCFF));
        register(client, RED_PORTAL, read(client, "portal_red", PORTAL_SIZE, 0xFFFF8080));
        register(client, RING, draw(RING_SIZE, RING_SIZE, MapTextures::ring));
    }

    /** Inside the diamond around the letter. */
    private static boolean isNorth(int x, int y) {
        return Math.abs(x - NORTH_WIDTH / 2) / 7.0 + Math.abs(y - NORTH_HEIGHT / 2) / 9.0 <= 1.05;
    }

    /**
     * Like Ravengard's arrows, which are only 7 pixels wide: light on the left, dark on the right, and a dark edge. Each
     * pixel is the average of 16 places, for a smooth edge.
     */
    private static NativeImage arrow(int left, int right, int edge) {
        return draw(ARROW_SIZE, ARROW_SIZE, (pixelX, pixelY) -> {
            int inside = 0;
            int[] sum = new int[3];
            for (int sample = 0; sample < 16; sample++) {
                double x = Math.abs(pixelX + (sample % 4 + 0.5) / 4 - ARROW_SIZE / 2.0);
                double y = pixelY + (sample / 4 + 0.5) / 4;
                if (!isInArrow(x, y, 0)) {
                    continue;
                }
                int color = !isInArrow(x, y, 4) ? edge : pixelX < ARROW_SIZE / 2 ? left : right;
                inside++;
                for (int part = 0; part < 3; part++) {
                    sum[part] += color >> part * 8 & 0xFF;
                }
            }
            return inside == 0 ? edge : inside * 255 / 16 << 24 | sum[2] / inside << 16 | sum[1] / inside << 8 | sum[0] / inside;
        });
    }

    /** The arrow points up. X is the distance from its middle line, and the border is how far inside of the outline. */
    private static boolean isInArrow(double x, double y, double border) {
        // The long side goes from the tip at (0, 3) to the corner at (19, 45), the short one from there to the notch at (0, 37)
        double toLongSide = ((y - 3) * 19 - x * 42) / Math.hypot(19, 42);
        double toShortSide = (37 * 19 + x * 8 - y * 19) / Math.hypot(19, 8);
        return toLongSide >= border && toShortSide >= border;
    }

    private static int ring(int x, int y) {
        double distance = Math.hypot(x + 0.5 - RING_SIZE / 2.0, y + 0.5 - RING_SIZE / 2.0);
        // 5 pixels wide with soft edges
        double strength = Math.clamp(3 - Math.abs(distance - (RING_SIZE / 2.0 - 4)), 0, 1);
        return (int) (strength * 255) << 24 | 0xFFFFFF;
    }

    /** The top and bottom rows of Ravengard's pictures hold data for its shader, not color. */
    private static NativeImage read(Minecraft client, String name, int size, int instead) {
        Identifier file = Identifier.fromNamespaceAndPath("hypixel_ravengard", "textures/ui/minimap/" + name + ".png");
        try (InputStream stream = client.getResourceManager().open(file); NativeImage image = NativeImage.read(stream)) {
            if (image.getWidth() == size && image.getHeight() == size + 2) {
                return draw(size, size, (x, y) -> image.getPixel(x, y + 1));
            }
            LOGGER.warn("{} has another size now", file);
        } catch (IOException e) {
            LOGGER.warn("Could not read {}", file);
        }
        return standIn(size, instead);
    }

    /** Simple shapes if Ravengard's picture isn't there. */
    private static NativeImage standIn(int size, int color) {
        if (size == FRAME_SIZE) {
            return draw(size, size, (x, y) -> color != 0 ? color : Math.min(Math.min(x, y), Math.min(size - 1 - x, size - 1 - y)) < 10 ? GRAY : 0);
        }
        int middle = size / 2;
        int reach = size == PORTAL_SIZE ? middle : 5;
        return draw(size, size, (x, y) -> Math.abs(x - middle) * 2 <= y - middle + reach && Math.abs(y - middle) <= reach ? color : 0);
    }
}
