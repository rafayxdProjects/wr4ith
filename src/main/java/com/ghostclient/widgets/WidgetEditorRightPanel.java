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

/** Right settings panel: selected widget options, appearance controls and presets. */
abstract class WidgetEditorRightPanel extends WidgetEditorView {
	protected WidgetEditorRightPanel(WidgetManager manager) {
		super(manager);
	}

	@Override
	protected void renderRight(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		GuiTheme.roundedBox(context, rightX, rightY, rightW, rightH, 8, alpha(C_PANEL, 0.98F * alpha),
				alpha(C_PANEL_BORDER, alpha));
		int pad = compact ? 7 : 10;
		int contentX = rightX + pad;
		int contentW = rightW - pad * 2;
		int clipX1 = rightX + 2;
		int clipY1 = rightY + 2;
		int clipX2 = rightX + rightW - 2;
		int clipY2 = rightY + rightH - 2;
		int scroll = (int) Math.round(rightScroll);
		WidgetConfig config = manager.getConfig();
		context.enableScissor(rightX + 1, rightY + 1, rightX + rightW - 1, rightY + rightH - 1);
		int cursor = pad;

		if (selected == null) {
			context.drawText(tr, "Select a widget.", contentX, rightY + cursor - scroll, alpha(C_DIM, alpha), false);
			cursor += 14;
		} else {
			int y = rightY + cursor - scroll;
			String name = WidgetRenderer.trim(tr, selected.getName(), contentW);
			context.drawText(tr, name, contentX, y, alpha(C_TEXT, alpha), false);
			cursor += 12;
			String sub = selected.getCategory().getDisplayName() + "  |  "
					+ (selected.isEnabled() ? "Visible" : "Hidden");
			context.drawText(tr, WidgetRenderer.trim(tr, sub, contentW), contentX, rightY + cursor - scroll,
					alpha(C_DIM, alpha), false);
			cursor += 12;
			for (String line : wrap(tr, selected.getDescription(), contentW)) {
				context.drawText(tr, line, contentX, rightY + cursor - scroll, alpha(C_MUTED, alpha), false);
				cursor += 10;
			}
			cursor += 4;

			// Visible toggle
			y = rightY + cursor - scroll;
			context.drawText(tr, "Visible", contentX, y, alpha(C_DIM, alpha), false);
			int sw = compact ? 18 : 20;
			int sh = compact ? 9 : 10;
			int swX = contentX + contentW - sw;
			int swY = y - 1;
			drawSwitch(context, swX, swY, sw, sh, selected.isEnabled(), alpha);
			recordClipped(swX - 4, y - 4, sw + 8, sh + 8, clipX1, clipY1, clipX2, clipY2, Action.TOGGLE_WIDGET,
					selected);
			cursor += compact ? 16 : 18;

			// Sliders
			cursor = drawSliderRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
					"Scale", formatScale(selected.getScale()), sliderFraction(selected, SL_SCALE),
					SL_SCALE, mouseX, mouseY, alpha);
			cursor = drawSliderRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
					"Opacity", percent(selected.getOpacity()), sliderFraction(selected, SL_OPACITY),
					SL_OPACITY, mouseX, mouseY, alpha);
			cursor = drawSliderRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
					"Background", percent(selected.getBackground()), sliderFraction(selected, SL_BACKGROUND),
					SL_BACKGROUND, mouseX, mouseY, alpha);
			cursor = drawSliderRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
					"Position X", percent(selected.getX()), sliderFraction(selected, SL_POS_X),
					SL_POS_X, mouseX, mouseY, alpha);
			cursor = drawSliderRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
					"Position Y", percent(selected.getY()), sliderFraction(selected, SL_POS_Y),
					SL_POS_Y, mouseX, mouseY, alpha);

			// Reset buttons
			int gap = 5;
			int bw = (contentW - gap) / 2;
			int bh = compact ? 16 : 18;
			y = rightY + cursor - scroll;
			boolean hoverA = hitsEnabled && inside(mouseX, mouseY, contentX, y, bw, bh);
			boolean hoverB = hitsEnabled && inside(mouseX, mouseY, contentX + bw + gap, y, bw, bh);
			drawButton(context, tr, "Reset Widget", contentX, y, bw, bh, 0, hoverA, false, alpha);
			drawButton(context, tr, "Reset All", contentX + bw + gap, y, bw, bh, 0, hoverB, false, alpha);
			recordClipped(contentX, y, bw, bh, clipX1, clipY1, clipX2, clipY2, Action.RESET_WIDGET, null);
			recordClipped(contentX + bw + gap, y, bw, bh, clipX1, clipY1, clipX2, clipY2, Action.RESET_ALL, null);
			cursor += bh + (compact ? 8 : 10);
		}

		// Appearance section
		cursor = divider(context, contentX, contentW, cursor, scroll, alpha);
		context.drawText(tr, "APPEARANCE", contentX, rightY + cursor - scroll, alpha(C_MUTED, alpha), false);
		cursor += compact ? 12 : 14;

		int rowH = compact ? 17 : 19;
		int chipH = compact ? 14 : 16;

		// Style cycler
		int y = rightY + cursor - scroll;
		context.drawText(tr, "Style", contentX, y + (chipH - tr.fontHeight) / 2, alpha(C_DIM, alpha), false);
		int boxW = compact ? 78 : 88;
		int boxX = contentX + contentW - boxW;
		int arrowW = 14;
		boolean prevHover = hitsEnabled && inside(mouseX, mouseY, boxX, y, arrowW, chipH);
		boolean nextHover = hitsEnabled && inside(mouseX, mouseY, boxX + boxW - arrowW, y, arrowW, chipH);
		GuiTheme.roundedBox(context, boxX, y, boxW, chipH, 4, alpha(C_BTN, 0.98F * alpha), alpha(C_PANEL_BORDER, alpha));
		context.drawText(tr, "<", boxX + 5, y + (chipH - tr.fontHeight) / 2, alpha(prevHover ? C_TEXT : C_MUTED, alpha), false);
		context.drawText(tr, ">", boxX + boxW - arrowW + 5, y + (chipH - tr.fontHeight) / 2,
				alpha(nextHover ? C_TEXT : C_MUTED, alpha), false);
		String styleName = WidgetRenderer.trim(tr, config.getStyle().getDisplayName(), boxW - arrowW * 2 - 2);
		context.drawText(tr, styleName, boxX + (boxW - tr.getWidth(styleName)) / 2, y + (chipH - tr.fontHeight) / 2,
				alpha(C_TEXT, alpha), false);
		recordClipped(boxX, y, arrowW, chipH, clipX1, clipY1, clipX2, clipY2, Action.STYLE_PREV, null);
		recordClipped(boxX + boxW - arrowW, y, arrowW, chipH, clipX1, clipY1, clipX2, clipY2, Action.STYLE_NEXT, null);
		cursor += rowH;

		// Accent swatches
		y = rightY + cursor - scroll;
		context.drawText(tr, "Accent", contentX, y, alpha(C_DIM, alpha), false);
		int swatch = 9;
		int swGap = 3;
		int totalW = WidgetRenderer.ACCENT_NAMES.length * swatch + (WidgetRenderer.ACCENT_NAMES.length - 1) * swGap;
		int swStart = contentX + contentW - totalW;
		for (int i = 0; i < WidgetRenderer.ACCENT_NAMES.length; i++) {
			int sx = swStart + i * (swatch + swGap);
			if (i == config.getAccentIndex()) {
				GuiTheme.roundedFill(context, sx - 2, y - 2, swatch + 4, swatch + 4, 4, alpha(C_TEXT, 0.75F * alpha));
			}
			GuiTheme.roundedFill(context, sx, y, swatch, swatch, 3, alpha(WidgetRenderer.accent(i), alpha));
			recordClipped(sx - 2, y - 3, swatch + 4, swatch + 6, clipX1, clipY1, clipX2, clipY2, Action.ACCENT, i);
		}
		cursor += rowH;

		// Snap and animation toggles
		cursor = toggleRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
				"Snap to Grid", config.isSnapToGrid(), Action.TOGGLE_SNAP, mouseX, mouseY, alpha, rowH);
		cursor = toggleRow(context, tr, contentX, contentW, cursor, scroll, clipX1, clipY1, clipX2, clipY2,
				"Animations", config.isAnimations(), Action.TOGGLE_ANIM, mouseX, mouseY, alpha, rowH);

		// Editor keybind button
		y = rightY + cursor - scroll;
		context.drawText(tr, "Editor Key", contentX, y + (chipH - tr.fontHeight) / 2, alpha(C_DIM, alpha), false);
		int keyW = compact ? 74 : 86;
		int keyX = contentX + contentW - keyW;
		boolean keyHover = hitsEnabled && inside(mouseX, mouseY, keyX, y, keyW, chipH);
		int keyBorder = captureKey ? accentColor : (keyHover ? GuiTheme.lerp(C_PANEL_BORDER, accentColor, 0.35F) : C_PANEL_BORDER);
		GuiTheme.roundedBox(context, keyX, y, keyW, chipH, 4, alpha(captureKey ? C_ROW_SEL : C_BTN, 0.98F * alpha),
				alpha(keyBorder, alpha));
		String keyName = captureKey ? "Press key..." : WidgetRenderer.trim(tr, manager.getEditorKey().getName(), keyW - 8);
		context.drawText(tr, keyName, keyX + (keyW - tr.getWidth(keyName)) / 2, y + (chipH - tr.fontHeight) / 2,
				alpha(captureKey ? accentColor : C_DIM, alpha), false);
		recordClipped(keyX, y, keyW, chipH, clipX1, clipY1, clipX2, clipY2, Action.KEY_CAPTURE, null);
		cursor += rowH + 2;

		// Presets
		cursor = divider(context, contentX, contentW, cursor, scroll, alpha);
		context.drawText(tr, "LAYOUT PRESETS", contentX, rightY + cursor - scroll, alpha(C_MUTED, alpha), false);
		cursor += compact ? 12 : 14;

		List<String> presetNames = manager.getPresetNames();
		if (presetIndex >= presetNames.size()) {
			presetIndex = 0;
		}
		if (presetIndex < 0) {
			presetIndex = Math.max(0, presetNames.size() - 1);
		}
		String presetName = presetNames.isEmpty() ? "-" : presetNames.get(presetIndex);
		y = rightY + cursor - scroll;
		int pArrow = 16;
		int pBoxH = chipH;
		boolean pHoverPrev = hitsEnabled && inside(mouseX, mouseY, contentX, y, pArrow, pBoxH);
		boolean pHoverNext = hitsEnabled && inside(mouseX, mouseY, contentX + contentW - pArrow, y, pArrow, pBoxH);
		GuiTheme.roundedBox(context, contentX, y, pArrow, pBoxH, 4, alpha(pHoverPrev ? C_BTN_HOVER : C_BTN, 0.98F * alpha),
				alpha(C_PANEL_BORDER, alpha));
		GuiTheme.roundedBox(context, contentX + contentW - pArrow, y, pArrow, pBoxH, 4,
				alpha(pHoverNext ? C_BTN_HOVER : C_BTN, 0.98F * alpha), alpha(C_PANEL_BORDER, alpha));
		GuiTheme.roundedBox(context, contentX + pArrow + 4, y, contentW - pArrow * 2 - 8, pBoxH, 4,
				alpha(C_PANEL_INNER, 0.98F * alpha), alpha(C_PANEL_BORDER, alpha));
		context.drawText(tr, "<", contentX + 5, y + (pBoxH - tr.fontHeight) / 2, alpha(pHoverPrev ? C_TEXT : C_MUTED, alpha), false);
		context.drawText(tr, ">", contentX + contentW - pArrow + 5, y + (pBoxH - tr.fontHeight) / 2,
				alpha(pHoverNext ? C_TEXT : C_MUTED, alpha), false);
		String presetShown = WidgetRenderer.trim(tr, presetName + (manager.isBuiltinPreset(presetName) ? " (built-in)" : ""),
				contentW - pArrow * 2 - 16);
		context.drawText(tr, presetShown, contentX + (contentW - tr.getWidth(presetShown)) / 2, y + (pBoxH - tr.fontHeight) / 2,
				alpha(C_TEXT, alpha), false);
		recordClipped(contentX, y, pArrow, pBoxH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_PREV, null);
		recordClipped(contentX + contentW - pArrow, y, pArrow, pBoxH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_NEXT, null);
		cursor += pBoxH + 5;

		int btnH = compact ? 15 : 17;
		int btnGap = 4;
		int b1 = (contentW - btnGap * 2) / 3;
		int b3 = contentW - btnGap * 2 - b1 * 2;
		y = rightY + cursor - scroll;
		boolean applyHover = hitsEnabled && inside(mouseX, mouseY, contentX, y, b1, btnH);
		boolean saveHover = hitsEnabled && inside(mouseX, mouseY, contentX + b1 + btnGap, y, b1, btnH);
		boolean deleteHover = hitsEnabled && inside(mouseX, mouseY, contentX + (b1 + btnGap) * 2, y, b3, btnH);
		boolean canDelete = !presetNames.isEmpty() && !manager.isBuiltinPreset(presetName);
		drawButton(context, tr, "Apply", contentX, y, b1, btnH, 1, applyHover, false, alpha);
		drawButton(context, tr, "Save", contentX + b1 + btnGap, y, b1, btnH, 0, saveHover, false, alpha);
		drawButton(context, tr, "Delete", contentX + (b1 + btnGap) * 2, y, b3, btnH, 2, deleteHover, !canDelete, alpha);
		recordClipped(contentX, y, b1, btnH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_APPLY, null);
		recordClipped(contentX + b1 + btnGap, y, b1, btnH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_SAVE, null);
		recordClipped(contentX + (b1 + btnGap) * 2, y, b3, btnH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_DELETE, null);
		cursor += btnH + 5;

		int inputH = compact ? 15 : 17;
		y = rightY + cursor - scroll;
		int inputBorder = presetFocused ? accentColor : C_PANEL_BORDER;
		GuiTheme.roundedBox(context, contentX, y, contentW, inputH, 4, alpha(C_PANEL_INNER, 0.98F * alpha),
				alpha(inputBorder, alpha));
		int textY = y + (inputH - tr.fontHeight) / 2;
		if (presetNameInput.isEmpty()) {
			context.drawText(tr, "Preset name", contentX + 5, textY, alpha(C_MUTED, alpha), false);
		} else {
			String shown = WidgetRenderer.trim(tr, presetNameInput, contentW - 10);
			context.drawText(tr, shown, contentX + 5, textY, alpha(C_TEXT, alpha), false);
		}
		if (presetFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
			int caretX = contentX + 5 + (presetNameInput.isEmpty() ? 0 : tr.getWidth(WidgetRenderer.trim(tr, presetNameInput, contentW - 10))) + 1;
			context.fill(caretX, y + 3, caretX + 1, y + inputH - 3, alpha(accentColor, alpha));
		}
		recordClipped(contentX, y, contentW, inputH, clipX1, clipY1, clipX2, clipY2, Action.PRESET_FOCUS, null);
		cursor += inputH + 4;

		String hint = compact ? "Enter saves as a preset." : "Press Enter to save the current layout as a preset.";
		context.drawText(tr, WidgetRenderer.trim(tr, hint, contentW), contentX, rightY + cursor - scroll,
				alpha(C_MUTED, alpha), false);
		cursor += 11;
		cursor += pad;

		context.disableScissor();

		rightContentHeight = cursor;
		double maxScroll = Math.max(0.0, rightContentHeight - rightH);
		rightScroll = Math.max(0.0, Math.min(maxScroll, rightScroll));
		if (maxScroll > 0.5) {
			int trackX = rightX + rightW - 4;
			int thumbH = Math.max(14, Math.round(rightH * rightH / (float) rightContentHeight));
			int thumbY = rightY + 3 + (int) Math.round((rightH - 6 - thumbH) * (rightScroll / maxScroll));
			GuiTheme.roundedFill(context, trackX, thumbY, 2, thumbH, 1, alpha(C_DIM, 0.6F * alpha));
		}
	}

}
