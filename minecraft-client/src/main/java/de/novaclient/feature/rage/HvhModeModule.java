package de.novaclient.feature.rage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import de.novaclient.Modules;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;

/** One key for the whole fight: switches the chosen modules on together and afterwards back again. */
public final class HvhModeModule extends Module {
	private final Map<BoolSetting, Supplier<Module>> parts = new LinkedHashMap<>();
	private final List<Module> switched = new ArrayList<>();

	public HvhModeModule() {
		super("hvh_mode", "HvH Modus", Category.RAGE, "Eine Taste für alles: schaltet deine gewählten Rage-Modules zusammen an und wieder aus.");
		heading("Angriff");
		part("aura", "Rage Aura (Silent Kill Aura)", true, () -> Modules.RAGE_AURA);
		part("strafe", "Rage Strafe (um den Gegner)", true, () -> Modules.RAGE_STRAFE);
		part("mace", "Mace Aura", false, () -> Modules.MACE_EXPLOIT);
		part("slam", "Auto Stun Slam", true, () -> Modules.STUN_SLAM);
		part("webs", "Web Hit (durch Spinnweben)", true, () -> Modules.WEB_HIT);
		part("tp", "TP Aura", false, () -> Modules.TP_AURA);
		part("crystal", "AutoCrystal", false, () -> Modules.AUTO_CRYSTAL);
		part("anchor", "AutoAnchor", false, () -> Modules.AUTO_ANCHOR);
		part("bow", "Bow Rage", false, () -> Modules.BOW_RAGE);
		heading("Verteidigung");
		part("knockback", "AntiKnockback", true, () -> Modules.ANTI_KNOCKBACK);
		part("totem", "AutoTotem", true, () -> Modules.AUTO_TOTEM);
		part("armor", "AutoArmor", true, () -> Modules.AUTO_ARMOR);
		part("apples", "AutoGap", true, () -> Modules.AUTO_GAP);
		part("pots", "AutoPot", false, () -> Modules.AUTO_POT);
		part("surround", "Surround", false, () -> Modules.SURROUND);
		part("fall", "NoFall", true, () -> Modules.NO_FALL);
		heading("Täuschen und Tempo");
		part("anti_aim", "Anti-Aim", true, () -> Modules.SPIN_BOT);
		part("lag", "Fake Lag", false, () -> Modules.FAKE_LAG);
		part("backtrack", "Backtrack", false, () -> Modules.BACKTRACK);
		part("slow", "NoSlowdown", true, () -> Modules.NO_SLOW);
		part("speed", "Speed", false, () -> Modules.SPEED);
		part("shift", "Tick Shift", false, () -> Modules.TICK_SHIFT);
	}

	private void part(String id, String title, boolean on, Supplier<Module> module) {
		parts.put(bool(id, title, on), module);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		switched.clear();
		parts.forEach((setting, module) -> {
			if (setting.on() && !module.get().isEnabled()) {
				module.get().setEnabled(true);
				switched.add(module.get());
			}
		});
	}

	@Override
	protected void onDisable(Minecraft client) {
		// What was on before stays on.
		switched.forEach(module -> module.setEnabled(false));
		switched.clear();
	}
}
