package com.ghostclient;

import com.ghostclient.combat.CombatManager;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.config.ClientSettings;
import com.ghostclient.config.ConfigManager;
import com.ghostclient.config.ProfileManager;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.DisconnectEvent;
import com.ghostclient.event.EventBus;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.event.TickEvent;
import com.ghostclient.event.WorldChangeEvent;
import com.ghostclient.friends.FriendManager;
import com.ghostclient.gui.GuiTheme;
import com.ghostclient.hud.HudManager;
import com.ghostclient.keybind.KeybindManager;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.render.RenderMatrices;
import com.ghostclient.widgets.WidgetManager;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;

public final class GhostClient implements ClientModInitializer {
	public static final String MOD_ID = "ghostclient";
	public static final String MOD_NAME = "WR4ITH";
	public static final String MOD_VERSION = "1.7.0";

	private static GhostClient instance;

	private final EventBus eventBus = new EventBus();
	private CombatManager combatManager;
	private ClientSettings clientSettings;
	private HudManager hudManager;
	private WidgetManager widgetManager;
	private FriendManager friendManager;
	private ModuleManager moduleManager;
	private KeybindManager keybindManager;
	private ConfigManager configManager;
	private ProfileManager profileManager;
	private ClientWorld lastWorld;
	private ServerInfo lastServerInfo;

	@Override
	public void onInitializeClient() {
		instance = this;
		CompatMonitor.onSessionStart();
		clientSettings = new ClientSettings();
		hudManager = new HudManager();
		friendManager = new FriendManager();
		// The combat system runs before the modules so every module sees the same target this tick.
		combatManager = new CombatManager();
		eventBus.subscribe(TickEvent.class, combatManager::onTick);
		moduleManager = new ModuleManager(eventBus);
		keybindManager = new KeybindManager(moduleManager);
		configManager = new ConfigManager(moduleManager, keybindManager, clientSettings, friendManager, hudManager);
		profileManager = new ProfileManager(configManager);
		// Modular widget subsystem. It is separate from the ClickGUI and from the old HUD.
		widgetManager = new WidgetManager(this);

		// HUD widgets render after the module overlays.
		eventBus.subscribe(Render2DEvent.class, hudManager::render);
		eventBus.subscribe(Render2DEvent.class, widgetManager::render);
		eventBus.subscribe(TickEvent.class, widgetManager::onTick);
		eventBus.subscribe(AttackEvent.class, widgetManager::onAttack);

		moduleManager.registerDefaults();
		GuiTheme.setTheme(clientSettings.getTheme());
		configManager.load();
		widgetManager.load();
		CompatMonitor.setProfile(clientSettings.getCompatProfile());
		ClientHooks.register(this);
	}

	/**
	 * Called once per client tick from a single Fabric hook.
	 */
	public void onClientTick(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world != lastWorld) {
			lastWorld = world;
			RenderMatrices.invalidate();
			eventBus.post(new WorldChangeEvent(world));
		}

		CompatMonitor.onClientTick(client);
		keybindManager.onTick(client);
		eventBus.post(new TickEvent(client));
	}

	public static GhostClient get() {
		return instance;
	}

	/** Called when a server connection becomes ready. */
	public void onConnectionJoin() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client != null && client.getCurrentServerEntry() != null) {
			lastServerInfo = client.getCurrentServerEntry();
		}
		CompatMonitor.onConnectionJoin();
	}

	/** Called when a server connection closes. */
	public void onConnectionDisconnect() {
		CompatMonitor.onConnectionDisconnect();
		eventBus.post(new DisconnectEvent(MinecraftClient.getInstance()));
	}

	/** Server the client last joined, used by Auto Reconnect. Null on singleplayer. */
	public ServerInfo getLastServerInfo() {
		return lastServerInfo;
	}

	/** Called when the game client is stopping. */
	public void onClientStopping() {
		CompatMonitor.onSessionEnd();
	}

	public EventBus getEventBus() {
		return eventBus;
	}

	public CombatManager getCombatManager() {
		return combatManager;
	}

	public ModuleManager getModuleManager() {
		return moduleManager;
	}

	public KeybindManager getKeybindManager() {
		return keybindManager;
	}

	public ConfigManager getConfigManager() {
		return configManager;
	}

	public ProfileManager getProfileManager() {
		return profileManager;
	}

	public ClientSettings getClientSettings() {
		return clientSettings;
	}

	public HudManager getHudManager() {
		return hudManager;
	}

	public WidgetManager getWidgetManager() {
		return widgetManager;
	}

	public FriendManager getFriendManager() {
		return friendManager;
	}
}
