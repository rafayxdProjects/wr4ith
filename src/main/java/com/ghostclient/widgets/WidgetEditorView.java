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

/** Editor lifecycle, header, widget library sidebar and the live HUD preview. */
abstract class WidgetEditorView extends WidgetEditorBase {
	protected WidgetEditorView(WidgetManager manager) {
		super(manager);
	}

	@Override
	protected void init() {
		hits.clear();
		hitsEnabled = false;
		openAnim = 0.0F;
		lastFrameNanos = 0L;
		dragWidget = null;
		resizeWidget = null;
		dragSlider = null;
		captureKey = false;
		presetFocused = false;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		captureKey = false;
		presetFocused = false;
		dragWidget = null;
		resizeWidget = null;
		dragSlider = null;
		hits.clear();
		manager.saveNow();
		super.removed();
	}

	// ------------------------------------------------------------------ frame

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		context.fill(0, 0, this.width, this.height, alpha(0xFF04060A, 0.62F * openAnim));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastFrameNanos) / 1_000_000_000.0F);
		lastFrameNanos = now;
		WidgetConfig config = manager.getConfig();
		if (config.isAnimations()) {
			openAnim = GuiTheme.approach(openAnim, 1.0F, dt, 14.0F);
			if (openAnim > 0.995F) {
				openAnim = 1.0F;
			}
		} else {
			openAnim = 1.0F;
		}
		renderBackground(context, mouseX, mouseY, deltaTicks);
		hits.clear();
		hitsEnabled = openAnim >= 0.995F;
		float alpha = Math.max(0.0F, Math.min(1.0F, openAnim));
		if (alpha <= 0.001F) {
			return;
		}
		accentColor = WidgetRenderer.accent(config.getAccentIndex());
		layoutGeometry();

		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		float scale = 1.0F - 0.03F * (1.0F - openAnim);
		float offsetY = 8.0F * (1.0F - openAnim);
		float cx = this.width / 2.0F;
		float cy = this.height / 2.0F;
		context.getMatrices().pushMatrix();
		context.getMatrices().translate(cx, cy + offsetY);
		context.getMatrices().scale(scale, scale);
		context.getMatrices().translate(-cx, -cy);

		renderHeader(context, tr, mouseX, mouseY, alpha);
		renderSidebar(context, tr, mouseX, mouseY, alpha);
		renderPreview(context, tr, dt, alpha);
		renderRight(context, tr, mouseX, mouseY, alpha);

		context.getMatrices().popMatrix();
	}

	protected void layoutGeometry() {
		compact = this.width < 720 || this.height < 430;
		int margin = compact ? 6 : 12;
		winW = Math.min(920, Math.max(280, this.width - margin * 2));
		winH = Math.min(560, Math.max(180, this.height - margin * 2));
		winX = (this.width - winW) / 2;
		winY = (this.height - winH) / 2;
		headerH = compact ? 24 : 36;
		int gap = compact ? 6 : 8;
		int topGap = compact ? 4 : 6;
		int contentY = winY + headerH + topGap;
		int contentH = Math.max(40, winH - headerH - topGap);

		sideX = winX;
		sideY = contentY;
		sideW = compact ? 96 : 176;
		sideH = contentH;

		rightW = compact ? 152 : 218;
		rightX = winX + winW - rightW;
		rightY = contentY;
		rightH = contentH;

		centerX = sideX + sideW + gap;
		centerW = Math.max(60, rightX - gap - centerX);
		centerY = contentY;
		centerH = contentH;
	}

	protected void renderHeader(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		GuiTheme.roundedBox(context, winX, winY, winW, headerH, 8, alpha(C_PANEL, 0.98F * alpha),
				alpha(C_PANEL_BORDER, alpha));
		if (compact) {
			context.drawText(tr, "Widget Editor", winX + 10, winY + (headerH - tr.fontHeight) / 2,
					alpha(C_TEXT, alpha), false);
		} else {
			context.drawText(tr, "WIDGET EDITOR", winX + 14, winY + 8, alpha(C_TEXT, alpha), false);
			context.drawText(tr, "Drag to move. Drag a corner to resize. Changes save automatically.",
					winX + 14, winY + 21, alpha(C_MUTED, alpha), false);
		}
		int bw = compact ? 46 : 58;
		int bh = compact ? 16 : 20;
		int bx = winX + winW - bw - (compact ? 8 : 12);
		int by = winY + (headerH - bh) / 2;
		boolean hovered = hitsEnabled && inside(mouseX, mouseY, bx, by, bw, bh);
		drawButton(context, tr, "Done", bx, by, bw, bh, 1, hovered, false, alpha);
		record(bx, by, bw, bh, Action.DONE, null);
	}

	// ------------------------------------------------------------------ sidebar

	protected void renderSidebar(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		GuiTheme.roundedBox(context, sideX, sideY, sideW, sideH, 8, alpha(C_PANEL, 0.98F * alpha),
				alpha(C_PANEL_BORDER, alpha));
		int rowPad = compact ? 3 : 6;
		int rowX = sideX + rowPad;
		int rowW = sideW - rowPad * 2;
		int rowH = compact ? 17 : 21;
		int catH = compact ? 13 : 16;
		int top = compact ? 5 : 7;

		List<Widget> widgets = manager.getWidgets();
		int total = top + 13 + 4;
		for (WidgetCategory category : WidgetCategory.values()) {
			total += catH;
			for (Widget widget : widgets) {
				if (widget.getCategory() == category) {
					total += rowH + 1;
				}
			}
		}
		sideMax = Math.max(0, total - sideH);
		sideScroll = Math.max(0, Math.min(sideMax, sideScroll));
		int scroll = (int) Math.round(sideScroll);
		int clipX1 = sideX + 2;
		int clipY1 = sideY + 2;
		int clipX2 = sideX + sideW - 2;
		int clipY2 = sideY + sideH - 2;

		context.enableScissor(sideX + 1, sideY + 1, sideX + sideW - 1, sideY + sideH - 1);
		int cursor = top;
		context.drawText(tr, "WIDGETS", rowX + 5, sideY + cursor - scroll, alpha(C_MUTED, alpha), false);
		cursor += 13;
		for (WidgetCategory category : WidgetCategory.values()) {
			context.drawText(tr, category.getDisplayName().toUpperCase(Locale.ROOT), rowX + 5, sideY + cursor - scroll,
					alpha(C_MUTED, alpha), false);
			cursor += catH;
			for (Widget widget : widgets) {
				if (widget.getCategory() != category) {
					continue;
				}
				int y = sideY + cursor - scroll;
				if (y + rowH >= clipY1 && y < clipY2) {
					boolean selectedRow = widget == selected;
					boolean hovered = hitsEnabled && inside(mouseX, mouseY, rowX, y, rowW, rowH);
					if (selectedRow) {
						GuiTheme.roundedFill(context, rowX, y, rowW, rowH, 5, alpha(C_ROW_SEL, 0.98F * alpha));
						GuiTheme.roundedFill(context, rowX, y + 4, 2, rowH - 8, 1, alpha(accentColor, alpha));
					} else if (hovered) {
						GuiTheme.roundedFill(context, rowX, y, rowW, rowH, 5, alpha(C_ROW_HOVER, 0.98F * alpha));
					}
					int sw = compact ? 14 : 18;
					int sh = compact ? 8 : 10;
					int swX = rowX + 5;
					int swY = y + (rowH - sh) / 2;
					drawSwitch(context, swX, swY, sw, sh, widget.isEnabled(), alpha);
					int nameX = swX + sw + 5;
					int nameMax = rowX + rowW - nameX - 3;
					String name = WidgetRenderer.trim(tr, widget.getName(), nameMax);
					int nameColor = widget.isEnabled() ? C_TEXT : C_MUTED;
					context.drawText(tr, name, nameX, y + (rowH - tr.fontHeight) / 2, alpha(nameColor, alpha), false);
					recordClipped(rowX, y, rowW, rowH, clipX1, clipY1, clipX2, clipY2, Action.SELECT_WIDGET, widget);
					recordClipped(swX - 3, y, sw + 6, rowH, clipX1, clipY1, clipX2, clipY2, Action.TOGGLE_WIDGET,
							widget);
				} else {
					recordClipped(rowX, y, rowW, rowH, clipX1, clipY1, clipX2, clipY2, Action.SELECT_WIDGET, widget);
					recordClipped(rowX + 2, y, compact ? 20 : 24, rowH, clipX1, clipY1, clipX2, clipY2,
							Action.TOGGLE_WIDGET, widget);
				}
				cursor += rowH + 1;
			}
		}
		context.disableScissor();
		if (sideMax > 0.5) {
			int trackX = sideX + sideW - 4;
			int thumbH = Math.max(14, Math.round(sideH * sideH / total));
			int thumbY = sideY + 3 + (int) Math.round((sideH - 6 - thumbH) * (sideScroll / sideMax));
			GuiTheme.roundedFill(context, trackX, thumbY, 2, thumbH, 1, alpha(C_DIM, 0.6F * alpha));
		}
	}

	// ------------------------------------------------------------------ preview

	protected void renderPreview(DrawContext context, TextRenderer tr, float dt, float alpha) {
		GuiTheme.roundedBox(context, centerX, centerY, centerW, centerH, 8, alpha(C_PANEL, 0.98F * alpha),
				alpha(C_PANEL_BORDER, alpha));
		int margin = compact ? 5 : 8;
		int hintH = compact ? 11 : 14;
		int availW = Math.max(20, centerW - margin * 2);
		int availH = Math.max(20, centerH - margin * 2 - hintH);
		areaScale = Math.min(availW / (float) VW, availH / (float) VH);
		if (areaScale <= 0.0F) {
			return;
		}
		areaW = Math.max(1, Math.round(VW * areaScale));
		areaH = Math.max(1, Math.round(VH * areaScale));
		areaX = centerX + (centerW - areaW) / 2;
		areaY = centerY + margin + (availH - areaH) / 2;

		WidgetConfig config = manager.getConfig();
		context.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);
		// Soft dark backdrop so widget transparency reads like it does over the game.
		context.fill(areaX, areaY, areaX + areaW, areaY + areaH, alpha(0xFF0C0E13, alpha));
		int bands = 6;
		int bandH = Math.max(1, Math.round(areaH * 0.42F / bands));
		for (int i = 0; i < bands; i++) {
			int color = GuiTheme.lerp(0xFF172030, 0xFF0C0E13, (i + 1) / (float) bands);
			context.fill(areaX, areaY + i * bandH, areaX + areaW, Math.min(areaY + areaH, areaY + (i + 1) * bandH),
					alpha(color, alpha));
		}
		int groundY = areaY + Math.round(areaH * 0.72F);
		context.fill(areaX, groundY, areaX + areaW, areaY + areaH, alpha(0xFF090B0F, alpha));
		if (config.isSnapToGrid()) {
			int gridVirtual = GRID;
			while (gridVirtual * areaScale < 5.0F) {
				gridVirtual *= 2;
			}
			int gridAlpha = alpha(0xFFFFFFFF, 0.045F * alpha);
			for (int gx = gridVirtual; gx < VW; gx += gridVirtual) {
				int px = areaX + Math.round(gx * areaScale);
				context.fill(px, areaY, px + 1, areaY + areaH, gridAlpha);
			}
			for (int gy = gridVirtual; gy < VH; gy += gridVirtual) {
				int py = areaY + Math.round(gy * areaScale);
				context.fill(areaX, py, areaX + areaW, py + 1, gridAlpha);
			}
		}

		WidgetContext widgetContext = new WidgetContext(MinecraftClient.getInstance(), tr, true, dt,
				config.isAnimations(), accentColor);
		WidgetStyle style = config.getStyle();
		List<Widget> widgets = manager.getWidgets();
		boolean selectedVisible = false;
		for (Widget widget : widgets) {
			widget.updateAppear(dt, config.isAnimations());
			widget.update(widgetContext);
			int baseW = widget.getWidth();
			int baseH = widget.getHeight();
			if (baseW <= 0 || baseH <= 0) {
				continue;
			}
			float scale = widget.getScale();
			double scaledW = baseW * scale;
			double scaledH = baseH * scale;
			double maxX = Math.max(0.0, VW - scaledW);
			double maxY = Math.max(0.0, VH - scaledH);
			double vx = Math.round(widget.getX() * maxX);
			double vy = Math.round(widget.getY() * maxY);
			float fx = areaX + (float) (vx * areaScale);
			float fy = areaY + (float) (vy * areaScale);
			int bx = Math.round(fx);
			int by = Math.round(fy);
			int bw = Math.max(1, Math.round((float) (scaledW * areaScale)));
			int bh = Math.max(1, Math.round((float) (scaledH * areaScale)));
			float widgetAlpha = widget.isEnabled() ? widget.getOpacity() * widget.getAppear()
					: Math.min(0.34F, widget.getOpacity() * 0.4F);
			context.getMatrices().pushMatrix();
			context.getMatrices().translate(fx, fy);
			context.getMatrices().scale(areaScale * scale, areaScale * scale);
			widget.draw(new WidgetCanvas(context, tr, style, accentColor, widgetAlpha, widget.getBackground()));
			context.getMatrices().popMatrix();
			recordClipped(bx, by, bw, bh, areaX, areaY, areaX + areaW, areaY + areaH, Action.WIDGET_DRAG, widget);
			if (widget == selected) {
				selectedVisible = true;
				selX = bx;
				selY = by;
				selW = bw;
				selH = bh;
			}
		}
		if (selected != null && selectedVisible) {
			int outline = alpha(accentColor, 0.9F * alpha);
			context.fill(selX - 1, selY - 1, selX + selW + 1, selY, outline);
			context.fill(selX - 1, selY + selH, selX + selW + 1, selY + selH + 1, outline);
			context.fill(selX - 1, selY, selX, selY + selH, outline);
			context.fill(selX + selW, selY, selX + selW + 1, selY + selH, outline);
			int hs = compact ? 5 : 6;
			int hx = selX + selW - hs;
			int hy = selY + selH - hs;
			GuiTheme.roundedFill(context, hx, hy, hs, hs, 1, alpha(0xFF0C0E12, 0.9F * alpha));
			GuiTheme.roundedFill(context, hx + 1, hy + 1, hs - 2, hs - 2, 1, alpha(accentColor, alpha));
			record(selX, selY, selW, selH, Action.WIDGET_DRAG, selected);
			recordClipped(hx - 3, hy - 3, hs + 6, hs + 6, areaX, areaY, areaX + areaW, areaY + areaH,
					Action.WIDGET_RESIZE, selected);
		}
		context.disableScissor();

		String hint = compact ? "Drag to move | corner: resize" : "Drag to move. Drag the bottom-right corner to resize.";
		hint = WidgetRenderer.trim(tr, hint, centerW - 10);
		context.drawText(tr, hint, centerX + (centerW - tr.getWidth(hint)) / 2, areaY + areaH + (compact ? 2 : 3),
				alpha(C_MUTED, alpha), false);

		String live = liveStatus();
		if (!live.isEmpty()) {
			String shown = WidgetRenderer.trim(tr, live, areaW - 14);
			int chipW = tr.getWidth(shown) + 12;
			int chipH = 15;
			int chipX = areaX + (areaW - chipW) / 2;
			int chipY = areaY + areaH - chipH - 5;
			int tint = statusError ? C_AMBER : accentColor;
			GuiTheme.roundedBox(context, chipX, chipY, chipW, chipH, 5, alpha(0xE6101217, alpha), alpha(tint, 0.7F * alpha));
			context.drawText(tr, shown, chipX + 6, chipY + 3, alpha(statusError ? C_AMBER : C_TEXT, alpha), false);
		}
	}
}
