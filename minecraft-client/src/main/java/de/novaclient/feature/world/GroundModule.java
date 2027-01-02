package de.novaclient.feature.world;

import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.theme.ThemeManager;

/** Changes the look of the ground: puddles that mirror the world, snow, a neon grid or another world. */
public final class GroundModule extends Module {
	public enum Kind {
		SNOW("snow_ground", "Snow Ground", "Schnee auf allem, was unter freiem Himmel liegt, mit Glitzern und spiegelndem Eis.", 65),
		WET("wet_ground", "Wet Ground", "Nasser Boden mit Pfützen, die Himmel und Blöcke spiegeln, und Ringen von Regentropfen.", 60),
		DARK("dark_ground", "Dark Ground", "Dunkle Blöcke mit leuchtendem Neon-Raster und Lichtwellen, die von dir weglaufen.", 60),
		COLOR("world_color", "WorldColor", "Verwandelt die Welt: Herbst, Kirschblüten-Land, Mars, Unterwelt, Neon-Linien, Hologramm oder deine Farbe.", 75);

		private final String id;
		private final String title;
		private final String description;
		private final int amount;

		Kind(String id, String title, String description, int amount) {
			this.id = id;
			this.title = title;
			this.description = description;
			this.amount = amount;
		}
	}

	private final Kind kind;
	private final ModeSetting look;
	private final NumberSetting amount;
	private final NumberSetting gloss;
	private final BoolSetting outside;
	private final NumberSetting glitter;
	private final NumberSetting ice;
	private final NumberSetting drops;
	private final BoolSetting darker;
	private final NumberSetting size;
	private final NumberSetting waves;
	private final BoolSetting two;
	private final ThemedColor color;

	public GroundModule(Kind kind) {
		super(kind.id, kind.title, Category.WORLD, kind.description);
		this.kind = kind;
		look = kind == Kind.COLOR ? mode("look", "Welt", "In deiner Farbe", "Herbst", "Kirschblüten-Land", "Mars", "Unterwelt", "Neon-Linien", "Hologramm", "Grau, nur Rot bleibt") : null;
		amount = number("amount", kind == Kind.COLOR ? "Stärke (%)" : "Menge (%)", kind.amount, 10, 100, 5);
		gloss = kind == Kind.WET ? number("gloss", "Spiegelung (%)", 90, 0, 100, 5) : null;
		outside = kind == Kind.WET || kind == Kind.SNOW ? bool("outside", "Nur unter freiem Himmel", true) : null;
		glitter = kind == Kind.SNOW ? number("glitter", "Glitzern (%)", 100, 0, 200, 10) : null;
		ice = kind == Kind.SNOW ? number("ice", "Spiegelndes Eis (%)", 60, 0, 100, 5) : null;
		drops = kind == Kind.WET ? number("drops", "Ringe von Regentropfen (%)", 100, 0, 250, 10) : null;
		darker = kind == Kind.WET ? bool("darker", "Nasse Blöcke sind dunkler", true) : null;
		size = kind == Kind.DARK ? number("size", "Größe der Felder (Blöcke)", 1, 0.5, 4, 0.5) : null;
		waves = kind == Kind.DARK ? number("waves", "Lichtwellen von dir aus (%)", 100, 0, 200, 10) : null;
		two = kind == Kind.DARK ? bool("two", "In der Ferne zweite Farbe", true) : null;
		color = kind == Kind.DARK || kind == Kind.COLOR ? themedColor() : null;
		if (kind == Kind.COLOR) {
			color.followsTheme().showIf(() -> look.index() == 0 || look.index() == 5 || look.index() == 6);
			color.own().showIf(() -> look.index() == 0 || look.index() == 5 || look.index() == 6);
		}
	}

	public void draw() {
		float one = switch (kind) {
			case SNOW -> glitter.asFloat() / 100;
			case WET -> drops.asFloat() / 100;
			case DARK -> size.asFloat();
			case COLOR -> look.index();
		};
		float second = switch (kind) {
			case SNOW -> ice.asFloat() / 100;
			case WET -> darker.on() ? 1 : 0;
			case DARK -> waves.asFloat() / 100;
			case COLOR -> 0;
		};
		GroundPainter.ground(kind.ordinal(), amount.asFloat() / 100, gloss == null ? 0 : gloss.asFloat() / 100, outside != null && outside.on(), color == null ? 0xFFFFFFFF : color.argb(), ThemeManager.secondary(),
				SkyColors.horizon(), SkyColors.top(), one, second, two != null && two.on() ? 1 : 0);
	}
}
