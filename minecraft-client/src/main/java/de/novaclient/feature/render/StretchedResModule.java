package de.novaclient.feature.render;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;

/** Makes everything wider, as with a stretched resolution. The projection mixin asks for the factor. */
public final class StretchedResModule extends Module {
	private final ModeSetting preset = mode("preset", "Format", "4:3 gestreckt", "5:4 gestreckt", "16:10 gestreckt", "Eigene Breite");
	private final NumberSetting stretch = number("stretch", "Breite (%)", 130, 60, 200, 5);
	private final BoolSetting fights = bool("fights", "Nur im Kampf", false);
	private final Anim current = new Anim(1);
	private long frame = -1;

	public StretchedResModule() {
		super("stretched_res", "Stretched Res", Category.RENDER, "Gestrecktes Bild wie bei 4:3: Gegner wirken breiter und sind leichter zu treffen.");
		stretch.showIf(() -> preset.index() == 3);
	}

	private float wanted() {
		if (!isEnabled() || fights.on() && Combat.target() == null) {
			return 1;
		}
		Window window = Minecraft.getInstance().getWindow();
		float real = (float) window.getWidth() / Math.max(1, window.getHeight());
		return switch (preset.index()) {
			case 0 -> Math.max(1, real / (4 / 3F));
			case 1 -> Math.max(1, real / (5 / 4F));
			case 2 -> Math.max(1, real / (16 / 10F));
			default -> stretch.asFloat() / 100;
		};
	}

	public float factor() {
		if (frame != AnimationManager.frame()) {
			frame = AnimationManager.frame();
			current.glide(wanted(), 9);
		}
		float value = current.get();
		return Math.abs(value - 1) < 0.002F ? 1 : value;
	}
}
