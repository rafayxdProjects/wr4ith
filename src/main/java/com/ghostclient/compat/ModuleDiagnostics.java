package com.ghostclient.compat;

import com.ghostclient.module.Module;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Session diagnostics for module stability. The manager records every module failure
 * here before the module is disabled. No data leaves the game; the GUI reads it only.
 *
 * This is a stability helper for future testing. It does not claim compatibility with
 * any anti-cheat system.
 */
public final class ModuleDiagnostics {
	/** One recorded failure. */
	public record Entry(String moduleId, String moduleName, String phase, String error, long timeMillis, int count) {
	}

	private static final Map<String, Entry> FAILURES = new LinkedHashMap<>();
	private static int totalFailures;

	private ModuleDiagnostics() {
	}

	public static synchronized void recordFailure(Module module, String phase, Throwable error) {
		totalFailures++;
		String id = module == null ? "unknown" : module.getId();
		String name = module == null ? "Unknown" : module.getName();
		String message = describe(error);
		Entry previous = FAILURES.get(id);
		int count = previous == null ? 1 : previous.count() + 1;
		FAILURES.remove(id);
		FAILURES.put(id, new Entry(id, name, phase == null ? "unknown" : phase, message, System.currentTimeMillis(), count));
	}

	public static synchronized List<Entry> entries() {
		List<Entry> list = new ArrayList<>(FAILURES.values());
		Collections.reverse(list);
		return list;
	}

	public static synchronized int failureCount() {
		return totalFailures;
	}

	public static synchronized void clear() {
		FAILURES.clear();
		totalFailures = 0;
	}

	private static String describe(Throwable error) {
		if (error == null) {
			return "Unknown error";
		}
		String message = error.getMessage();
		if (message == null || message.isBlank()) {
			return error.getClass().getSimpleName();
		}
		return error.getClass().getSimpleName() + ": " + message;
	}
}
