package com.ghostclient.widgets;

import com.ghostclient.gui.GuiTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Shared state and small helpers of the Widget Editor: palette, geometry fields,
 * hit recording, sliders and button drawing.
 */
abstract class WidgetEditorBase extends Screen {
	protected enum Action {
		DONE, SELECT_WIDGET, TOGGLE_WIDGET, WIDGET_DRAG, WIDGET_RESIZE, SLIDER, RESET_WIDGET, RESET_ALL,
		STYLE_PREV, STYLE_NEXT, ACCENT, TOGGLE_SNAP, TOGGLE_ANIM, KEY_CAPTURE, PRESET_PREV, PRESET_NEXT,
		PRESET_APPLY, PRESET_SAVE, PRESET_DELETE, PRESET_FOCUS
	}

	protected record Hit(int x, int y, int w, int h, Action action, Object data) {
		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
		}
	}

	protected record SliderRef(Widget widget, int kind) {
	}

	protected static final int SL_SCALE = 0;
	protected static final int SL_OPACITY = 1;
	protected static final int SL_BACKGROUND = 2;
	protected static final int SL_POS_X = 3;
	protected static final int SL_POS_Y = 4;

	// Editor palette: neutral dark grey and black, independent of the ClickGUI theme.
	protected static final int C_PANEL = 0xFF111318;
	protected static final int C_PANEL_BORDER = 0xFF252932;
	protected static final int C_PANEL_INNER = 0xFF0D0F13;
	protected static final int C_ROW_HOVER = 0xFF1B1F27;
	protected static final int C_ROW_SEL = 0xFF222733;
	protected static final int C_DIVIDER = 0xFF222630;
	protected static final int C_TEXT = 0xFFF2F4F8;
	protected static final int C_DIM = 0xFF9AA2AE;
	protected static final int C_MUTED = 0xFF6E7682;
	protected static final int C_TRACK = 0xFF232730;
	protected static final int C_BTN = 0xFF1A1E26;
	protected static final int C_BTN_HOVER = 0xFF252B36;
	protected static final int C_AMBER = 0xFFFFBE6B;

	protected static final int VW = 480;
	protected static final int VH = 270;
	protected static final int GRID = 8;

	protected final WidgetManager manager;
	protected final List<Hit> hits = new ArrayList<>();

	protected Widget selected;
	protected Widget dragWidget;
	protected double dragOffsetX;
	protected double dragOffsetY;
	protected Widget resizeWidget;
	protected SliderRef dragSlider;
	protected double dragSliderX1;
	protected double dragSliderW;

	protected boolean compact;
	protected int accentColor;
	protected int winX;
	protected int winY;
	protected int winW;
	protected int winH;
	protected int headerH;
	protected int sideX;
	protected int sideY;
	protected int sideW;
	protected int sideH;
	protected int centerX;
	protected int centerY;
	protected int centerW;
	protected int centerH;
	protected int rightX;
	protected int rightY;
	protected int rightW;
	protected int rightH;
	protected int areaX;
	protected int areaY;
	protected int areaW;
	protected int areaH;
	protected float areaScale = 1.0F;

	protected double sideScroll;
	protected double sideMax;
	protected double rightScroll;
	protected double rightContentHeight;

	protected int selX;
	protected int selY;
	protected int selW;
	protected int selH;

	protected int presetIndex;
	protected String presetNameInput = "";
	protected boolean presetFocused;
	protected boolean captureKey;
	protected String status = "";
	protected boolean statusError;
	protected long statusUntil;

	protected boolean hitsEnabled;
	protected float openAnim;
	protected long lastFrameNanos;

	protected WidgetEditorBase(WidgetManager manager) {
		super(Text.literal("Widget Editor"));
		this.manager = manager;
		this.selected = manager.getWidget("player_status");
		if (this.selected == null && !manager.getWidgets().isEmpty()) {
			this.selected = manager.getWidgets().get(0);
		}
	}

	protected int drawSliderRow(DrawContext context, TextRenderer tr, int contentX, int contentW, int cursor, int scroll,
			int clipX1, int clipY1, int clipX2, int clipY2, String label, String valueText, float fraction, int kind,
			int mouseX, int mouseY, float alpha) {
		int y = rightY + cursor - scroll;
		int trackY = y + (compact ? 10 : 11);
		int trackH = 4;
		context.drawText(tr, label, contentX, y, alpha(C_DIM, alpha), false);
		context.drawText(tr, valueText, contentX + contentW - tr.getWidth(valueText), y, alpha(C_TEXT, alpha), false);
		boolean hovered = hitsEnabled && inside(mouseX, mouseY, contentX, y + 7, contentW, 12);
		int trackColor = hovered ? 0xFF2C313C : C_TRACK;
		GuiTheme.roundedFill(context, contentX, trackY, contentW, trackH, 2, alpha(trackColor, alpha));
		float f = Math.max(0.0F, Math.min(1.0F, fraction));
		int fillW = Math.max(f > 0.001F ? 4 : 0, Math.round(contentW * f));
		if (fillW > 0) {
			GuiTheme.roundedFill(context, contentX, trackY, fillW, trackH, 2, alpha(accentColor, alpha));
			int knobX = contentX + fillW - 2;
			GuiTheme.roundedFill(context, knobX, trackY - 1, 6, 6, 3, alpha(C_TEXT, alpha));
		}
		recordClipped(contentX, y + 7, contentW, 12, clipX1, clipY1, clipX2, clipY2, Action.SLIDER,
				new SliderRef(selected, kind));
		return cursor + (compact ? 21 : 24);
	}

	protected int toggleRow(DrawContext context, TextRenderer tr, int contentX, int contentW, int cursor, int scroll,
			int clipX1, int clipY1, int clipX2, int clipY2, String label, boolean on, Action action,
			int mouseX, int mouseY, float alpha, int rowH) {
		int y = rightY + cursor - scroll;
		context.drawText(tr, label, contentX, y + 2, alpha(C_DIM, alpha), false);
		int sw = compact ? 18 : 20;
		int sh = compact ? 9 : 10;
		int swX = contentX + contentW - sw;
		int swY = y + 1;
		drawSwitch(context, swX, swY, sw, sh, on, alpha);
		recordClipped(swX - 5, y - 1, sw + 10, rowH - 2, clipX1, clipY1, clipX2, clipY2, action, null);
		return cursor + rowH;
	}

	protected int divider(DrawContext context, int contentX, int contentW, int cursor, int scroll, float alpha) {
		int y = rightY + cursor - scroll;
		context.fill(contentX, y, contentX + contentW, y + 1, alpha(C_DIVIDER, alpha));
		return cursor + 7;
	}

	protected void drawSwitch(DrawContext context, int x, int y, int w, int h, boolean on, float alpha) {
		GuiTheme.roundedFill(context, x, y, w, h, h / 2, alpha(on ? accentColor : C_TRACK, alpha));
		int knob = h - 2;
		int knobX = on ? x + w - 1 - knob : x + 1;
		GuiTheme.roundedFill(context, knobX, y + 1, knob, knob, knob / 2, alpha(on ? 0xFFFFFFFF : 0xFF8B93A0, alpha));
	}

	protected void drawButton(DrawContext context, TextRenderer tr, String label, int x, int y, int w, int h, int style,
			boolean hovered, boolean disabled, float alpha) {
		int bg;
		int border;
		int text;
		if (disabled) {
			bg = C_BTN;
			border = C_PANEL_BORDER;
			text = C_MUTED;
		} else if (style == 1) {
			bg = hovered ? GuiTheme.lerp(accentColor, 0xFFFFFFFF, 0.16F) : accentColor;
			border = accentColor;
			text = 0xFF0C0E12;
		} else if (style == 2) {
			bg = hovered ? GuiTheme.lerp(C_BTN, C_AMBER, 0.16F) : C_BTN;
			border = hovered ? C_AMBER : C_PANEL_BORDER;
			text = hovered ? C_AMBER : C_DIM;
		} else {
			bg = hovered ? C_BTN_HOVER : C_BTN;
			border = hovered ? GuiTheme.lerp(C_PANEL_BORDER, accentColor, 0.35F) : C_PANEL_BORDER;
			text = hovered ? C_TEXT : C_DIM;
		}
		GuiTheme.roundedBox(context, x, y, w, h, 5, alpha(bg, 0.98F * alpha), alpha(border, alpha));
		String shown = WidgetRenderer.trim(tr, label, w - 6);
		context.drawText(tr, shown, x + (w - tr.getWidth(shown)) / 2, y + (h - tr.fontHeight) / 2,
				alpha(text, alpha), false);
	}

	// ------------------------------------------------------------------ helpers


	protected static float sliderFraction(Widget widget, int kind) {
		return switch (kind) {
			case SL_SCALE -> (widget.getScale() - 0.5F) / 2.0F;
			case SL_OPACITY -> (widget.getOpacity() - 0.10F) / 0.90F;
			case SL_BACKGROUND -> widget.getBackground();
			case SL_POS_X -> (float) widget.getX();
			case SL_POS_Y -> (float) widget.getY();
			default -> 0.0F;
		};
	}

	protected void applySlider(SliderRef ref, double rawFraction) {
		float fraction = (float) Math.max(0.0, Math.min(1.0, rawFraction));
		Widget widget = ref.widget();
		switch (ref.kind()) {
			case SL_SCALE -> widget.setScale(0.5F + fraction * 2.0F);
			case SL_OPACITY -> widget.setOpacity(0.10F + fraction * 0.90F);
			case SL_BACKGROUND -> widget.setBackground(fraction);
			case SL_POS_X -> widget.setX(fraction);
			case SL_POS_Y -> widget.setY(fraction);
			default -> {
			}
		}
		manager.markDirty();
	}

	protected static String formatScale(float scale) {
		return String.format(Locale.ROOT, "%.2fx", scale);
	}

	protected static String percent(double fraction) {
		return Math.round(fraction * 100.0) + "%";
	}

	protected void status(String message, boolean error) {
		status = message;
		statusError = error;
		statusUntil = System.currentTimeMillis() + 4000L;
	}

	protected String liveStatus() {
		if (status == null || status.isEmpty() || System.currentTimeMillis() >= statusUntil) {
			return "";
		}
		return status;
	}

	protected static int alpha(int color, float a) {
		return GuiTheme.alpha(color, a);
	}

	protected static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	protected void record(int x, int y, int w, int h, Action action, Object data) {
		if (!hitsEnabled || w <= 0 || h <= 0) {
			return;
		}
		hits.add(new Hit(x, y, w, h, action, data));
	}

	protected void recordClipped(int x, int y, int w, int h, int clipX1, int clipY1, int clipX2, int clipY2,
			Action action, Object data) {
		if (!hitsEnabled || w <= 0 || h <= 0) {
			return;
		}
		int x1 = Math.max(x, clipX1);
		int y1 = Math.max(y, clipY1);
		int x2 = Math.min(x + w, clipX2);
		int y2 = Math.min(y + h, clipY2);
		if (x2 > x1 && y2 > y1) {
			hits.add(new Hit(x1, y1, x2 - x1, y2 - y1, action, data));
		}
	}

	// ------------------------------------------------------------------ input


	protected static String dropLast(String value) {
		if (value == null || value.isEmpty()) {
			return "";
		}
		return value.substring(0, value.offsetByCodePoints(value.length(), -1));
	}

	protected static List<String> wrap(TextRenderer tr, String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		if (text == null || text.isEmpty() || maxWidth <= 8) {
			return lines;
		}
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (word.isEmpty()) {
				continue;
			}
			String candidate = line.length() == 0 ? word : line + " " + word;
			if (tr.getWidth(candidate) <= maxWidth) {
				line.setLength(0);
				line.append(candidate);
				continue;
			}
			if (line.length() > 0) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (tr.getWidth(word) > maxWidth) {
				String rest = word;
				while (tr.getWidth(rest) > maxWidth && rest.length() > 1) {
					rest = rest.substring(0, rest.length() - 1);
				}
				lines.add(rest);
			} else {
				line.append(word);
			}
			if (lines.size() >= 4) {
				return lines;
			}
		}
		if (line.length() > 0 && lines.size() < 4) {
			lines.add(line.toString());
		}
		return lines;
	}

	protected abstract void renderRight(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha);
}
