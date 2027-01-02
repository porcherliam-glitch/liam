package de.novaclient.feature.render;

import java.util.List;

import de.novaclient.fx.ScreenLook;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.ui.render.Colors;

/** Changes the finished picture: light, colors, contrast and everything that makes a film look like a film. */
public final class PictureModule extends Module {
	private final ModeSetting look = mode("look", "Look", "Eigene Werte", "Kino", "Kräftig", "Traum", "Kalt", "Schwarz-Weiß", "Blockbuster", "Anime", "Neon-Nacht", "Goldene Stunde", "Retro-Film", "Comic", "Horror", "Winter",
			"Kirschblüte");
	private final NumberSetting bloom = number("bloom", "Leuchten (%)", 45, 0, 150, 5);
	private final NumberSetting saturation = number("saturation", "Farbkraft (%)", 120, 0, 200, 5);
	private final NumberSetting contrast = number("contrast", "Kontrast (%)", 106, 70, 140, 2);
	private final NumberSetting vignette = number("vignette", "Dunkle Ränder (%)", 25, 0, 100, 5);
	private final NumberSetting warmth = number("warmth", "Wärme", 0, -10, 10, 1);
	private final NumberSetting tintAmount = number("tint_amount", "Einfärben (%)", 0, 0, 80, 5);
	private final ThemedColor tint = themedColor();
	private final NumberSetting power;
	private final NumberSetting sharpen;
	private final NumberSetting grain;
	private final NumberSetting fringe;
	private final NumberSetting bars;

	public PictureModule() {
		super("picture", "Shader Look", Category.RENDER, "14 fertige Looks fürs ganze Bild: Kino, Anime, Neon, Comic, Retro und mehr, dazu Schärfe und Kino-Balken.");
		for (Setting<?> setting : List.of(bloom, saturation, contrast, vignette, warmth, tintAmount, tint.followsTheme(), tint.own())) {
			setting.showIf(() -> look.index() == 0);
		}
		heading("Für jeden Look");
		power = number("power", "Wie stark der Look wirkt (%)", 100, 20, 100, 5);
		sharpen = number("sharpen", "Schärfe (%)", 35, 0, 150, 5);
		grain = number("grain", "Filmkorn (%)", 0, 0, 100, 5);
		fringe = number("fringe", "Farbsäume am Rand (%)", 0, 0, 100, 5);
		bars = number("bars", "Kino-Balken (%)", 0, 0, 16, 1);
		power.showIf(() -> look.index() > 0);
	}

	/** Mixes a value with the one that changes nothing. */
	private float near(float value, float neutral) {
		return neutral + (value - neutral) * power.asFloat() / 100;
	}

	private ScreenLook.Grade look(float light, float threshold, float colors, float hard, float edge, float warm, int shadows, int lights, float fade, float moreGrain, float moreFringe, float steps) {
		float share = power.asFloat() / 100;
		return new ScreenLook.Grade(near(light, 0), threshold, near(colors, 1), near(hard, 1), near(edge, 0), near(warm, 0), 0xFFFFFFFF, 0, sharpen.asFloat() / 100, grain.asFloat() / 100 + moreGrain * share,
				fringe.asFloat() / 50 + moreFringe * share, bars.asFloat() / 100, Colors.fade(shadows, share), Colors.fade(lights, share), fade * share, share > 0.3F ? steps : 0);
	}

	public void draw() {
		ScreenLook.grade(switch (look.index()) {
			case 1 -> look(0.45F, 0.62F, 0.92F, 1.12F, 0.45F, 0.35F, 0x301C3A52, 0x28FFD9A0, 0, 0.10F, 0.3F, 0);
			case 2 -> look(0.50F, 0.60F, 1.45F, 1.08F, 0.15F, 0.10F, 0, 0, 0, 0, 0, 0);
			case 3 -> look(1.05F, 0.42F, 1.12F, 0.94F, 0.20F, 0.25F, 0x30805AA8, 0x30FFC8E8, 0.03F, 0, 0, 0);
			case 4 -> look(0.40F, 0.62F, 0.88F, 1.08F, 0.35F, -0.90F, 0x402A4A7A, 0, 0, 0, 0, 0);
			case 5 -> look(0.35F, 0.65F, 0, 1.16F, 0.45F, 0, 0, 0, 0, 0.25F, 0, 0);
			case 6 -> look(0.45F, 0.60F, 1.12F, 1.14F, 0.35F, 0.10F, 0x80106070, 0x70FFA050, 0, 0.05F, 0.3F, 0);
			case 7 -> look(0.95F, 0.46F, 1.55F, 1.06F, 0.06F, 0.12F, 0x705878E8, 0x50FFE0C8, 0.03F, 0, 0, 0);
			case 8 -> look(1.20F, 0.38F, 1.40F, 1.16F, 0.45F, -0.20F, 0x80401080, 0x5820D8FF, 0, 0, 1.2F, 0);
			case 9 -> look(0.85F, 0.48F, 1.18F, 1.02F, 0.30F, 0.95F, 0x40905038, 0x70FFC060, 0.02F, 0, 0, 0);
			case 10 -> look(0.30F, 0.60F, 0.72F, 0.92F, 0.55F, 0.70F, 0x50405068, 0x50FFE0A8, 0.07F, 0.65F, 1.4F, 0);
			case 11 -> look(0.10F, 0.70F, 1.35F, 1.06F, 0, 0, 0, 0, 0, 0, 0, 7);
			case 12 -> look(0.15F, 0.70F, 0.45F, 1.18F, 0.85F, -0.25F, 0x60203028, 0x28B0C8A8, 0, 0.45F, 0.6F, 0);
			case 13 -> look(1.10F, 0.46F, 0.80F, 1.00F, 0.08F, -0.70F, 0x7058809C, 0x60C8E8FF, 0.06F, 0, 0, 0);
			case 14 -> look(1.10F, 0.42F, 1.22F, 0.98F, 0.18F, 0.20F, 0x98B84C90, 0x90FFA0CC, 0.04F, 0, 0, 0);
			default -> new ScreenLook.Grade(bloom.asFloat() / 100, 0.60F, saturation.asFloat() / 100, contrast.asFloat() / 100, vignette.asFloat() / 100, warmth.asFloat() / 10, tint.argb(), tintAmount.asFloat() / 100,
					sharpen.asFloat() / 100, grain.asFloat() / 100, fringe.asFloat() / 50, bars.asFloat() / 100, 0, 0, 0, 0);
		});
	}
}
