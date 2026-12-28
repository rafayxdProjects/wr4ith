package com.ghostclient.friends;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Case-insensitive list of player names marked as friends. Used by Player ESP filtering.
 */
public final class FriendManager {
	private static final int MAX_NAME_LENGTH = 16;
	private final Map<String, String> friends = new LinkedHashMap<>();

	public boolean add(String name) {
		String cleaned = clean(name);
		if (cleaned.isEmpty()) {
			return false;
		}
		String key = cleaned.toLowerCase(Locale.ROOT);
		if (friends.containsKey(key)) {
			return false;
		}
		friends.put(key, cleaned);
		return true;
	}

	public boolean remove(String name) {
		String cleaned = clean(name);
		if (cleaned.isEmpty()) {
			return false;
		}
		return friends.remove(cleaned.toLowerCase(Locale.ROOT)) != null;
	}

	public boolean isFriend(String name) {
		if (name == null) {
			return false;
		}
		return friends.containsKey(name.trim().toLowerCase(Locale.ROOT));
	}

	public List<String> getFriends() {
		return new ArrayList<>(friends.values());
	}

	public void clear() {
		friends.clear();
	}

	/** Keeps letters, digits and underscores, matching normal player names. */
	public static String clean(String name) {
		if (name == null) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < name.length() && builder.length() < MAX_NAME_LENGTH; i++) {
			char c = name.charAt(i);
			if (Character.isLetterOrDigit(c) || c == '_') {
				builder.append(c);
			}
		}
		return builder.toString();
	}
}
