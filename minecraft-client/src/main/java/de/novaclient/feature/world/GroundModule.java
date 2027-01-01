package de.novaclient.feature.world;

import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;

/** Changes the look of the ground: puddles that mirror the world, snow, a neon grid or another color. */
public final class GroundModule extends Module {
	public enum Kind {
		SNOW("snow_ground", "Snow Ground", "Schnee auf allem, was unter freiem Himmel liegt.", 65),
		WET("wet_ground", "Wet Ground", "Nasser Boden mit Pfützen, die Himmel und Blöcke spiegeln.", 60),
		DARK("dark_ground", "Dark Ground", "Dunkle Blöcke mit leuchtendem Neon-Raster.", 60),
		COLOR("world_color", "WorldColor", "Färbt die ganze Welt in deiner Farbe.", 75);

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
	private final NumberSetting amount;
	private final NumberSetting gloss;
	private final BoolSetting outside;
	private final ThemedColor color;

	public GroundModule(Kind kind) {
		super(kind.id, kind.title, Category.WORLD, kind.description);
		this.kind = kind;
		amount = number("amount", kind == Kind.COLOR ? "Stärke (%)" : "Menge (%)", kind.amount, 10, 100, 5);
		gloss = kind == Kind.WET ? number("gloss", "Spiegelung (%)", 90, 0, 100, 5) : null;
		outside = kind == Kind.WET || kind == Kind.SNOW ? bool("outside", "Nur unter freiem Himmel", true) : null;
		color = kind == Kind.DARK || kind == Kind.COLOR ? themedColor() : null;
	}

	public void draw() {
		GroundPainter.ground(kind.ordinal(), amount.asFloat() / 100, gloss == null ? 0 : gloss.asFloat() / 100, outside != null && outside.on(), color == null ? 0xFFFFFFFF : color.argb(),
				SkyColors.horizon(), SkyColors.top());
	}
}
