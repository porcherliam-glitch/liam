package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Your own figure shines when you see it from outside. The ESP draws it. */
public final class SelfVisualsModule extends Module {
	private final ModeSetting paint = mode("paint", "Farbe", "Feste Farbe", "Regenbogen", "Zeigt dein Leben", "Farbverlauf vom Theme", "Pulsiert");
	private final BoolSetting pet = bool("pet", "Auch dein Reittier", false);
	private final ThemedColor color = themedColor();

	public SelfVisualsModule() {
		super("self_visuals", "SelfVisuals", Category.COSMETICS, "Deine eigene Figur leuchtet, wenn du sie von außen siehst, im Muster vom ESP und in deiner Farbe.");
	}

	public boolean shows(Entity entity) {
		Minecraft client = Minecraft.getInstance();
		return isEnabled() && !client.options.getCameraType().isFirstPerson() && (entity == client.player || pet.on() && client.player != null && entity == client.player.getVehicle());
	}

	public int color() {
		float time = AnimationManager.time();
		LocalPlayer player = Minecraft.getInstance().player;
		return switch (paint.index()) {
			case 1 -> Colors.fromHsv(time * 0.18F % 1, 0.75F, 1, 1);
			case 2 -> {
				float share = player == null ? 1 : Mth.clamp(player.getHealth() / Math.max(1, player.getMaxHealth()), 0, 1);
				yield share > 0.5F ? Colors.mix(0xFFFFC857, 0xFF4BE08A, share * 2 - 1) : Colors.mix(0xFFFF4D5E, 0xFFFFC857, share * 2);
			}
			case 3 -> ThemeManager.accentWave(time * 1.5F);
			case 4 -> Colors.mix(color.argb(), 0xFFFFFFFF, 0.25F + 0.25F * Mth.sin(time * 4));
			default -> color.argb();
		};
	}
}
