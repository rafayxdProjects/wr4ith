package com.ghostclient.widgets;

import com.ghostclient.gui.GuiTheme;

/**
 * One independent HUD widget. A widget owns its visibility, normalized position, scale,
 * opacity and background strength, and draws itself from live game data. Widgets never
 * touch modules or the ClickGUI.
 */
public abstract class Widget {
	private final String id;
	private final String name;
	private final String description;
	private final WidgetCategory category;
	private final double defaultX;
	private final double defaultY;
	private final float defaultScale;
	private final boolean defaultEnabled;

	private boolean enabled;
	private double x;
	private double y;
	private float scale;
	private float opacity;
	private float background;

	/** Unscaled content size in pixels, set by {@link #update(WidgetContext)}. */
	protected int width;
	protected int height;
	/** False when the widget has no data to show in the live HUD (for example no target). */
	protected boolean present = true;

	private float appear;

	protected Widget(String id, String name, String description, WidgetCategory category, double defaultX,
			double defaultY, float defaultScale, boolean defaultEnabled) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.defaultScale = defaultScale;
		this.defaultEnabled = defaultEnabled;
		this.enabled = defaultEnabled;
		this.x = defaultX;
		this.y = defaultY;
		this.scale = defaultScale;
		this.opacity = 1.0F;
		this.background = 0.85F;
	}

	public abstract void update(WidgetContext ctx);

	public abstract void draw(WidgetCanvas canvas);

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public WidgetCategory getCategory() {
		return category;
	}

	public double getDefaultX() {
		return defaultX;
	}

	public double getDefaultY() {
		return defaultY;
	}

	public float getDefaultScale() {
		return defaultScale;
	}

	public boolean isDefaultEnabled() {
		return defaultEnabled;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public boolean isPresent() {
		return present;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled != enabled) {
			this.enabled = enabled;
			if (enabled) {
				appear = 0.0F;
			}
		}
	}

	public double getX() {
		return x;
	}

	public void setX(double x) {
		this.x = clamp01(x);
	}

	public double getY() {
		return y;
	}

	public void setY(double y) {
		this.y = clamp01(y);
	}

	public float getScale() {
		return scale;
	}

	public void setScale(float scale) {
		if (Float.isNaN(scale)) {
			return;
		}
		float clamped = Math.max(0.5F, Math.min(2.5F, scale));
		this.scale = Math.round(clamped * 20.0F) / 20.0F;
	}

	public float getOpacity() {
		return opacity;
	}

	public void setOpacity(float opacity) {
		if (Float.isNaN(opacity)) {
			return;
		}
		float clamped = Math.max(0.10F, Math.min(1.0F, opacity));
		this.opacity = Math.round(clamped * 100.0F) / 100.0F;
	}

	public float getBackground() {
		return background;
	}

	public void setBackground(float background) {
		if (Float.isNaN(background)) {
			return;
		}
		float clamped = Math.max(0.0F, Math.min(1.0F, background));
		this.background = Math.round(clamped * 100.0F) / 100.0F;
	}

	public float getAppear() {
		return appear;
	}

	public void updateAppear(float dt, boolean animations) {
		if (!animations) {
			appear = 1.0F;
			return;
		}
		if (appear < 1.0F) {
			appear = GuiTheme.approach(appear, 1.0F, Math.max(0.0F, dt), 9.0F);
			if (appear > 0.995F) {
				appear = 1.0F;
			}
		}
	}

	/** Restores the default state and starts a short fade-in. */
	public void reset() {
		enabled = defaultEnabled;
		x = defaultX;
		y = defaultY;
		scale = defaultScale;
		opacity = 1.0F;
		background = 0.85F;
		appear = 0.0F;
	}

	/** Applies a saved state. */
	public void apply(WidgetConfig.Snapshot snapshot) {
		setEnabled(snapshot.enabled());
		setX(snapshot.x());
		setY(snapshot.y());
		setScale(snapshot.scale());
		setOpacity(snapshot.opacity());
		setBackground(snapshot.background());
	}

	public WidgetConfig.Snapshot snapshot() {
		return new WidgetConfig.Snapshot(enabled, x, y, scale, opacity, background);
	}

	private static double clamp01(double value) {
		if (Double.isNaN(value)) {
			return 0.0;
		}
		return Math.max(0.0, Math.min(1.0, value));
	}
}
