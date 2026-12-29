package com.ghostclient.widgets;

import com.ghostclient.gui.GuiTheme;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Shared drawing utilities for every widget. Colours are fixed neutral darks, so the HUD
 * does not change when the ClickGUI theme changes.
 */
public final class WidgetRenderer {
	public static final int TEXT = 0xFFF2F4F8;
	public static final int TEXT_DIM = 0xFF9AA2AE;
	public static final int TEXT_MUTED = 0xFF6E7682;
	public static final int AMBER = 0xFFFFBE6B;
	public static final int TRACK = 0xFF20232A;

	public static final int PAD_LEFT = 8;
	public static final int PAD_RIGHT = 6;
	public static final int PAD_Y = 4;

	public static final String[] ACCENT_NAMES = {"Icy Blue", "Violet", "Mint", "Amber", "Rose", "Silver"};
	public static final int[] ACCENTS = {
			0xFF6FB7FF, 0xFFA78BFA, 0xFF6FE3B0, 0xFFFFBE6B, 0xFFFF8FA8, 0xFFE7EAF0
	};

	private WidgetRenderer() {
	}

	public static int accent(int index) {
		return ACCENTS[Math.floorMod(index, ACCENTS.length)];
	}

	public static int accentIndex(String name) {
		if (name != null) {
			for (int i = 0; i < ACCENT_NAMES.length; i++) {
				if (ACCENT_NAMES[i].equalsIgnoreCase(name)) {
					return i;
				}
			}
		}
		return 0;
	}

	public static int alpha(int color, float alpha) {
		return GuiTheme.alpha(color, alpha);
	}

	/** Rounded widget background. Transparent style or zero background strength draws nothing. */
	public static void panel(DrawContext context, int w, int h, WidgetStyle style, int accent, float alpha,
			float backgroundStrength, boolean accentBar, int radius) {
		if (style == WidgetStyle.MINIMAL || backgroundStrength <= 0.01F || alpha <= 0.001F) {
			return;
		}
		float a = Math.max(0.0F, Math.min(1.0F, backgroundStrength)) * alpha;
		switch (style) {
			case GHOST -> {
				GuiTheme.roundedFill(context, 0, 0, w, h, radius, alpha(0xFF343944, 0.80F * a));
				GuiTheme.roundedFill(context, 1, 1, w - 2, h - 2, Math.max(0, radius - 1), alpha(0xFF101216, 0.86F * a));
			}
			case GLASS -> {
				GuiTheme.roundedFill(context, 0, 0, w, h, radius + 1, alpha(0xFFFFFFFF, 0.10F * a));
				GuiTheme.roundedFill(context, 1, 1, w - 2, h - 2, radius, alpha(0xFF1B202B, 0.58F * a));
			}
			case SOLID -> {
				GuiTheme.roundedFill(context, 0, 0, w, h, radius, alpha(0xFF272B33, 0.90F * a));
				GuiTheme.roundedFill(context, 1, 1, w - 2, h - 2, Math.max(0, radius - 1), alpha(0xFF14171C, 0.96F * a));
			}
			default -> {
			}
		}
		if (accentBar && (style == WidgetStyle.GHOST || style == WidgetStyle.GLASS)) {
			int barH = Math.max(6, h - 10);
			GuiTheme.roundedFill(context, 3, (h - barH) / 2, 2, barH, 1, alpha(accent, 0.90F * a));
		}
	}

	/** Thin progress bar with rounded ends. */
	public static void bar(DrawContext context, int x, int y, int w, int h, float fraction, int fill, int track) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int radius = Math.max(1, h / 2);
		GuiTheme.roundedFill(context, x, y, w, h, radius, track);
		float clamped = Math.max(0.0F, Math.min(1.0F, fraction));
		if (clamped <= 0.001F) {
			return;
		}
		int filled = Math.max(h, Math.round(w * clamped));
		GuiTheme.roundedFill(context, x, y, Math.min(w, filled), h, radius, fill);
	}

	/** Cuts text to a pixel width and appends "...". */
	public static String trim(TextRenderer tr, String text, int maxWidth) {
		if (text == null || text.isEmpty() || maxWidth <= 0) {
			return "";
		}
		if (tr.getWidth(text) <= maxWidth) {
			return text;
		}
		int ellipsis = tr.getWidth("...");
		if (maxWidth <= ellipsis) {
			return "";
		}
		int end = text.length();
		while (end > 0 && tr.getWidth(text.substring(0, end)) + ellipsis > maxWidth) {
			end -= Character.charCount(text.codePointBefore(end));
		}
		return end <= 0 ? "" : text.substring(0, end).stripTrailing() + "...";
	}

	/** "snowy_plains" becomes "Snowy Plains". */
	public static String prettify(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (String part : raw.split("[_\\s]+")) {
			if (part.isEmpty()) {
				continue;
			}
			if (builder.length() > 0) {
				builder.append(' ');
			}
			builder.append(Character.toUpperCase(part.charAt(0)));
			if (part.length() > 1) {
				builder.append(part.substring(1));
			}
		}
		return builder.toString();
	}

	/** Counts items in the main inventory (36 slots) and the offhand. */
	public static int countItems(PlayerEntity player, Item... items) {
		if (player == null) {
			return 0;
		}
		int total = 0;
		for (ItemStack stack : player.getInventory().getMainStacks()) {
			total += count(stack, items);
		}
		return total + count(player.getOffHandStack(), items);
	}

	private static int count(ItemStack stack, Item... items) {
		if (stack.isEmpty()) {
			return 0;
		}
		for (Item item : items) {
			if (stack.isOf(item)) {
				return stack.getCount();
			}
		}
		return 0;
	}

	/** Seconds as m:ss for effect timers. */
	public static String formatDuration(int ticks) {
		int seconds = Math.max(0, ticks / 20);
		return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
	}
}
