package de.novaclient.config;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.ui.theme.ThemePreset;

/** Look and behaviour of the client itself. Applies to all profiles. */
public final class ClientSettings extends Module {
	public static final ClientSettings INSTANCE = new ClientSettings();

	private final ColorSetting primary = color("primary", "Hauptfarbe", ThemePreset.NOVA.primary(), false);
	private final ColorSetting secondary = color("secondary", "Zweitfarbe", ThemePreset.NOVA.secondary(), false);
	private final ColorSetting background = color("background", "Hintergrundfarbe", ThemePreset.NOVA.background(), false);
	private final NumberSetting opacity = number("opacity", "Deckkraft des Fensters (%)", 94, 60, 100, 1);
	private final NumberSetting cornerRadius = number("corner_radius", "Eckenrundung", 16, 0, 24, 1);
	private final BoolSetting blur = bool("blur", "Spiel im Hintergrund unscharf", true);
	private final ModeSetting layout = mode("layout", "Module zeigen als", "Karten", "Liste");
	private final BoolSetting colorful = bool("colorful", "Bunte Symbole", true);
	private final BoolSetting homePage = bool("home_page", "Mit der Startseite beginnen", true);
	private final NumberSetting menuScale = number("menu_scale", "Menü-Größe (%)", 100, 75, 140, 5);
	private final NumberSetting hudScale = number("hud_scale", "HUD-Größe (%)", 100, 60, 180, 5);
	private final BoolSetting animations = bool("animations", "Animationen", true);
	private final NumberSetting animationSpeed = number("animation_speed", "Animations-Tempo", 1, 0.5, 2, 0.1);
	private final BoolSetting notifications = bool("notifications", "Meldungen im Spiel", true);
	private final BoolSetting menuSounds = bool("menu_sounds", "Töne im Menü", true);
	private final NumberSetting menuVolume = number("menu_volume", "Lautstärke der Töne (%)", 50, 5, 100, 5);
	private final BoolSetting autosave = bool("autosave", "Automatisch speichern", true);

	private ClientSettings() {
		super("client", "Client", Category.SETTINGS, "Aussehen und Verhalten des Clients.");
	}

	public void apply(ThemePreset preset) {
		primary.set(preset.primary());
		secondary.set(preset.secondary());
		background.set(preset.background());
	}

	public void colors(int first, int second) {
		primary.set(first);
		secondary.set(second);
	}

	/** The rows of the two settings boxes in the menu. */
	public Setting<?>[] lookSettings() {
		return new Setting<?>[] {primary, secondary, background, opacity, cornerRadius, blur, colorful};
	}

	public Setting<?>[] behaviourSettings() {
		return new Setting<?>[] {layout, homePage, menuScale, hudScale, animations, animationSpeed, notifications, menuSounds, menuVolume};
	}

	public BoolSetting autosaveSetting() {
		return autosave;
	}

	public boolean asList() {
		return layout.index() == 1;
	}

	public void switchLayout() {
		layout.cycle(1);
	}

	public boolean colorful() {
		return colorful.on();
	}

	public boolean startsAtHome() {
		return homePage.on();
	}

	public int primary() {
		return primary.argb();
	}

	public int secondary() {
		return secondary.argb();
	}

	public int background() {
		return background.argb();
	}

	public float opacity() {
		return opacity.asFloat() / 100;
	}

	public float cornerRadius() {
		return cornerRadius.asFloat();
	}

	public boolean blur() {
		return blur.on();
	}

	public float menuScale() {
		return menuScale.asFloat() / 100;
	}

	public float hudScale() {
		return hudScale.asFloat() / 100;
	}

	public boolean animations() {
		return animations.on();
	}

	public float animationSpeed() {
		return animationSpeed.asFloat();
	}

	public boolean notifications() {
		return notifications.on();
	}

	public boolean menuSounds() {
		return menuSounds.on();
	}

	public float menuVolume() {
		return menuVolume.asFloat() / 100;
	}

	public boolean autosave() {
		return autosave.on();
	}
}
