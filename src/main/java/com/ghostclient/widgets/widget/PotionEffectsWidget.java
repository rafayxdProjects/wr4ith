package com.ghostclient.widgets.widget;

import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;

/** Active potion effects with amplifier and remaining time. Hidden when no effect is active. */
public final class PotionEffectsWidget extends Widget {
	private static final int MAX_ROWS = 4;
	private static final int MAX_NAME_WIDTH = 92;
	private static final Comparator<StatusEffectInstance> BY_DURATION =
			Comparator.comparingInt(StatusEffectInstance::getDuration).reversed();
	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

	private final String[] labels = new String[MAX_ROWS];
	private final String[] values = new String[MAX_ROWS];
	private final int[] labelColors = new int[MAX_ROWS];
	private final List<StatusEffectInstance> scratch = new ArrayList<>();
	private int rows;

	public PotionEffectsWidget() {
		super("potion_effects", "Potion Effects", "Shows active potion effects and their time left.",
				WidgetCategory.PLAYER, 0.012, 0.809, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		rows = 0;
		ClientPlayerEntity player = ctx.player();
		scratch.clear();
		if (player != null) {
			scratch.addAll(player.getStatusEffects());
		}
		if (scratch.isEmpty()) {
			if (!ctx.isPreview()) {
				present = false;
				width = 0;
				height = 0;
				return;
			}
			labels[0] = "No effects";
			values[0] = "";
			labelColors[0] = WidgetRenderer.TEXT_MUTED;
			rows = 1;
		} else {
			if (scratch.size() > 1) {
				scratch.sort(BY_DURATION);
			}
			int shown = Math.min(3, scratch.size());
			for (int i = 0; i < shown; i++) {
				StatusEffectInstance effect = scratch.get(i);
				String name = effect.getEffectType().value().getName().getString();
				int level = effect.getAmplifier() + 1;
				if (level > 1) {
					name += " " + (level < ROMAN.length ? ROMAN[level] : String.valueOf(level));
				}
				labels[rows] = WidgetRenderer.trim(tr, name, MAX_NAME_WIDTH);
				values[rows] = effect.isInfinite() ? "**:**" : WidgetRenderer.formatDuration(effect.getDuration());
				labelColors[rows] = WidgetRenderer.TEXT;
				rows++;
			}
			int extra = scratch.size() - shown;
			if (extra > 0 && rows < MAX_ROWS) {
				labels[rows] = "+" + extra + " more";
				values[rows] = "";
				labelColors[rows] = WidgetRenderer.TEXT_MUTED;
				rows++;
			}
		}
		int contentWidth = 0;
		for (int i = 0; i < rows; i++) {
			int rowWidth = tr.getWidth(labels[i]);
			if (!values[i].isEmpty()) {
				rowWidth += 8 + tr.getWidth(values[i]);
			}
			contentWidth = Math.max(contentWidth, rowWidth);
		}
		width = WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT + Math.max(64, contentWidth);
		height = WidgetRenderer.PAD_Y + rows * 10 + 3;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 6, true);
		for (int i = 0; i < rows; i++) {
			int y = WidgetRenderer.PAD_Y + i * 10;
			canvas.text(labels[i], WidgetRenderer.PAD_LEFT, y, labelColors[i]);
			if (!values[i].isEmpty()) {
				canvas.text(values[i], width - WidgetRenderer.PAD_RIGHT - canvas.width(values[i]), y,
						WidgetRenderer.TEXT_DIM);
			}
		}
	}
}
