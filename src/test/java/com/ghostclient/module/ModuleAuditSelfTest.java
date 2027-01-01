package com.ghostclient.module;

import com.ghostclient.combat.HumanRotation;
import com.ghostclient.compat.ModuleDiagnostics;
import com.ghostclient.event.EventBus;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.Setting;
import com.ghostclient.setting.StringSetting;
import java.util.HashSet;
import java.util.Set;

/**
 * Headless module audit for the current build environment. It constructs every registered
 * module, checks ids and settings, toggles each module on and off, and sends a null world
 * change. It does not run a Minecraft client, so it cannot verify in-game behaviour.
 */
public final class ModuleAuditSelfTest {
	private static int passed;

	private ModuleAuditSelfTest() {
	}

	public static void main(String[] args) {
		ModuleManager manager = new ModuleManager(new EventBus());
		manager.registerDefaults();
		check(manager.getModules().size() == 109, "109 modules registered");
		check(manager.getByCategory(Category.COMBAT).size() == 28, "28 COMBAT modules registered");
		check(manager.getByCategory(Category.PLAYER).size() == 12, "12 PLAYER modules registered");
		check(manager.getByCategory(Category.RENDER).size() == 16, "16 RENDER modules registered");
		check(manager.getByCategory(Category.MISC).size() == 10, "10 MISC modules registered");
		check(manager.getByCategory(Category.FUN).size() == 14, "14 FUN modules registered");
		check(manager.getByCategory(Category.MOVEMENT).size() == 12, "12 MOVEMENT modules registered");
		check(manager.getByCategory(Category.BASE_FINDING).size() == 7, "7 BASE_FINDING modules registered");
		check(settingValue(new com.ghostclient.module.combat.KillAuraModule(), "rotation").equals("Human"),
				"Kill Aura defaults to Human rotation");
		check(settingValue(new com.ghostclient.module.combat.TriggerbotModule(), "rotation").equals("Human"),
				"Triggerbot defaults to Human rotation");
		check(HumanRotation.mouseStepDegrees(null) > 0.0F, "human aim mouse step is positive");
		check(manager.getById("auto_gg") != null && manager.getById("auto_gg").getCategory() == Category.COMBAT,
				"Auto GG stays in Combat");
		check(manager.getById("spinbot").getCategory() == Category.FUN, "SpinBot is in FUN");
		Set<String> ids = new HashSet<>();
		for (Module module : manager.getModules()) {
			check(module.getId() != null && !module.getId().isBlank(), "module id present");
			check(ids.add(module.getId()), "unique module id " + module.getId());
			check(module.getName() != null && !module.getName().isBlank(), "module name present");
			check(module.getCategory() != null, "module category present");
			check(module.getCompatStatus() != null, "module compatibility status present: " + module.getId());
			checkSettings(module);
			module.setEnabled(true);
			check(module.isEnabled(), "module enables cleanly: " + module.getId());
			module.onWorldChange(null);
			module.setEnabled(false);
			check(!module.isEnabled(), "module disables cleanly: " + module.getId());
			module.onWorldChange(null);
		}
		failingEnableLeavesModuleOff();
		failingDisableLeavesModuleOff();
		System.out.println("ModuleAuditSelfTest: " + passed + " checks passed.");
	}

	private static Object settingValue(Module module, String id) {
		for (Setting<?> setting : module.getSettings()) {
			if (setting.getId().equals(id)) {
				return setting.getValue();
			}
		}
		return null;
	}

	private static void checkSettings(Module module) {
		Set<String> settingIds = new HashSet<>();
		for (Setting<?> setting : module.getSettings()) {
			check(setting.getId() != null && !setting.getId().isBlank(), "setting id present: " + module.getId());
			check(settingIds.add(setting.getId()), "unique setting id " + module.getId() + "." + setting.getId());
			check(setting.getValue() != null, "setting value present " + module.getId() + "." + setting.getId());
			if (setting instanceof ModeSetting mode) {
				check(mode.getModes().contains(mode.getValue()), "valid mode " + module.getId() + "." + mode.getId());
			} else if (setting instanceof NumberSetting number) {
				check(!number.getValue().isNaN() && !number.getValue().isInfinite(),
						"finite number " + module.getId() + "." + number.getId());
			} else if (setting instanceof BoolSetting || setting instanceof StringSetting) {
				// Boolean and string values are already checked as non-null.
			} else {
				check(false, "known setting type " + setting.getClass().getSimpleName());
			}
		}
	}

	private static void failingEnableLeavesModuleOff() {
		Module module = new Module("audit_enable_fail", "Audit Enable Fail", "test", Category.MISC, 0) {
			@Override
			protected void onEnabled() {
				throw new IllegalStateException("test enable failure");
			}
		};
		int before = ModuleDiagnostics.failureCount();
		module.setEnabled(true);
		check(!module.isEnabled(), "failed enable leaves module off");
		check(ModuleDiagnostics.failureCount() == before + 1, "failed enable recorded in module diagnostics");
	}

	private static void failingDisableLeavesModuleOff() {
		Module module = new Module("audit_disable_fail", "Audit Disable Fail", "test", Category.MISC, 0) {
			@Override
			protected void onDisabled() {
				throw new IllegalStateException("test disable failure");
			}
		};
		int before = ModuleDiagnostics.failureCount();
		module.setEnabled(true);
		check(module.isEnabled(), "test module enables");
		module.setEnabled(false);
		check(!module.isEnabled(), "failed disable still leaves module off");
		check(ModuleDiagnostics.failureCount() == before + 1, "failed disable recorded in module diagnostics");
	}

	private static void check(boolean condition, String name) {
		if (!condition) {
			throw new AssertionError("FAILED: " + name);
		}
		passed++;
	}
}
