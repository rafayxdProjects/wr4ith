package com.ghostclient.gui;

import net.minecraft.client.gui.DrawContext;

/**
 * Small pixel icons drawn with fills so they match the GUI theme and need no texture files.
 */
public final class UiIcons {
	public enum Icon {
		LOGO(
				"....##....",
				"....##....",
				"..######..",
				"...####...",
				"##########",
				"##########",
				"...####...",
				"..######..",
				"....##....",
				"....##...."),
		STAR(
				"...##...",
				"...##...",
				"########",
				".######.",
				"..####..",
				".##..##.",
				".#....#.",
				"........"),
		SEARCH(
				"..####..",
				".#....#.",
				"#......#",
				"#......#",
				"#......#",
				".#....#.",
				"..####..",
				"......##"),
		CLOSE(
				"##....##",
				".##..##.",
				"..####..",
				"...##...",
				"..####..",
				".##..##.",
				"##....##",
				"........"),
		COMBAT(
				"##....##",
				".##..##.",
				"..####..",
				"...##...",
				"..####..",
				".##..##.",
				"##....##",
				"........"),
		PLAYER(
				"..####..",
				".#....#.",
				".#....#.",
				"..####..",
				".######.",
				"#......#",
				"#......#",
				"........"),
		RENDER(
				"........",
				"..####..",
				".#....#.",
				"#..##..#",
				"#..##..#",
				".#....#.",
				"..####..",
				"........"),
		MISC(
				"###..###",
				"........",
				"..######",
				"........",
				"###..###",
				"........",
				"..######",
				"........"),
		EDITOR(
				"......##",
				".....###",
				"....###.",
				"...###..",
				"..###...",
				".###....",
				"###.....",
				"##......"),
		CONFIGS(
				"........",
				".######.",
				"#......#",
				"#......#",
				"#......#",
				"#......#",
				".######.",
				"........"),
		FRIENDS(
				".##..##.",
				".##..##.",
				"........",
				"###..###",
				"########",
				"########",
				"........",
				"........"),
		SETTINGS(
				"..####..",
				".#....#.",
				"#..##..#",
				"#.####.#",
				"#..##..#",
				".#....#.",
				"..####..",
				"........"),
		ANARCHY(
				"...#....",
				"..##....",
				"#.##....",
				"#.##.#..",
				"#.##.##.",
				"#.##.##.",
				"########",
				"........"),
		WIDGETS(
				"########",
				"#..#...#",
				"#..#...#",
				"#..#...#",
				"#......#",
				"#......#",
				"########",
				"........");

		private final String[] rows;

		Icon(String... rows) {
			this.rows = rows;
		}
	}

	private UiIcons() {
	}

	public static int size(Icon icon) {
		return icon == Icon.LOGO ? 10 : 8;
	}

	public static void draw(DrawContext context, Icon icon, int x, int y, int color) {
		String[] rows = icon.rows;
		for (int row = 0; row < rows.length; row++) {
			String line = rows[row];
			int col = 0;
			while (col < line.length()) {
				if (line.charAt(col) != '#') {
					col++;
					continue;
				}
				int start = col;
				while (col < line.length() && line.charAt(col) == '#') {
					col++;
				}
				GuiTheme.fill(context, x + start, y + row, col - start, 1, color);
			}
		}
	}
}
