package com.ghostclient.gui;

import net.minecraft.client.gui.DrawContext;

/**
 * Shared palette and draw helpers. Themes are swapped live from the Theme Selector.
 */
public final class GuiTheme {
	public record Palette(
			int windowBg, int panelBg, int sidebarBg, int headerBg, int cardBg, int cardBody, int cardHover,
			int rowHover, int divider, int border, int panelBorder, int accent, int text, int textDim,
			int textMuted, int trackOff, int trackOn, int knobOff, int knobOn, int sliderBg, int sliderFill,
			int keybindBg, int keybindHover, int keybindActive, int navActiveBg, int navActiveBorder,
			int searchBg, int previewBg, int danger, int online) {
	}

	public enum Theme {
		DARK("Dark", "Blue-black glass look", new Palette(
				0xFF0D1016, 0xFF12151D, 0xFF10131A, 0xFF12151D, 0xFF191D27, 0xFF151923, 0xFF212736,
				0xFF1E2431, 0xFF232A37, 0xFF2A3140, 0xFF2A3140, 0xFFEDF2FA, 0xFFF4F6FB, 0xFFA5AEBF,
				0xFF6D7789, 0xFF2B3240, 0xFFEEF2F8, 0xFF7B8597, 0xFF131720, 0xFF2B3240, 0xFFC3CCDC,
				0xFF1D2330, 0xFF283043, 0xFF2F3B54, 0xFF222D41, 0xFF3A4A66, 0xFF161A23, 0xFF0A0D13,
				0xFFE36B6B, 0xFF5CE07A)),
		CHARCOAL("Charcoal", "Warm neutral grays", new Palette(
				0xFF141414, 0xFF191919, 0xFF161616, 0xFF191919, 0xFF232323, 0xFF1E1E1E, 0xFF2C2C2C,
				0xFF282828, 0xFF303030, 0xFF373737, 0xFF393939, 0xFFF2F0EB, 0xFFF5F3EF, 0xFFAEACA6,
				0xFF777570, 0xFF363636, 0xFFF0EEE9, 0xFF888680, 0xFF1A1A1A, 0xFF363636, 0xFFD5D1C9,
				0xFF262626, 0xFF323232, 0xFF3E3E3E, 0xFF303030, 0xFF4B4B4B, 0xFF1D1D1D, 0xFF101010,
				0xFFE07A6E, 0xFF77D68C)),
		MIDNIGHT("Midnight", "Deep navy blue", new Palette(
				0xFF070C1B, 0xFF0B1226, 0xFF090F21, 0xFF0B1226, 0xFF121D3A, 0xFF0F1830, 0xFF1A2A4E,
				0xFF162441, 0xFF1B2B4C, 0xFF243863, 0xFF263B69, 0xFFA8C5FF, 0xFFF1F6FF, 0xFF9FAFD0,
				0xFF6478A4, 0xFF223254, 0xFFB9D1FF, 0xFF7086B5, 0xFF0B1226, 0xFF223254, 0xFF8EB3FF,
				0xFF162647, 0xFF20355F, 0xFF2B4678, 0xFF1A315D, 0xFF375CA0, 0xFF0E1933, 0xFF060A16,
				0xFFF07A86, 0xFF6FE2A0));

		private final String displayName;
		private final String description;
		private final Palette palette;

		Theme(String displayName, String description, Palette palette) {
			this.displayName = displayName;
			this.description = description;
			this.palette = palette;
		}

		public String getDisplayName() {
			return displayName;
		}

		public String getDescription() {
			return description;
		}

		public Palette getPalette() {
			return palette;
		}
	}

	public static int WINDOW_BG;
	public static int PANEL_BG;
	public static int SIDEBAR_BG;
	public static int HEADER_BG;
	public static int CARD_BG;
	public static int CARD_BODY;
	public static int CARD_HOVER;
	public static int ROW_HOVER;
	public static int DIVIDER;
	public static int BORDER;
	public static int PANEL_BORDER;
	public static int ACCENT;
	public static int TEXT;
	public static int TEXT_DIM;
	public static int TEXT_MUTED;
	public static int TRACK_OFF;
	public static int TRACK_ON;
	public static int KNOB_OFF;
	public static int KNOB_ON;
	public static int SLIDER_BG;
	public static int SLIDER_FILL;
	public static int KEYBIND_BG;
	public static int KEYBIND_HOVER;
	public static int KEYBIND_ACTIVE;
	public static int NAV_ACTIVE_BG;
	public static int NAV_ACTIVE_BORDER;
	public static int SEARCH_BG;
	public static int PREVIEW_BG;
	public static int DANGER;
	public static int ONLINE;

	private static Theme current = Theme.DARK;

	static {
		setTheme(Theme.DARK);
	}

	private GuiTheme() {
	}

	public static Theme getTheme() {
		return current;
	}

	public static void setTheme(Theme theme) {
		if (theme == null) {
			theme = Theme.DARK;
		}
		current = theme;
		Palette p = theme.getPalette();
		WINDOW_BG = p.windowBg();
		PANEL_BG = p.panelBg();
		SIDEBAR_BG = p.sidebarBg();
		HEADER_BG = p.headerBg();
		CARD_BG = p.cardBg();
		CARD_BODY = p.cardBody();
		CARD_HOVER = p.cardHover();
		ROW_HOVER = p.rowHover();
		DIVIDER = p.divider();
		BORDER = p.border();
		PANEL_BORDER = p.panelBorder();
		ACCENT = p.accent();
		TEXT = p.text();
		TEXT_DIM = p.textDim();
		TEXT_MUTED = p.textMuted();
		TRACK_OFF = p.trackOff();
		TRACK_ON = p.trackOn();
		KNOB_OFF = p.knobOff();
		KNOB_ON = p.knobOn();
		SLIDER_BG = p.sliderBg();
		SLIDER_FILL = p.sliderFill();
		KEYBIND_BG = p.keybindBg();
		KEYBIND_HOVER = p.keybindHover();
		KEYBIND_ACTIVE = p.keybindActive();
		NAV_ACTIVE_BG = p.navActiveBg();
		NAV_ACTIVE_BORDER = p.navActiveBorder();
		SEARCH_BG = p.searchBg();
		PREVIEW_BG = p.previewBg();
		DANGER = p.danger();
		ONLINE = p.online();
	}

	/** Accepts a theme name from a config file. Unknown names select Dark. */
	public static void setTheme(String name) {
		if (name != null) {
			for (Theme theme : Theme.values()) {
				if (theme.getDisplayName().equalsIgnoreCase(name) || theme.name().equalsIgnoreCase(name)) {
					setTheme(theme);
					return;
				}
			}
		}
		setTheme(Theme.DARK);
	}

	public static int alpha(int color, float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
		return (color & 0x00FFFFFF) | (a << 24);
	}

	public static int lerp(int from, int to, float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * clamped);
		int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * clamped);
		int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * clamped);
		int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/**
	 * Frame-rate independent exponential approach towards a target.
	 */
	public static float approach(float current, float target, float dt, float speed) {
		return current + (target - current) * (1.0F - (float) Math.exp(-speed * dt));
	}

	public static void fill(DrawContext context, int x, int y, int width, int height, int color) {
		if (width <= 0 || height <= 0 || (color >>> 24) == 0) {
			return;
		}
		context.fill(x, y, x + width, y + height, color);
	}

	public static void outline(DrawContext context, int x, int y, int width, int height, int color) {
		fill(context, x, y, width, 1, color);
		fill(context, x, y + height - 1, width, 1, color);
		fill(context, x, y + 1, 1, height - 2, color);
		fill(context, x + width - 1, y + 1, 1, height - 2, color);
	}

	/**
	 * Filled rectangle with circular corners. The corner rows are cut by pixel steps so
	 * the shape stays crisp at any GUI scale.
	 */
	public static void roundedFill(DrawContext context, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0 || (color >>> 24) == 0) {
			return;
		}
		int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
		if (r < 2) {
			fill(context, x, y, width, height, color);
			return;
		}
		fill(context, x, y + r, width, height - r * 2, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
			int rowWidth = width - inset * 2;
			if (rowWidth <= 0) {
				continue;
			}
			fill(context, x + inset, y + i, rowWidth, 1, color);
			fill(context, x + inset, y + height - 1 - i, rowWidth, 1, color);
		}
	}

	/** Rounded box with a 1px border. */
	public static void roundedBox(DrawContext context, int x, int y, int width, int height, int radius, int background, int border) {
		if (width <= 0 || height <= 0) {
			return;
		}
		roundedFill(context, x, y, width, height, radius, border);
		roundedFill(context, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), background);
	}

	/** iPhone-style switch used for module toggles and option toggles. */
	public static void drawSwitch(DrawContext context, int x, int y, int width, int height, float on, float alpha) {
		float t = Math.max(0.0F, Math.min(1.0F, on));
		int track = lerp(TRACK_OFF, TRACK_ON, t);
		roundedFill(context, x, y, width, height, height / 2, alpha(track, alpha));
		int knobSize = height - 4;
		int travel = Math.max(0, width - 4 - knobSize);
		int knobX = x + 2 + Math.round(travel * t);
		int knob = lerp(KNOB_OFF, KNOB_ON, t);
		roundedFill(context, knobX, y + 2, knobSize, knobSize, knobSize / 2, alpha(knob, alpha));
	}

	public static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
