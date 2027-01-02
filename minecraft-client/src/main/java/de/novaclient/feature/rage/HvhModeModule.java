package de.novaclient.feature.rage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** One key for the whole fight: switches the chosen modules on together and afterwards back again. */
public final class HvhModeModule extends Module implements ScreenOverlay {
	private final Map<BoolSetting, Supplier<Module>> parts = new LinkedHashMap<>();
	private static final List<Set<String>> PRESETS = List.of(Set.of(), Set.of("aura", "strafe", "webs", "knockback", "totem", "armor", "apples", "fall", "anti_aim", "slow"),
			Set.of("crystal", "anchor", "knockback", "totem", "armor", "apples", "fall", "slow", "webs"), Set.of("mace", "slam", "knockback", "totem", "armor", "fall", "webs"),
			Set.of("knockback", "totem", "armor", "apples", "pots", "fall", "surround", "slow"));
	private final ModeSetting preset;
	private final BoolSetting show;
	private final List<Module> switched = new ArrayList<>();

	public HvhModeModule() {
		super("hvh_mode", "HvH Modus", Category.RAGE, "Eine Taste für alles: schaltet deine gewählten Rage-Module zusammen an und wieder aus, mit vier fertigen Vorlagen.");
		String[] own = {"Eigene Auswahl", "Schwert-Duell", "Kristall-PvP", "Streitkolben aus der Luft", "Nur verteidigen"};
		preset = mode("preset", "Vorlage", own);
		show = bool("show", "Anzeige unten am Fadenkreuz", true);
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
		BoolSetting setting = bool(id, title, on);
		setting.showIf(() -> preset.index() == 0);
		parts.put(setting, module);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		switched.clear();
		parts.forEach((setting, module) -> {
			if ((preset.index() == 0 ? setting.on() : PRESETS.get(preset.index()).contains(setting.id())) && !module.get().isEnabled()) {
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

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!show.on() || switched.isEmpty()) {
			return;
		}
		long on = switched.stream().filter(Module::isEnabled).count();
		LivingEntity target = Combat.target();
		String text = target == null ? on + " Module bereit" : target.getName().getString() + "  ·  " + Math.round(target.getHealth()) + " Leben";
		int color = target == null ? ThemeManager.primary() : ThemeManager.ERROR;
		Marks.gauge(canvas, width, height, target == null ? 1 : target.getHealth() / Math.max(1, target.getMaxHealth()), "swords", text, color);
	}
}
