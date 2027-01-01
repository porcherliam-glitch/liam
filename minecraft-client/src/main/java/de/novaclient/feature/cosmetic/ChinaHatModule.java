package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Something to wear on the head. */
public final class ChinaHatModule extends Module implements WorldEffect {
	private static final Model3d[] MODELS = {Model3d.STRAW_HAT, Model3d.CROWN, Model3d.HALO, Model3d.HORNS, Model3d.CAT_EARS, Model3d.WIZARD_HAT};
	/** Half the width of the head in blocks; the models are built for a head of size 1. */
	private static final float HEAD = 0.25F;
	private static final float TOP = 0.47F;

	private final ModeSetting type = mode("type", "Hut", "Strohhut", "Krone", "Heiligenschein", "Hörner", "Katzenohren", "Zauberhut");
	private final NumberSetting size = number("scale", "Größe (%)", 100, 60, 180, 5);
	private final NumberSetting height = number("height", "Höhe", 0, -5, 15, 1);
	private final ThemedColor color = themedColor();

	public ChinaHatModule() {
		super("china_hat", "China Hat", Category.COSMETICS, "Krone, Hörner, Katzenohren, Heiligenschein und mehr (Außenansicht).");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!Body.isVisible(client)) {
			return;
		}
		float time = AnimationManager.time();
		float light = Body.light(client, client.player.getEyePosition(partialTick));
		Matrix4f head = Body.head(canvas, client.player, partialTick).translate(0, TOP + height.asFloat() / 50, 0);
		int tint = color.argb();
		switch (type.index()) {
			case 2 -> {
				head.translate(0, 0.30F + 0.025F * Mth.sin(time * 1.8F), -0.02F).rotateX(0.34F).rotateY(time * 0.45F);
				light = 1;
				if (color.followsTheme().on()) {
					tint = Colors.mix(tint, 0xFFFFD27A, 0.35F);
				}
			}
			case 1 -> head.translate(0, -0.02F, 0);
			case 3 -> head.translate(0, -0.10F, 0);
			default -> {
			}
		}
		float scale = HEAD * size.asFloat() / 100 * (type.is("Krone") ? 1.02F : type.is("Zauberhut") ? 1.05F : 1.06F);
		canvas.draw(MODELS[type.index()], head.scale(scale), tint, time, light, false);
		canvas.endModel();
	}
}
