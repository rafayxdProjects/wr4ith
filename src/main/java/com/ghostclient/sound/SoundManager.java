package com.ghostclient.sound;

import com.ghostclient.GhostClient;
import com.ghostclient.config.ClientSettings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Synthesizes short toggle sounds in memory and plays them on a daemon thread.
 * No audio files are shipped. If no audio device exists, the failure is logged in debug
 * mode and the toggle still completes normally.
 */
public final class SoundManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Sound");
	private static final float SAMPLE_RATE = 44100.0F;
	private static final ExecutorService PLAYER = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "WR4ITH-ToggleSounds");
		thread.setDaemon(true);
		return thread;
	});

	private SoundManager() {
	}

	public static void playToggle(boolean enabled) {
		GhostClient ghost = GhostClient.get();
		if (ghost == null) {
			return;
		}
		ClientSettings settings = ghost.getClientSettings();
		if (settings == null || !settings.isSoundsEnabled()) {
			return;
		}
		double volume = settings.getSoundVolume() / 100.0;
		if (volume <= 0.001) {
			return;
		}
		submit(settings.getSoundPreset(), enabled, volume);
	}

	/**
	 * Plays a hit sound chosen by a module. Uses the same synthesized presets as toggle sounds.
	 * This is independent of the toggle sound switch, but still plays on the audio thread.
	 */
	public static void playHit(String preset, double volumePercent) {
		double volume = Math.max(0.0, Math.min(100.0, volumePercent)) / 100.0;
		if (volume <= 0.001) {
			return;
		}
		submit(preset, true, volume);
	}

	private static void submit(String preset, boolean enabled, double volume) {
		PLAYER.submit(() -> {
			try {
				playNow(preset, enabled, (float) (volume * 0.45));
			} catch (Exception e) {
				LOGGER.debug("Sound could not play: {}", e.getMessage());
			}
		});
	}

	private static void playNow(String preset, boolean enabled, float volume) throws Exception {
		float[] samples;
		switch (preset == null ? "" : preset) {
			case "Click" -> samples = renderClick(enabled);
			case "Pop" -> samples = renderPop(enabled);
			default -> samples = renderChime(enabled);
		}

		byte[] bytes = new byte[samples.length * 2];
		for (int i = 0; i < samples.length; i++) {
			int value = (int) (Math.max(-1.0F, Math.min(1.0F, samples[i] * volume)) * 32767.0F);
			bytes[i * 2] = (byte) (value & 0xFF);
			bytes[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
		}

		AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
		DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
		try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
			line.open(format);
			line.start();
			line.write(bytes, 0, bytes.length);
			line.drain();
		}
	}

	/** Two soft sine notes: up when enabling, down when disabling. */
	private static float[] renderChime(boolean enabled) {
		double[] first = enabled ? new double[]{659.25, 0.105} : new double[]{880.0, 0.085};
		double[] second = enabled ? new double[]{987.77, 0.14} : new double[]{659.25, 0.14};
		int total = (int) (SAMPLE_RATE * (first[1] + second[1] + 0.015));
		float[] out = new float[total];
		addNote(out, 0, first[0], first[1], 0.75F, 0.22F, 0);
		addNote(out, (int) (SAMPLE_RATE * (first[1] + 0.012)), second[0], second[1], 0.8F, 0.18F, 1);
		return out;
	}

	/** Very short bright tick with a low body. */
	private static float[] renderClick(boolean enabled) {
		double[] notes = enabled ? new double[]{1250.0, 1640.0} : new double[]{980.0, 720.0};
		int total = (int) (SAMPLE_RATE * 0.075);
		float[] out = new float[total];
		addNote(out, 0, notes[0], 0.055, 0.55F, 42.0F, 1);
		addNote(out, 0, notes[1], 0.045, 0.35F, 60.0F, 0);
		return out;
	}

	/** Rounded pitch sweep. */
	private static float[] renderPop(boolean enabled) {
		float duration = 0.09F;
		int total = (int) (SAMPLE_RATE * duration);
		float[] out = new float[total];
		double from = enabled ? 520.0 : 420.0;
		double to = enabled ? 190.0 : 760.0;
		double phase = 0.0;
		for (int i = 0; i < total; i++) {
			float t = (float) i / total;
			double frequency = from + (to - from) * t;
			phase += 2.0 * Math.PI * frequency / SAMPLE_RATE;
			float envelope = (float) Math.min(1.0, i / (SAMPLE_RATE * 0.004)) * (float) Math.pow(1.0 - t, 1.4);
			out[i] += (float) (Math.sin(phase) + 0.3 * Math.sin(phase * 2.0)) * envelope * 0.6F;
		}
		return out;
	}

	private static void addNote(float[] out, int offset, double frequency, double durationSeconds, float amplitude,
			float decay, int harmonics) {
		int length = (int) (SAMPLE_RATE * durationSeconds);
		int end = Math.min(out.length, offset + length);
		for (int i = offset; i < end; i++) {
			int local = i - offset;
			double t = (double) local / SAMPLE_RATE;
			double progress = (double) local / length;
			double attack = Math.min(1.0, local / (SAMPLE_RATE * 0.004));
			double envelope = attack * Math.exp(-decay * progress * 7.0) * (1.0 - progress * 0.35);
			double phase = 2.0 * Math.PI * frequency * t;
			double wave = Math.sin(phase);
			if (harmonics > 0) {
				wave += 0.25 * Math.sin(phase * 2.0) + 0.10 * Math.sin(phase * 3.0);
			}
			out[i] += (float) (wave * envelope * amplitude);
		}
	}
}
