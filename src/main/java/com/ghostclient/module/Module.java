package com.ghostclient.module;

import com.ghostclient.GhostClient;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.ChatMessageEvent;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.notify.Notifier;
import com.ghostclient.setting.Setting;
import com.ghostclient.sound.SoundManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

public abstract class Module {
	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final Keybind keybind;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	private boolean expanded;

	protected Module(String id, String name, String description, Category category, int defaultKey) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.keybind = new Keybind(defaultKey);
	}

	protected <T extends Setting<?>> T addSetting(T setting) {
		settings.add(setting);
		return setting;
	}

	/** Called on the client thread once per tick while enabled. */
	public void onTick(MinecraftClient client) {
	}

	/** Called on the render thread once per frame while enabled. */
	public void onRender2D(Render2DEvent event) {
	}

	/** Called for every module when the world changes, even while disabled. */
	public void onWorldChange(ClientWorld world) {
	}

	/** Called when the local player attacks an entity (manual click or combat module). */
	public void onAttack(AttackEvent event) {
	}

	/** Called for every chat message added to the chat HUD. */
	public void onChatMessage(ChatMessageEvent event) {
	}

	protected void onEnabled() {
	}

	protected void onDisabled() {
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public Keybind getKeybind() {
		return keybind;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		if (enabled) {
			// Combat modules must never run conflicting actions at the same time.
			GhostClient ghost = GhostClient.get();
			if (ghost != null && ghost.getCombatManager() != null) {
				ghost.getCombatManager().disableConflicts(this);
			}
		}
		this.enabled = enabled;
		if (enabled) {
			onEnabled();
		} else {
			onDisabled();
		}
	}

	public void toggle() {
		boolean nowEnabled = !enabled;
		setEnabled(nowEnabled);
		// Notify and play sounds only on direct user toggles (GUI or keybind), never on config load.
		if (nowEnabled) {
			Notifier.on(this);
		} else {
			Notifier.off(this);
		}
		SoundManager.playToggle(nowEnabled);
	}

	/** Restores every setting on this module to its default value. */
	public void resetSettings() {
		for (Setting<?> setting : settings) {
			setting.reset();
		}
	}

	/** GUI-only state: whether the settings panel is open. */
	public boolean isExpanded() {
		return expanded;
	}

	public void setExpanded(boolean expanded) {
		this.expanded = expanded;
	}
}
