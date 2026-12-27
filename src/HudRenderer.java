package snowrain.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Draws the player panel. Layout is computed every frame from the current rows, so columns always align. */
public final class HudRenderer {
	public static final int HEADER_GRAY = 0xFFA8A8A8;
	public static final int TITLE = 0xFFD8D8D8;
	public static final int NAME = 0xFFF0F0F0;
	public static final int TEAMMATE = 0xFF7CF07C;
	public static final int LEVEL = 0xFFF2D04B;
	public static final int HP = 0xFF6FE06F;
	public static final int DASH = 0xFF8A8A8A;
	public static final int DIST = 0xFFD0D0D0;
	public static final int ELIMINATED = 0xFF6A6A6A;
	public static final int ICON = 0xFFE6E6E6;
	public static final int DIVIDER = 0x60FFFFFF;
	public static final int EMPTY_SLOT = 0x40505050;
	public static final int PLAIN_SLOT = 0x60707070;

	private static final int PAD = 5;
	private static final int COL_GAP = 12;
	private static final int SLOT = 18;
	private static final int SLOT_GAP = 2;
	private static final String DASH_TEXT = "\u2014";

	/** Screen-space bounds of the last drawn panel, for dragging in the settings screen. */
	public static int lastX, lastY, lastW, lastH;

	private HudRenderer() {}

	public static void render(GuiGraphicsExtractor g, HudConfig cfg, List<TrackedPlayer> rows, int alive) {
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		int screenW = g.guiWidth();
		int screenH = g.guiHeight();

		boolean gear = cfg.showGear && !cfg.gearSlots.isEmpty();
		int slotCount = cfg.gearSlots.size();
		int COL_GAP=cfg.compact?6:12;
        int rowH = gear && cfg.compact?14:gear ? SLOT + 1 : font.lineHeight + 2;

		// Column widths: wide enough for the header and every value.
		int nameW = font.width("Player");
		int classW = font.width("Class");
		int lvlW = font.width("Lvl");
		int hpW = font.width("HP");
		int distW = font.width("Dist");
		for (TrackedPlayer p : rows) {
			nameW = Math.max(nameW, (cfg.showIcons?ClassIcons.SIZE + 3:0) + font.width(p.name));
			if (p.playerClass != null) classW = Math.max(classW, font.width(p.playerClass.name));
			lvlW = Math.max(lvlW, font.width(p.level == null ? DASH_TEXT : String.valueOf(p.level)));
			hpW = Math.max(hpW, font.width(p.health == null ? DASH_TEXT : String.valueOf(p.health)));
			distW = Math.max(distW, font.width(distText(p)));
		}
		int gearW = gear ? Math.max(font.width("Gear"), slotCount * SLOT + (slotCount - 1) * SLOT_GAP) : 0;

		int[] colX = new int[6];
		int x = PAD;
		colX[0] = x; x += nameW + COL_GAP;
		if (cfg.showClass) { colX[1] = x; x += classW + COL_GAP; }
		if (cfg.showLevel) { colX[2] = x; x += lvlW + COL_GAP; }
		if (cfg.showHp) { colX[3] = x; x += hpW + COL_GAP; }
		if (cfg.showDist) { colX[4] = x; x += distW + COL_GAP; }
		if (gear) { colX[5] = x; x += gearW + COL_GAP; }
		int contentW = x - COL_GAP + PAD;

		String aliveText = alive<0?"Preview":alive + " alive";
		int width = Math.max(contentW, PAD * 2 + font.width("Players") + 20 + font.width(aliveText));
		int titleY = PAD;
		int dividerY = titleY + font.lineHeight + 2;
		int headerY = dividerY + 4;
		int firstRowY = headerY + font.lineHeight + 3;
		int height = firstRowY + rows.size() * rowH + PAD - 1;

		float scale = cfg.scale;
        if(cfg.autoFit||alive<0)scale=Math.min(scale,Math.min((screenW-6f)/width,(screenH-50f)/height));
		int scaledW = Math.round(width * scale);
		int scaledH = Math.round(height * scale);
		int px = (int) Math.round(cfg.posX * screenW);
		int py = (int) Math.round(cfg.posY * screenH);
		px = Math.clamp(px, 0, Math.max(0, screenW - scaledW));
		py = Math.clamp(py, 0, Math.max(0, screenH - scaledH));
		lastX = px; lastY = py; lastW = scaledW; lastH = scaledH;

		var pose = g.pose();
		pose.pushMatrix();try{
		pose.translate(px, py);
		pose.scale(scale, scale);

		int alpha = Math.round(cfg.backgroundOpacity / 100f * 255f);
		if (alpha > 0) g.fill(0, 0, width, height, (alpha << 24) | (Prefs.theme==4?0x09221d:0x101420));

		g.text(font, "Players", PAD, titleY, Prefs.accent(), true);
		g.text(font, aliveText, width - PAD - font.width(aliveText), titleY, HEADER_GRAY, true);
		g.fill(PAD - 1, dividerY, width - PAD + 1, dividerY + 1, DIVIDER);

		g.text(font, "Player", colX[0], headerY, HEADER_GRAY, true);
		if (cfg.showClass) g.text(font, "Class", colX[1], headerY, HEADER_GRAY, true);
		if (cfg.showLevel) g.text(font, "Lvl", colX[2], headerY, HEADER_GRAY, true);
		if (cfg.showHp) g.text(font, "HP", colX[3], headerY, HEADER_GRAY, true);
		if (cfg.showDist) g.text(font, "Dist", colX[4], headerY, HEADER_GRAY, true);
		if (gear) g.text(font, "Gear", colX[5], headerY, HEADER_GRAY, true);

		int y = firstRowY;
		for (TrackedPlayer p : rows) {
			if(((y-firstRowY)/rowH)%2==0&&alpha>0)g.fill(1,y,width-1,y+rowH,0x0dffffff);
            if(p.self||p.teammate)g.fill(0,y,2,y+rowH-1,p.self?Prefs.accent():TEAMMATE);
            int textY = y + (rowH - font.lineHeight) / 2 + 1;
			boolean out = p.eliminated;

			int nameColor = out ? ELIMINATED : p.teammate ? TEAMMATE : NAME;
			if(cfg.showIcons)ClassIcons.draw(g, p.playerClass == null ? null : p.playerClass.name, colX[0], textY - 1, out ? ELIMINATED : ICON);
			int nameX = colX[0] + (cfg.showIcons?ClassIcons.SIZE + 3:0);
			g.text(font, p.name, nameX, textY, nameColor, true);
			if (out) g.fill(nameX - 1, textY + 3, nameX + font.width(p.name) + 1, textY + 4, 0xFFB04040);

			if (cfg.showClass) {
				if (p.playerClass != null) g.text(font, p.playerClass.name, colX[1], textY, out ? ELIMINATED : p.playerClass.argb(), true);
				else g.text(font, DASH_TEXT, colX[1], textY, DASH, true);
			}
			if (cfg.showLevel) value(g, font, p.level, colX[2], textY, out ? ELIMINATED : LEVEL);
			if (cfg.showHp) value(g, font, p.health, colX[3], textY, out ? ELIMINATED : HP);
			if (cfg.showDist) g.text(font, distText(p), colX[4], textY, p.distance == null ? DASH : DIST, true);
			if (gear){
                pose.pushMatrix();
                try{
                    pose.translate(colX[5],y);
                    if(cfg.compact)pose.scale(.72f);
                    drawGear(g,cfg,p,0,0,slotCount);
                    if(cfg.showGearAge&&p.cachedGear)g.fill(0,SLOT-1,gearW,SLOT,0xffffbf46);
                }finally{pose.popMatrix();}
            }
			y += rowH;
		}
		}finally{pose.popMatrix();}
	}

	private static void value(GuiGraphicsExtractor g, Font font, Integer v, int x, int y, int color) {
		if (v == null) g.text(font, DASH_TEXT, x, y, DASH, true);
		else g.text(font, String.valueOf(v), x, y, color, true);
	}

	private static String distText(TrackedPlayer p) {
		return p.distance == null ? DASH_TEXT : Math.round(p.distance) + "m";
	}

	private static void drawGear(GuiGraphicsExtractor g, HudConfig cfg, TrackedPlayer p, int x, int y, int slotCount) {
		for (int i = 0; i < slotCount; i++) {
			int sx = x + i * (SLOT + SLOT_GAP);
			ItemStack stack = i < p.gear.length ? p.gear[i] : ItemStack.EMPTY;
			boolean has = stack != null && !stack.isEmpty();
			GearTier tier = has && i < p.gearTiers.length ? p.gearTiers[i] : null;
			int bg = !has ? EMPTY_SLOT : cfg.rarityBackgrounds && tier != null ? tier.slotColor : PLAIN_SLOT;
			g.fill(sx, y, sx + SLOT, y + SLOT, bg);
			if (has) g.item(stack, sx + 1, y + 1);
		}
	}
}
