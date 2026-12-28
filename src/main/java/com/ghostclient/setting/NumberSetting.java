package com.ghostclient.setting;

import java.util.Locale;

public final class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;

	public NumberSetting(String id, String name, double defaultValue, double min, double max, double step) {
		super(id, name, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	@Override
	public void set(Double newValue) {
		if (newValue == null || newValue.isNaN()) {
			return;
		}
		double clamped = Math.max(min, Math.min(max, newValue));
		double snapped = Math.round((clamped - min) / step) * step + min;
		snapped = Math.max(min, Math.min(max, snapped));
		// Strip floating point noise so saved values stay clean.
		super.set(Math.round(snapped * 10000.0) / 10000.0);
	}

	public float getFraction() {
		return (float) ((getValue() - min) / (max - min));
	}

	public void setFromFraction(double fraction) {
		double clamped = Math.max(0.0, Math.min(1.0, fraction));
		set(min + (max - min) * clamped);
	}

	@Override
	public String displayValue() {
		double value = getValue();
		if (step >= 1.0) {
			return String.valueOf((int) Math.round(value));
		}
		if (step >= 0.1) {
			return String.format(Locale.ROOT, "%.1f", value);
		}
		return String.format(Locale.ROOT, "%.2f", value);
	}
}
