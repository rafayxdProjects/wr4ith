package com.ghostclient.widgets.widget;

import com.ghostclient.GhostClient;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetCategory;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;

/** Lists modules that have a bound key. */
public final class KeybindHudWidget extends Widget {
	private static final int MAX_LINES = 4;
	private static final int MAX_WIDTH = 164;

	private final List<String> scratch = new ArrayList<>();
	private final String[] lines = new String[MAX_LINES];
	private int lineCount;
	private boolean empty;

	public KeybindHudWidget() {
		super("keybind_hud", "Keybind HUD", "Shows the keybinds of your modules.",
				WidgetCategory.SYSTEM, 0.988, 0.86, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		scratch.clear();
		GhostClient ghost = GhostClient.get();
		ModuleManager modules = ghost == null ? null : ghost.getModuleManager();
		if (modules != null) {
			for (Module module : modules.getModules()) {
				if (module.getKeybind().isBound()) {
					scratch.add(module.getName() + "  " + module.getKeybind().getName());
				}
			}
		}
		empty = scratch.isEmpty();
		lineCount = 0;
		if (empty) {
			if (ctx.isPreview()) {
				lines[0] = "No keybinds";
				lineCount = 1;
			} else {
				present = false;
				width = 0;
				height = 0;
				return;
			}
		} else {
			int limit = Math.min(MAX_LINES, scratch.size());
			for (int i = 0; i < limit; i++) {
				String text = scratch.get(i);
				if (i == limit - 1 && scratch.size() > MAX_LINES) {
					text = text + ", ...";
				}
				lines[lineCount++] = WidgetRenderer.trim(tr, text, MAX_WIDTH);
			}
		}
		int contentWidth = 0;
		for (int i = 0; i < lineCount; i++) {
			contentWidth = Math.max(contentWidth, tr.getWidth(lines[i]));
		}
		width = Math.max(72, contentWidth) + WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		height = WidgetRenderer.PAD_Y + lineCount * 10 + 3;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 5, true);
		for (int i = 0; i < lineCount; i++) {
			canvas.text(lines[i], WidgetRenderer.PAD_LEFT, WidgetRenderer.PAD_Y + i * 10,
					empty ? WidgetRenderer.TEXT_MUTED : (i == 0 ? WidgetRenderer.TEXT : WidgetRenderer.TEXT_DIM));
		}
	}
}
