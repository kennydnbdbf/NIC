package snowrain.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Locale;
import java.util.Map;

/** Tiny 8x8 pixel-art class icons drawn with fills, so the mod needs no texture files. */
public final class ClassIcons {
	public static final int SIZE = 8;

	private static final Map<String, String[]> ICONS = Map.of(
			"hunter",new String[]{".....##.","....#.#.","...#..#.","..#...#.",".######.","..#.....",".#......","#......."},
            "assassin", new String[] {
					"......##",
					".....###",
					"....###.",
					"#..###..",
					".####...",
					"..##....",
					".#..#...",
					"#......."},
			"warrior", new String[] {
					".##.....",
					"####.#..",
					"#####...",
					".####...",
					"...##...",
					"....##..",
					".....##.",
					"......##"},
			"knight", new String[] {
					"..####..",
					".######.",
					"########",
					"#......#",
					"########",
					"###..###",
					".##..##.",
					"..####.."},
			"sorcerer", new String[] {
					"....##..",
					"...##...",
					"...###..",
					"..####..",
					"..#####.",
					".######.",
					"########",
					"........"},
			"shaman", new String[] {
					"..####..",
					".#.##.#.",
					".######.",
					"..####..",
					"...##...",
					"..####..",
					"...##...",
					"...##..."});

	private static final String[] UNKNOWN = {
			"........",
			"..####..",
			".#....#.",
			".....#..",
			"....#...",
			"....#...",
			"........",
			"....#..."};

	private ClassIcons() {}

	public static void draw(GuiGraphicsExtractor g, String className, int x, int y, int color) {
		String[] rows = className == null ? UNKNOWN : ICONS.getOrDefault(className.toLowerCase(Locale.ROOT), UNKNOWN);
		for (int r = 0; r < rows.length; r++) {
			String row = rows[r];
			int c = 0;
			while (c < row.length()) {
				if (row.charAt(c) != '#') {
					c++;
					continue;
				}
				int start = c;
				while (c < row.length() && row.charAt(c) == '#') c++;
				g.fill(x + start, y + r, x + c, y + r + 1, color);
			}
		}
	}
}
