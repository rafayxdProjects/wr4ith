package com.ghostclient.module;

import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.compat.ModuleDiagnostics;
import com.ghostclient.event.AttackEvent;
import com.ghostclient.event.ChatMessageEvent;
import com.ghostclient.event.DisconnectEvent;
import com.ghostclient.event.EventBus;
import com.ghostclient.event.Render2DEvent;
import com.ghostclient.event.TickEvent;
import com.ghostclient.event.WorldChangeEvent;
import com.ghostclient.module.anarchy.BurrowEspModule;
import com.ghostclient.module.anarchy.ElytraUtilitiesModule;
import com.ghostclient.module.anarchy.EntityAlertsModule;
import com.ghostclient.module.anarchy.InventoryUtilitiesModule;
import com.ghostclient.module.anarchy.PortalEspModule;
import com.ghostclient.module.anarchy.TrajectoryModule;
import com.ghostclient.module.anarchy.WorldInformationModule;
import com.ghostclient.module.base.CaveFinderModule;
import com.ghostclient.module.base.ChunkFinderModule;
import com.ghostclient.module.base.ChunkVisualizerModule;
import com.ghostclient.module.base.ExplorationMapModule;
import com.ghostclient.module.base.GeodeFinderModule;
import com.ghostclient.module.base.StructureFinderModule;
import com.ghostclient.module.base.TerrainAnalyzerModule;
import com.ghostclient.module.combat.AimAssistModule;
import com.ghostclient.module.combat.AntiSurroundModule;
import com.ghostclient.module.combat.AutoAnchorModule;
import com.ghostclient.module.combat.AutoArmorModule;
import com.ghostclient.module.combat.AutoCrystalModule;
import com.ghostclient.module.combat.AutoGgModule;
import com.ghostclient.module.combat.AutoShieldModule;
import com.ghostclient.module.combat.AutoSwingModule;
import com.ghostclient.module.combat.AutoTotemModule;
import com.ghostclient.module.combat.AutoTrapModule;
import com.ghostclient.module.combat.BedAuraModule;
import com.ghostclient.module.combat.BurrowModule;
import com.ghostclient.module.combat.CombatNotificationsModule;
import com.ghostclient.module.combat.CombatStatisticsModule;
import com.ghostclient.module.combat.CombatSuiteModule;
import com.ghostclient.module.combat.CombatTargetHudModule;
import com.ghostclient.module.combat.CombatTargetingModule;
import com.ghostclient.module.combat.CriticalsModule;
import com.ghostclient.module.combat.HitSoundModule;
import com.ghostclient.module.combat.KillAuraModule;
import com.ghostclient.module.combat.SelfTrapModule;
import com.ghostclient.module.combat.SurroundModule;
import com.ghostclient.module.combat.TotemCounterModule;
import com.ghostclient.module.combat.AutoWeaponModule;
import com.ghostclient.module.combat.HitSelectModule;
import com.ghostclient.module.combat.HoleFillerModule;
import com.ghostclient.module.combat.OffhandModule;
import com.ghostclient.module.combat.ReachModule;
import com.ghostclient.module.combat.TriggerbotModule;
import com.ghostclient.module.combat.VelocityModule;
import com.ghostclient.module.fun.AuraParticlesModule;
import com.ghostclient.module.fun.DerpModule;
import com.ghostclient.module.fun.ConfettiModule;
import com.ghostclient.module.fun.CustomCapeModule;
import com.ghostclient.module.fun.DeathEffectModule;
import com.ghostclient.module.fun.FakePlayerModule;
import com.ghostclient.module.fun.FakeLagVisualModule;
import com.ghostclient.module.fun.FakeThunderModule;
import com.ghostclient.module.fun.FireworkShowModule;
import com.ghostclient.module.fun.FlightTrailModule;
import com.ghostclient.module.fun.HitEffectsModule;
import com.ghostclient.module.fun.KillEffectsModule;
import com.ghostclient.module.fun.MobDanceModule;
import com.ghostclient.module.fun.SpinBotModule;
import com.ghostclient.module.misc.AntiAfkModule;
import com.ghostclient.module.misc.AutoDisconnectModule;
import com.ghostclient.module.misc.BetterChatModule;
import com.ghostclient.module.misc.ChatSpammerModule;
import com.ghostclient.module.misc.ChatSuffixModule;
import com.ghostclient.module.misc.ChatTimestampModule;
import com.ghostclient.module.misc.NameProtectModule;
import com.ghostclient.module.misc.PacketLoggerModule;
import com.ghostclient.module.misc.ServerInfoModule;
import com.ghostclient.module.misc.WorldTimeModule;
import com.ghostclient.module.movement.AirJumpModule;
import com.ghostclient.module.movement.ElytraFlyModule;
import com.ghostclient.module.movement.FlyModule;
import com.ghostclient.module.movement.HighJumpModule;
import com.ghostclient.module.movement.JesusModule;
import com.ghostclient.module.movement.LongJumpModule;
import com.ghostclient.module.movement.NoSlowModule;
import com.ghostclient.module.movement.SafeWalkModule;
import com.ghostclient.module.movement.SpeedModule;
import com.ghostclient.module.movement.SpiderModule;
import com.ghostclient.module.movement.SprintModule;
import com.ghostclient.module.movement.StepModule;
import com.ghostclient.module.player.AntiHungerModule;
import com.ghostclient.module.player.AutoEatModule;
import com.ghostclient.module.player.AutoFishModule;
import com.ghostclient.module.player.AutoReconnectModule;
import com.ghostclient.module.player.AutoRespawnModule;
import com.ghostclient.module.player.AutoToolModule;
import com.ghostclient.module.player.FastPlaceModule;
import com.ghostclient.module.player.FastUseModule;
import com.ghostclient.module.player.InventoryCleanerModule;
import com.ghostclient.module.player.InventorySortModule;
import com.ghostclient.module.player.InventoryTweaksModule;
import com.ghostclient.module.player.NoFallModule;
import com.ghostclient.module.render.AnchorEspModule;
import com.ghostclient.module.render.DurabilityWarningModule;
import com.ghostclient.module.render.BlockEspModule;
import com.ghostclient.module.render.BreadcrumbsModule;
import com.ghostclient.module.render.ChamsModule;
import com.ghostclient.module.render.CrystalEspModule;
import com.ghostclient.module.render.EntityEspModule;
import com.ghostclient.module.render.FullbrightModule;
import com.ghostclient.module.render.HoleEspModule;
import com.ghostclient.module.render.ItemEspModule;
import com.ghostclient.module.render.LogoutSpotsModule;
import com.ghostclient.module.render.NametagsModule;
import com.ghostclient.module.render.PlayerEspModule;
import com.ghostclient.module.render.ProjectileEspModule;
import com.ghostclient.module.render.SpawnerEspModule;
import com.ghostclient.module.render.StorageEspModule;
import com.ghostclient.module.render.TracersModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.world.ClientWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModuleManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/Modules");

	private final EventBus eventBus;
	private final List<Module> modules = new ArrayList<>();

	public ModuleManager(EventBus eventBus) {
		this.eventBus = eventBus;
		// Single subscription per event. Modules never register their own hooks.
		eventBus.subscribe(TickEvent.class, this::dispatchTick);
		eventBus.subscribe(Render2DEvent.class, this::dispatchRender);
		eventBus.subscribe(WorldChangeEvent.class, this::dispatchWorldChange);
		eventBus.subscribe(AttackEvent.class, this::dispatchAttack);
		eventBus.subscribe(ChatMessageEvent.class, this::dispatchChatMessage);
		eventBus.subscribe(DisconnectEvent.class, this::dispatchDisconnect);
	}

	public void registerDefaults() {
		// Combat
		register(new TriggerbotModule());
		register(new AutoSwingModule());
		register(new KillAuraModule());
		register(new AutoGgModule());
		register(new HitSoundModule());
		register(new AutoArmorModule());
		register(new CombatNotificationsModule());
		register(new CombatStatisticsModule());
		register(new AutoCrystalModule());
		register(new AutoAnchorModule());
		register(new BedAuraModule());
		register(new SelfTrapModule());
		register(new AutoTrapModule());
		register(new BurrowModule());
		register(new AntiSurroundModule());
		register(new TotemCounterModule());
		register(new CombatTargetingModule());
		register(new CombatTargetHudModule());
		register(new AimAssistModule());
		register(new HoleFillerModule());
		register(new HitSelectModule());
		register(new AutoWeaponModule());
		register(new OffhandModule());
		register(new CriticalsModule());
		register(new AutoShieldModule());
		register(new ReachModule());
		register(new VelocityModule());
		// Registered last so a config load lets it read the saved states of the other modules.
		register(new CombatSuiteModule());
		// Anarchy
		register(new AutoTotemModule());
		register(new ElytraUtilitiesModule());
		register(new HoleEspModule());
		register(new BurrowEspModule());
		register(new SurroundModule());
		register(new TrajectoryModule());
		register(new EntityAlertsModule());
		register(new PortalEspModule());
		register(new InventoryUtilitiesModule());
		register(new WorldInformationModule());
		// Player
		register(new NoFallModule());
		register(new AutoRespawnModule());
		register(new AutoReconnectModule());
		register(new AutoToolModule());
		register(new InventorySortModule());
		register(new AutoEatModule());
		register(new InventoryCleanerModule());
		register(new InventoryTweaksModule());
		register(new AntiHungerModule());
		register(new FastUseModule());
		register(new FastPlaceModule());
		register(new AutoFishModule());
		// Movement
		register(new SprintModule());
		register(new StepModule());
		register(new SafeWalkModule());
		register(new HighJumpModule());
		register(new AirJumpModule());
		register(new SpeedModule());
		register(new SpiderModule());
		register(new ElytraFlyModule());
		register(new FlyModule());
		register(new LongJumpModule());
		register(new NoSlowModule());
		register(new JesusModule());
		// Render
		register(new StorageEspModule());
		register(new EntityEspModule());
		register(new PlayerEspModule());
		register(new CrystalEspModule());
		register(new AnchorEspModule());
		register(new ItemEspModule());
		register(new ProjectileEspModule());
		register(new SpawnerEspModule());
		register(new BlockEspModule());
		register(new DurabilityWarningModule());
		register(new TracersModule());
		register(new NametagsModule());
		register(new BreadcrumbsModule());
		register(new LogoutSpotsModule());
		register(new ChamsModule());
		register(new FullbrightModule());
		// Misc
		register(new ChatSpammerModule());
		register(new ServerInfoModule());
		register(new AntiAfkModule());
		register(new ChatSuffixModule());
		register(new ChatTimestampModule());
		register(new NameProtectModule());
		register(new AutoDisconnectModule());
		register(new BetterChatModule());
		register(new PacketLoggerModule());
		register(new WorldTimeModule());
		// Fun
		register(new SpinBotModule());
		register(new MobDanceModule());
		register(new FakeThunderModule());
		register(new FireworkShowModule());
		register(new ConfettiModule());
		register(new FakeLagVisualModule());
		register(new AuraParticlesModule());
		register(new DeathEffectModule());
		register(new HitEffectsModule());
		register(new KillEffectsModule());
		register(new FlightTrailModule());
		register(new DerpModule());
		register(new FakePlayerModule());
		register(new CustomCapeModule());
		// Base Finding
		register(new GeodeFinderModule());
		register(new StructureFinderModule());
		register(new ChunkVisualizerModule());
		register(new ExplorationMapModule());
		register(new ChunkFinderModule());
		register(new CaveFinderModule());
		register(new TerrainAnalyzerModule());
	}

	public <T extends Module> T register(T module) {
		modules.add(module);
		return module;
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public Module getById(String id) {
		for (Module module : modules) {
			if (module.getId().equals(id)) {
				return module;
			}
		}
		return null;
	}

	public List<Module> getByCategory(Category category) {
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			if (module.getCategory() == category) {
				result.add(module);
			}
		}
		return result;
	}

	/**
	 * Instant module search. Every word in the query must appear in the name, id,
	 * description or category. Name matches are listed first.
	 */
	public List<Module> search(String query) {
		String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		if (normalized.isEmpty()) {
			return getModules();
		}
		String[] tokens = normalized.split("\\s+");
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			String haystack = (module.getName() + " " + module.getId() + " " + module.getDescription()
					+ " " + module.getCategory().getDisplayName()).toLowerCase(Locale.ROOT);
			boolean matches = true;
			for (String token : tokens) {
				if (!haystack.contains(token)) {
					matches = false;
					break;
				}
			}
			if (matches) {
				result.add(module);
			}
		}
		String first = tokens[0];
		result.sort(Comparator
				.comparingInt((Module module) -> {
					String name = module.getName().toLowerCase(Locale.ROOT);
					if (name.startsWith(first)) {
						return 0;
					}
					return name.contains(first) ? 1 : 2;
				})
				.thenComparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
		return result;
	}

	private void dispatchTick(TickEvent event) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				try {
					// Compatibility actions are attributed to the module that is ticking.
					CompatMonitor.enterModule(module);
					module.onTick(event.client());
				} catch (RuntimeException e) {
					fail(module, "tick", e);
				} finally {
					CompatMonitor.exitModule();
				}
			}
		}
	}

	private void dispatchRender(Render2DEvent event) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				try {
					module.onRender2D(event);
				} catch (RuntimeException e) {
					fail(module, "render", e);
				}
			}
		}
	}

	private void dispatchWorldChange(WorldChangeEvent event) {
		ClientWorld world = event.world();
		for (Module module : modules) {
			try {
				module.onWorldChange(world);
			} catch (RuntimeException e) {
				fail(module, "world change", e);
			}
		}
	}

	private void dispatchAttack(AttackEvent event) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				try {
					module.onAttack(event);
				} catch (RuntimeException e) {
					fail(module, "attack", e);
				}
			}
		}
	}

	private void dispatchChatMessage(ChatMessageEvent event) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				try {
					module.onChatMessage(event);
				} catch (RuntimeException e) {
					fail(module, "chat", e);
				}
			}
		}
	}

	private void dispatchDisconnect(DisconnectEvent event) {
		for (Module module : modules) {
			if (module.isEnabled()) {
				try {
					module.onDisconnect(event);
				} catch (RuntimeException e) {
					fail(module, "disconnect", e);
				}
			}
		}
	}

	private void fail(Module module, String phase, RuntimeException e) {
		ModuleDiagnostics.recordFailure(module, phase, e);
		LOGGER.error("Module '{}' failed during {} and was disabled.", module.getName(), phase, e);
		try {
			module.setEnabled(false);
		} catch (RuntimeException ignored) {
			// Already disabled or cleanup failed; the module stays off.
		}
	}
}
