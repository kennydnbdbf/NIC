package snowrain.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A picture drawn at the window's real pixels, so text and lines stay sharp at any GUI scale. All sizes are design units, see W and H. */
public final class Hd {
    public static final int W = 1200, H = 720;
    /** Menu colors: page, sidebar, top bar, line, accent, ink on the accent, text, quiet text, hovered row. */
    public record Theme(int page, int side, int bar, int line, int accent, int onAccent, int text, int muted, int hover) { }
    public static final Theme[] THEMES = {
        new Theme(0xFF1A1324, 0xFF130E1B, 0xFF130E1B, 0xFF33263F, 0xFFD58BFF, 0xFF1A0F24, 0xFFF7F2FB, 0xFFB3A5C4, 0xFF261C34),
        new Theme(0xFF10202B, 0xFF0B1720, 0xFF0B1720, 0xFF1F3847, 0xFF65D9FF, 0xFF06202B, 0xFFEFF9FD, 0xFF9DB9C6, 0xFF17303F),
        new Theme(0xFF181A33, 0xFF101227, 0xFF101227, 0xFF2B2F55, 0xFFA3A8FF, 0xFF10122E, 0xFFF3F4FF, 0xFFA9AECF, 0xFF22264A),
        new Theme(0xFF11231E, 0xFF0B1815, 0xFF0B1815, 0xFF1F3D34, 0xFF6BE6B0, 0xFF07231A, 0xFFEFFBF6, 0xFF9FC2B4, 0xFF19342B),
        new Theme(0xFF102A24, 0xFF0B1F1A, 0xFF0B1F1A, 0xFF24453C, 0xFFF2C46D, 0xFF1C1708, 0xFFF6F3E8, 0xFFA9C2B8, 0xFF18382F)};

    public static Theme theme() { return Styles.current(); }

    /** An item to draw over the picture, in design units. */
    public record Icon(ItemStack stack, double x, double y, double size) { }

    private static final Font[] FONTS = {load("400"), load("600")};
    private static final BufferedImage SCRATCH = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static final Map<Integer, FontMetrics> METRICS = new HashMap<>();
    private static int count;

    public final List<Icon> icons = new ArrayList<>();
    /** The raw canvas, already scaled to design units. */
    public Graphics2D g;
    BufferedImage image;
    double scale = 1;
    private DynamicTexture texture;
    private Identifier id;
    private boolean changed;
    private int[] abgr;
    public void round(double x,double y,double w,double h,double r,int color) {
        fill(new java.awt.geom.RoundRectangle2D.Double(x,y,w,h,r*2,r*2),color);
    }

    private static Font load(String weight) {
        try (var in = Hd.class.getResourceAsStream("/assets/kastsize/fonts/Inter-" + weight + ".ttf")) {
            if (in != null) return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("NIC").warn("Menu font missing, using the system's", e);
        }
        return new Font(Font.SANS_SERIF, weight.equals("600") ? Font.BOLD : Font.PLAIN, 1);
    }

    private static Font font(double size, boolean bold) { return FONTS[bold ? 1 : 0].deriveFont((float) size); }

    /** Starts a new picture of width x height design units. Call end when done. */
    public void begin(int width, int height, double scale) {
        int w = Math.max(1, (int) Math.round(width * scale)), h = Math.max(1, (int) Math.round(height * scale));
        if (image == null || image.getWidth() != w || image.getHeight() != h) image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        this.scale = scale;
        icons.clear();
        g = image.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, w, h);
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(scale, scale);
    }

    public void end() {
        g.dispose();
        g = null;
        changed = true;
    }

    public void rect(double x, double y, double w, double h, int argb) { fill(new Rectangle2D.Double(x, y, w, h), argb); }

    /** Hollow rectangle, the line runs inside the edge. */
    public void frame(double x, double y, double w, double h, double thick, int argb) {
        rect(x, y, w, thick, argb);
        rect(x, y + h - thick, w, thick, argb);
        rect(x, y + thick, thick, h - 2 * thick, argb);
        rect(x + w - thick, y + thick, thick, h - 2 * thick, argb);
    }

    public void line(double x0, double y0, double x1, double y1, double thick, int argb) { stroke(new Line2D.Double(x0, y0, x1, y1), thick, argb); }

    /** Filled polygon: x0, y0, x1, y1, ... */
    public void poly(int argb, double... xy) { fill(path(true, xy), argb); }

    public static Path2D path(boolean close, double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        if (close) p.closePath();
        return p;
    }

    public void fill(Shape s, int argb) {
        g.setColor(new Color(argb, true));
        g.fill(s);
    }

    public void stroke(Shape s, double thick, int argb) {
        g.setColor(new Color(argb, true));
        g.setStroke(new BasicStroke((float) thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.draw(s);
    }

    /** y is the top of the text line, size its font size. */
    public void text(String s, double x, double y, double size, boolean bold, int argb) {
        g.setColor(new Color(argb, true));
        g.setFont(font(size, bold));
        g.drawString(clean(s), (float) x, (float) (y + size * 0.97));
    }

    public void center(String s, double x, double y, double size, boolean bold, int argb) { text(s, x - width(s, size, bold) / 2, y, size, bold, argb); }

    public void right(String s, double x, double y, double size, boolean bold, int argb) { text(s, x - width(s, size, bold), y, size, bold, argb); }

    /** Like center, with a dark edge, for text on top of a scene. */
    public void label(String s, double x, double y, double size, boolean bold, int argb) {
        double left = x - width(s, size, bold) / 2;
        for (int i = 0; i < 8; i++) text(s, left + Math.cos(i * Math.PI / 4) * 1.3, y + Math.sin(i * Math.PI / 4) * 1.3, size, bold, 0xD0000000);
        text(s, left, y, size, bold, argb);
    }

    public static double width(String s, double size, boolean bold) {
        // Measured at 100 so that the width doesn't change between sizes
        FontMetrics m = METRICS.computeIfAbsent(bold ? 1 : 0, k -> {
            Graphics2D g = SCRATCH.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            try { return g.getFontMetrics(font(100, bold)); } finally { g.dispose(); }
        });
        return m.getFont().getStringBounds(clean(s), m.getFontRenderContext()).getWidth() * size / 100;
    }

    /** Cut to fit, with an ellipsis. */
    public static String fit(String s, double max, double size, boolean bold) {
        s = clean(s);
        if (width(s, size, bold) <= max) return s;
        while (!s.isEmpty() && width(s + "…", size, bold) > max) s = s.substring(0, s.length() - 1);
        return s.strip() + "…";
    }

    /** Without color codes and the server's icon letters, which this font doesn't have. */
    public static String clean(String s) {
        return s.replaceAll("§.", "").codePoints().filter(c -> !(c >= 0xE000 && c <= 0xF8FF) && c < 0xF0000 && !Character.isISOControl(c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    /** Puts the picture on screen with its top left at these window pixels, then the items. */
    public void show(GuiGraphicsExtractor out, int left, int top) {
        if (image == null) return;
        int w = image.getWidth(), h = image.getHeight();
        var textures = Minecraft.getInstance().getTextureManager();
        if (texture == null || texture.getPixels().getWidth() != w || texture.getPixels().getHeight() != h) {
            close();
            texture = new DynamicTexture(() -> "NIC menu", new NativeImage(w, h, false));
            id = Identifier.fromNamespaceAndPath("snowrainplus", "menu_" + count++);
            textures.register(id, texture);
            changed = true;
        }
        if (changed) {
            changed = false;
            int[] argb = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
            if (abgr == null || abgr.length != argb.length) abgr = new int[argb.length];
            for (int i = 0; i < argb.length; i++) {
                int c = argb[i];
                abgr[i] = c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF;
            }
            org.lwjgl.system.MemoryUtil.memIntBuffer(texture.getPixels().getPointer(), abgr.length).put(abgr);
            texture.upload();
        }
        float pixel = 1f / Minecraft.getInstance().getWindow().getGuiScale();
        var pose = out.pose();
        pose.pushMatrix();
        pose.scale(pixel, pixel);
        pose.translate(left, top);
        out.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, w, h, w, h);
        for (Icon icon : icons) {
            pose.pushMatrix();
            pose.scale((float) scale, (float) scale);
            pose.translate((float) icon.x, (float) icon.y);
            pose.scale((float) icon.size / 16, (float) icon.size / 16);
            out.item(icon.stack, 0, 0);
            pose.popMatrix();
        }
        pose.popMatrix();
    }

    /** Gives the texture back. The next show makes a new one. */
    public void close() {
        if (texture == null) return;
        Minecraft.getInstance().getTextureManager().release(id);
        texture = null;
    }
}
