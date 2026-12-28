package com.ghostclient.hud;

/**
 * One movable HUD widget. Position is normalized: 0 is the left/top edge and 1 is the
 * right/bottom edge of the usable area after subtracting the widget size.
 */
public final class HudWidget {
	public enum Kind {
		FPS("fps", "FPS", 0.015, 0.02),
		COORDINATES("coords", "Coordinates", 0.015, 0.095),
		SPEED("speed", "Speed", 0.015, 0.17),
		DIRECTION("direction", "Direction", 0.015, 0.245);

		private final String id;
		private final String displayName;
		private final double defaultX;
		private final double defaultY;

		Kind(String id, String displayName, double defaultX, double defaultY) {
			this.id = id;
			this.displayName = displayName;
			this.defaultX = defaultX;
			this.defaultY = defaultY;
		}

		public String getId() {
			return id;
		}

		public String getDisplayName() {
			return displayName;
		}

		public double getDefaultX() {
			return defaultX;
		}

		public double getDefaultY() {
			return defaultY;
		}
	}

	private final Kind kind;
	private boolean enabled = true;
	private double x;
	private double y;

	public HudWidget(Kind kind) {
		this.kind = kind;
		this.x = kind.getDefaultX();
		this.y = kind.getDefaultY();
	}

	public Kind getKind() {
		return kind;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public double getX() {
		return x;
	}

	public double getY() {
		return y;
	}

	public void setX(double x) {
		this.x = clamp(x);
	}

	public void setY(double y) {
		this.y = clamp(y);
	}

	public void reset() {
		enabled = true;
		x = kind.getDefaultX();
		y = kind.getDefaultY();
	}

	private static double clamp(double value) {
		if (Double.isNaN(value)) {
			return 0.0;
		}
		return Math.max(0.0, Math.min(1.0, value));
	}
}
