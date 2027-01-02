package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;

/** Minecraft's own windows, buttons, bars and texts in the style of the client. */
public final class GuiThemeModule extends Module {
	private final BoolSetting windows;
	private final BoolSetting containers;
	private final BoolSetting tooltips;
	private final BoolSetting title;
	private final BoolSetting pause;
	private final BoolSetting hotbar;
	private final BoolSetting players;
	private final BoolSetting death;
	private final BoolSetting loading;
	private final ModeSetting bars;
	private final BoolSetting toasts;
	private final BoolSetting font;
	private final NumberSetting opacity;
	private final NumberSetting corners;
	private final BoolSetting blur;
	private final BoolSetting light;
	private final BoolSetting pop;
	private final ThemedColor color;

	public GuiThemeModule() {
		super("gui_theme", "Nova GUI", Category.MISC, "Alle Fenster von Minecraft im Look des Clients: Knöpfe, Inventar, Hotbar, Herzen, Haupt- und Pausenmenü.");
		heading("Fenster");
		windows = bool("windows", "Knöpfe, Regler und Textfelder", true);
		containers = bool("containers", "Inventar, Kisten und Werkbänke", true);
		tooltips = bool("tooltips", "Item-Infos mit Rand in Farbe der Seltenheit", true);
		title = bool("title", "Eigenes Hauptmenü mit deiner Figur", true);
		pause = bool("pause", "Eigenes Pausenmenü", true);
		death = bool("death", "Eigener Bildschirm nach dem Tod", true);
		loading = bool("loading", "Ladebildschirm in deinen Farben", true);
		heading("Im Spiel");
		players = bool("players", "Spielerliste (Tab) mit Köpfen und Ping", true);
		hotbar = bool("hotbar", "Hotbar und Erfahrungsleiste", true);
		bars = mode("bars", "Leben und Hunger", "Runde Herzen", "Balken", "Original");
		toasts = bool("toasts", "Meldungen und Bossbalken", true);
		font = bool("font", "Moderne Schrift überall", true);
		heading("Aussehen");
		opacity = number("opacity", "Deckkraft der Fenster (%)", 88, 40, 100, 1);
		corners = number("corners", "Runde Ecken", 6, 0, 12, 1);
		blur = bool("blur", "Spiel hinter Fenstern unscharf", true);
		light = bool("light", "Licht folgt der Maus", true);
		pop = bool("pop", "Fenster weich öffnen", true);
		color = themedColor();
		defaults(true, NO_KEY);
	}

	public boolean windows() {
		return isEnabled() && windows.on();
	}

	public boolean containers() {
		return isEnabled() && containers.on();
	}

	public boolean tooltips() {
		return isEnabled() && tooltips.on();
	}

	public boolean title() {
		return isEnabled() && title.on();
	}

	public boolean pause() {
		return isEnabled() && pause.on();
	}

	public boolean players() {
		return isEnabled() && players.on();
	}

	public boolean loading() {
		return isEnabled() && loading.on();
	}

	public boolean death() {
		return isEnabled() && death.on();
	}

	public boolean hotbar() {
		return isEnabled() && hotbar.on();
	}

	public boolean hearts() {
		return isEnabled() && bars.index() == 0;
	}

	public boolean bars() {
		return isEnabled() && bars.index() == 1;
	}

	public boolean toasts() {
		return isEnabled() && toasts.on();
	}

	public boolean font() {
		return isEnabled() && font.on();
	}

	public boolean blur() {
		return isEnabled() && blur.on();
	}

	public boolean light() {
		return light.on();
	}

	public boolean pop() {
		return isEnabled() && pop.on() && AnimationManager.enabled();
	}

	public float opacity() {
		return opacity.asFloat() / 100;
	}

	public float corners() {
		return corners.asFloat();
	}

	/** Two colors for gradients. */
	public int accent(float offset) {
		return color.followsTheme().on() ? ThemeManager.accent(offset) : Colors.mix(color.own().argb(), 0xFFFFFFFF, offset * 0.25F);
	}
}
