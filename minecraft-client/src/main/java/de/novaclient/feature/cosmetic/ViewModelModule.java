package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.world.InteractionHand;

/** Moves and resizes the hands in first person. */
public final class ViewModelModule extends Module {
	private final NumberSetting x = number("x", "Seite", 0, -1, 1, 0.1);
	private final NumberSetting y = number("y", "Höhe", 0, -1, 1, 0.1);
	private final NumberSetting z = number("z", "Entfernung", 0, -1, 1, 0.1);
	private final NumberSetting scale = number("scale", "Größe", 1, 0.4, 1.6, 0.1);

	public ViewModelModule() {
		super("view_model", "ViewModel", Category.COSMETICS, "Position und Größe deiner Hände.");
	}

	public void apply(PoseStack pose, InteractionHand hand) {
		if (!isEnabled()) {
			return;
		}
		float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
		float size = scale.asFloat();
		// Scale around the place where the hand normally is, not around the camera.
		pose.translate(side * (0.56F + x.asFloat() * 0.5F), -0.52F + y.asFloat() * 0.5F, -0.72F - z.asFloat() * 0.5F);
		pose.scale(size, size, size);
		pose.translate(-side * 0.56F, 0.52F, 0.72F);
	}
}
