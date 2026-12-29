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
 * Standalone Widget Editor. It is opened by its own keybind (default F7) and never
 * touches the ClickGUI. Left: widget library. Center: live HUD preview. Right: selected
 * widget settings, appearance settings and layout presets. Every change saves at once.
 */
public final class WidgetEditorScreen extends WidgetEditorRightPanel {
	public WidgetEditorScreen(WidgetManager manager) {
		super(manager);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (!hitsEnabled) {
			return true;
		}
		if (captureKey) {
			captureKey = false;
			return true;
		}
		if (click.button() != 0) {
			return true;
		}
		dragWidget = null;
		resizeWidget = null;
		dragSlider = null;
		presetFocused = false;
		double mouseX = click.x();
		double mouseY = click.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit hit = hits.get(i);
			if (hit.contains(mouseX, mouseY)) {
				handleHit(hit, mouseX, mouseY);
				return true;
			}
		}
		return true;
	}

	private void handleHit(Hit hit, double mouseX, double mouseY) {
		switch (hit.action()) {
			case DONE -> close();
			case SELECT_WIDGET -> {
				selected = (Widget) hit.data();
				presetFocused = false;
			}
			case TOGGLE_WIDGET -> {
				Widget widget = (Widget) hit.data();
				widget.setEnabled(!widget.isEnabled());
				manager.markDirty();
			}
			case WIDGET_DRAG -> {
				Widget widget = (Widget) hit.data();
				selected = widget;
				dragWidget = widget;
				double virtualX = (mouseX - areaX) / areaScale;
				double virtualY = (mouseY - areaY) / areaScale;
				double scaledW = widget.getWidth() * widget.getScale();
				double scaledH = widget.getHeight() * widget.getScale();
				dragOffsetX = virtualX - widget.getX() * Math.max(0.0, VW - scaledW);
				dragOffsetY = virtualY - widget.getY() * Math.max(0.0, VH - scaledH);
			}
			case WIDGET_RESIZE -> {
				Widget widget = (Widget) hit.data();
				selected = widget;
				resizeWidget = widget;
			}
			case SLIDER -> {
				SliderRef ref = (SliderRef) hit.data();
				selected = ref.widget();
				dragSlider = ref;
				dragSliderX1 = hit.x();
				dragSliderW = hit.w();
				applySlider(ref, (mouseX - hit.x()) / Math.max(1.0, hit.w()));
			}
			case RESET_WIDGET -> {
				if (selected != null) {
					selected.reset();
					manager.markDirty();
					status("Widget reset to defaults.", false);
				}
			}
			case RESET_ALL -> {
				for (Widget widget : manager.getWidgets()) {
					widget.reset();
				}
				manager.markDirty();
				status("All widgets reset to defaults.", false);
			}
			case STYLE_PREV -> {
				manager.getConfig().setStyle(manager.getConfig().getStyle().next(-1));
				manager.markDirty();
			}
			case STYLE_NEXT -> {
				manager.getConfig().setStyle(manager.getConfig().getStyle().next(1));
				manager.markDirty();
			}
			case ACCENT -> {
				manager.getConfig().setAccentIndex((Integer) hit.data());
				manager.markDirty();
			}
			case TOGGLE_SNAP -> {
				manager.getConfig().setSnapToGrid(!manager.getConfig().isSnapToGrid());
				manager.markDirty();
			}
			case TOGGLE_ANIM -> {
				manager.getConfig().setAnimations(!manager.getConfig().isAnimations());
				manager.markDirty();
			}
			case KEY_CAPTURE -> {
				captureKey = true;
				presetFocused = false;
				status("Press a key for the Widget Editor. Backspace resets to F7.", false);
			}
			case PRESET_PREV -> cyclePreset(-1);
			case PRESET_NEXT -> cyclePreset(1);
			case PRESET_APPLY -> {
				String name = currentPresetName();
				if (name != null && manager.applyPreset(name)) {
					status("Applied preset: " + name, false);
				} else {
					status("Could not apply the preset.", true);
				}
			}
			case PRESET_SAVE -> savePresetFromInput();
			case PRESET_DELETE -> {
				String name = currentPresetName();
				if (name == null) {
					status("No preset selected.", true);
				} else if (manager.isBuiltinPreset(name)) {
					status("Built-in presets cannot be deleted.", true);
				} else if (manager.deleteUserPreset(name)) {
					if (presetIndex > 0) {
						presetIndex--;
					}
					status("Deleted preset: " + name, false);
				} else {
					status("Could not delete the preset.", true);
				}
			}
			case PRESET_FOCUS -> {
				presetFocused = true;
				captureKey = false;
			}
			default -> {
			}
		}
	}

	private void cyclePreset(int direction) {
		List<String> names = manager.getPresetNames();
		if (names.isEmpty()) {
			return;
		}
		presetIndex = Math.floorMod(presetIndex + direction, names.size());
	}

	private String currentPresetName() {
		List<String> names = manager.getPresetNames();
		if (names.isEmpty()) {
			return null;
		}
		presetIndex = Math.max(0, Math.min(names.size() - 1, presetIndex));
		return names.get(presetIndex);
	}

	private void savePresetFromInput() {
		String name = sanitizePresetName(presetNameInput);
		if (name.isEmpty()) {
			status("Enter a preset name first.", true);
			return;
		}
		if (manager.isBuiltinPreset(name)) {
			status("That name is reserved for a built-in preset.", true);
			return;
		}
		boolean existed = manager.getPreset(name) != null;
		if (manager.saveUserPreset(name)) {
			presetNameInput = name;
			presetFocused = false;
			List<String> names = manager.getPresetNames();
			presetIndex = Math.max(0, names.indexOf(name));
			status((existed ? "Updated" : "Saved") + " preset: " + name, false);
		} else {
			status("Could not save the preset.", true);
		}
	}

	private static String sanitizePresetName(String raw) {
		if (raw == null) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < raw.length() && builder.length() < 20; i++) {
			char c = raw.charAt(i);
			if (Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-') {
				builder.append(c);
			}
		}
		return builder.toString().trim();
	}

	@Override
	public boolean mouseReleased(Click click) {
		boolean wasDragging = dragWidget != null || resizeWidget != null || dragSlider != null;
		dragWidget = null;
		resizeWidget = null;
		dragSlider = null;
		if (wasDragging) {
			manager.markDirty();
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseDragged(Click click, double offsetX, double offsetY) {
		if (!hitsEnabled) {
			return true;
		}
		double mouseX = click.x();
		double mouseY = click.y();
		if (dragWidget != null && areaScale > 0.0F) {
			double virtualX = (mouseX - areaX) / areaScale - dragOffsetX;
			double virtualY = (mouseY - areaY) / areaScale - dragOffsetY;
			double scaledW = dragWidget.getWidth() * dragWidget.getScale();
			double scaledH = dragWidget.getHeight() * dragWidget.getScale();
			double maxX = Math.max(0.0, VW - scaledW);
			double maxY = Math.max(0.0, VH - scaledH);
			if (manager.getConfig().isSnapToGrid()) {
				virtualX = Math.round(virtualX / GRID) * GRID;
				virtualY = Math.round(virtualY / GRID) * GRID;
			}
			virtualX = Math.max(0.0, Math.min(maxX, virtualX));
			virtualY = Math.max(0.0, Math.min(maxY, virtualY));
			dragWidget.setX(maxX <= 0.001 ? 0.0 : virtualX / maxX);
			dragWidget.setY(maxY <= 0.001 ? 0.0 : virtualY / maxY);
			manager.markDirty();
			return true;
		}
		if (resizeWidget != null && areaScale > 0.0F) {
			double baseW = resizeWidget.getWidth();
			if (baseW > 0.0) {
				double oldScaledW = baseW * resizeWidget.getScale();
				double oldMaxX = Math.max(0.0, VW - oldScaledW);
				double anchorX = resizeWidget.getX() * oldMaxX;
				double virtualX = (mouseX - areaX) / areaScale;
				float newScale = (float) ((virtualX - anchorX) / baseW);
				resizeWidget.setScale(newScale);
				double newMaxX = Math.max(0.0, VW - baseW * resizeWidget.getScale());
				resizeWidget.setX(newMaxX <= 0.001 ? 0.0 : anchorX / newMaxX);
				manager.markDirty();
			}
			return true;
		}
		if (dragSlider != null && dragSliderW > 0.0) {
			applySlider(dragSlider, (mouseX - dragSliderX1) / dragSliderW);
			return true;
		}
		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (!hitsEnabled) {
			return true;
		}
		if (inside(mouseX, mouseY, sideX, sideY, sideW, sideH)) {
			sideScroll = Math.max(0.0, Math.min(sideMax, sideScroll - verticalAmount * 18.0));
			return true;
		}
		if (inside(mouseX, mouseY, rightX, rightY, rightW, rightH)) {
			double maxScroll = Math.max(0.0, rightContentHeight - rightH);
			rightScroll = Math.max(0.0, Math.min(maxScroll, rightScroll - verticalAmount * 20.0));
			return true;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		if (captureKey) {
			if (input.isEscape() || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
				manager.setEditorKey(WidgetConfig.DEFAULT_EDITOR_KEY);
			} else if (key > 0) {
				manager.setEditorKey(key);
			}
			captureKey = false;
			status("Editor key: " + manager.getEditorKey().getName(), false);
			return true;
		}
		if (presetFocused) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				savePresetFromInput();
				return true;
			}
			if (input.isEscape()) {
				presetFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				presetNameInput = dropLast(presetNameInput);
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				presetNameInput = "";
				return true;
			}
			return true;
		}
		if (input.isEscape()) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (captureKey) {
			return true;
		}
		if (presetFocused && input.isValidChar()) {
			int codepoint = input.codepoint();
			if (!Character.isISOControl(codepoint) && codepoint != 167) {
				String addition = new String(Character.toChars(codepoint));
				if (presetNameInput.length() + addition.length() <= 20
						&& (Character.isLetterOrDigit(codepoint) || codepoint == ' ' || codepoint == '_' || codepoint == '-')) {
					presetNameInput += addition;
				}
			}
			return true;
		}
		return super.charTyped(input);
	}
}
