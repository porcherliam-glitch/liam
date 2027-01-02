package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Silhouettes;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Your own hand and the item in it, drawn as a glowing silhouette. */
public final class HandGlowModule extends Module {
	private final ModeSetting style = mode("style", "Muster", Silhouettes.STYLES);
	private final ModeSetting paint = mode("paint", "Farbe", "Feste Farbe", "Regenbogen", "Pulsiert", "Zeigt dein Leben", "Farbverlauf vom Theme");
	private final NumberSetting edge = number("edge", "Rand", 2, 0, 6, 0.5);
	private final NumberSetting light = number("light", "Leuchten (%)", 100, 0, 200, 10);
	private final NumberSetting fill = number("fill", "Füllung (%)", 55, 0, 100, 5);
	private final ThemedColor color = themedColor();

	public HandGlowModule() {
		super("hand_glow", "Hand Chams", Category.COSMETICS, "Deine Hand und dein Item leuchten in zehn Mustern, auch als Regenbogen oder in der Farbe deines Lebens.");
	}

	private int tint() {
		float time = AnimationManager.time();
		return switch (paint.index()) {
			case 1 -> Colors.fromHsv(time * 0.18F % 1, 0.75F, 1, 1);
			case 2 -> Colors.mix(color.argb(), 0xFFFFFFFF, 0.25F + 0.25F * Mth.sin(time * 4));
			case 3 -> {
				LocalPlayer player = Minecraft.getInstance().player;
				float share = player == null ? 1 : Mth.clamp(player.getHealth() / Math.max(1, player.getMaxHealth()), 0, 1);
				yield share > 0.5F ? Colors.mix(0xFFFFC857, 0xFF4BE08A, share * 2 - 1) : Colors.mix(0xFFFF4D5E, 0xFFFFC857, share * 2);
			}
			case 4 -> ThemeManager.accentWave(time * 1.5F);
			default -> color.argb();
		};
	}

	public void draw() {
		Silhouettes.drawHand(tint(), style.index(), edge, light, fill);
	}
}
