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

/** Names of enabled modules, wrapped to at most two compact lines. */
public final class ActiveModulesWidget extends Widget {
	private static final int MAX_WIDTH = 164;

	private final List<String> scratch = new ArrayList<>();
	private String firstLine = "";
	private String secondLine = "";
	private boolean empty = true;

	public ActiveModulesWidget() {
		super("active_modules", "Active Modules", "Lists the modules that are currently enabled.",
				WidgetCategory.SYSTEM, 0.988, 0.2535, 1.0F, true);
	}

	@Override
	public void update(WidgetContext ctx) {
		TextRenderer tr = ctx.textRenderer();
		scratch.clear();
		GhostClient ghost = GhostClient.get();
		ModuleManager modules = ghost == null ? null : ghost.getModuleManager();
		if (modules != null) {
			for (Module module : modules.getModules()) {
				if (module.isEnabled()) {
					scratch.add(module.getName());
				}
			}
		}
		empty = scratch.isEmpty();
		firstLine = "";
		secondLine = "";
		if (empty) {
			firstLine = "No active modules";
		} else {
			boolean overflow = false;
			for (String name : scratch) {
				String candidate = firstLine.isEmpty() ? name : firstLine + ", " + name;
				if (tr.getWidth(candidate) <= MAX_WIDTH) {
					firstLine = candidate;
					continue;
				}
				String lower = secondLine.isEmpty() ? name : secondLine + ", " + name;
				if (tr.getWidth(lower) <= MAX_WIDTH) {
					secondLine = lower;
				} else {
					overflow = true;
					break;
				}
			}
			if (overflow) {
				if (!secondLine.isEmpty()) {
					secondLine = WidgetRenderer.trim(tr, secondLine + ", ...", MAX_WIDTH);
				} else {
					firstLine = WidgetRenderer.trim(tr, firstLine + ", ...", MAX_WIDTH);
				}
			}
		}
		int contentWidth = Math.max(tr.getWidth(firstLine), tr.getWidth(secondLine));
		int lines = secondLine.isEmpty() ? 1 : 2;
		width = Math.max(76, contentWidth) + WidgetRenderer.PAD_LEFT + WidgetRenderer.PAD_RIGHT;
		height = WidgetRenderer.PAD_Y + lines * 10 + 3;
		present = true;
	}

	@Override
	public void draw(WidgetCanvas canvas) {
		canvas.panel(width, height, 5, true);
		int y = WidgetRenderer.PAD_Y;
		int color = empty ? WidgetRenderer.TEXT_MUTED : WidgetRenderer.TEXT;
		canvas.text(firstLine, WidgetRenderer.PAD_LEFT, y, color);
		if (!secondLine.isEmpty()) {
			canvas.text(secondLine, WidgetRenderer.PAD_LEFT, y + 10, WidgetRenderer.TEXT_DIM);
		}
	}
}
