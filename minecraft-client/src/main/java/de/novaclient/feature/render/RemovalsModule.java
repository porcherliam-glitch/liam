package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;

/** Switches off annoying screen effects. */
public final class RemovalsModule extends Module {
	private final BoolSetting hurtShake = bool("hurt_shake", "Wackeln bei Schaden", true);
	private final BoolSetting fire = bool("fire", "Feuer vor den Augen", true);
	private final BoolSetting water = bool("water", "Wasser-Schleier", true);
	private final BoolSetting pumpkin = bool("pumpkin", "Kürbis-Sicht", true);
	private final BoolSetting frost = bool("frost", "Eis-Rand im Pulverschnee", true);
	private final BoolSetting vignette = bool("vignette", "Dunkler Rand in dunklen Räumen", false);
	private final BoolSetting portal = bool("portal", "Portal-Schleier", true);
	private final BoolSetting nausea = bool("nausea", "Übelkeit (grüner Schleier)", true);
	private final BoolSetting blindness = bool("blindness", "Blindheit und Dunkelheit", false);
	private final BoolSetting spyglass = bool("spyglass", "Schwarzer Rand beim Fernrohr", false);
	private final BoolSetting totem = bool("totem", "Großes Totem vor den Augen", false);
	private final BoolSetting scoreboard = bool("scoreboard", "Punkteliste rechts", false);
	private final BoolSetting bosses = bool("bosses", "Bossbalken", false);

	public RemovalsModule() {
		super("removals", "Removals", Category.RENDER, "Entfernt 13 störende Bildschirm-Effekte, jeden einzeln wählbar.");
	}

	public boolean hurtShake() {
		return isEnabled() && hurtShake.on();
	}

	public boolean fire() {
		return isEnabled() && fire.on();
	}

	public boolean water() {
		return isEnabled() && water.on();
	}

	public boolean pumpkin() {
		return isEnabled() && pumpkin.on();
	}

	public boolean frost() {
		return isEnabled() && frost.on();
	}

	public boolean vignette() {
		return isEnabled() && vignette.on();
	}

	public boolean portal() {
		return isEnabled() && portal.on();
	}

	public boolean nausea() {
		return isEnabled() && nausea.on();
	}

	public boolean blindness() {
		return isEnabled() && blindness.on();
	}

	public boolean spyglass() {
		return isEnabled() && spyglass.on();
	}

	public boolean totem() {
		return isEnabled() && totem.on();
	}

	public boolean scoreboard() {
		return isEnabled() && scoreboard.on();
	}

	public boolean bosses() {
		return isEnabled() && bosses.on();
	}
}
