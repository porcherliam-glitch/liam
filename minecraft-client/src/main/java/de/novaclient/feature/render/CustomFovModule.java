package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BowItem;

public final class CustomFovModule extends Module {
	private final NumberSetting fov = number("fov", "Sichtfeld der Welt", 100, 30, 150, 1);
	private final NumberSetting hand = number("hand", "Sichtfeld der Hand", 70, 30, 150, 1);
	private final BoolSetting steady = bool("steady", "Beim Sprinten nicht ändern", true);
	private final BoolSetting bow = bool("bow", "Bogen zoomt trotzdem heran", true);
	private final BoolSetting flight = bool("flight", "Beim Elytra-Flug weiter (+15)", false);
	private final NumberSetting soft = number("soft", "Weicher Übergang (%)", 70, 0, 100, 5);
	private float shown;
	private long frame = -1;

	public CustomFovModule() {
		super("custom_fov", "Custom FOV", Category.RENDER, "Eigenes Sichtfeld für Welt und Hand, auch über 110, mit weichen Übergängen.");
		bow.showIf(steady::on);
	}

	/** @param current what the game wants, including sprinting and effects */
	public float world(float current, int option) {
		float wanted = current;
		if (isEnabled()) {
			LocalPlayer player = Minecraft.getInstance().player;
			boolean draws = player != null && player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem;
			wanted = steady.on() && !(bow.on() && draws) ? fov.asFloat() : Math.min(170, current * fov.asFloat() / option);
			if (flight.on() && player != null && player.isFallFlying()) {
				wanted = Math.min(170, wanted + 15);
			}
		}
		// Asked several times per picture, moves only once.
		if (frame != AnimationManager.frame()) {
			boolean fresh = AnimationManager.frame() - frame > 5 || shown == 0;
			frame = AnimationManager.frame();
			float speed = 60 - 54 * soft.asFloat() / 100;
			shown = fresh || !isEnabled() && Math.abs(shown - wanted) < 0.5F || soft.get() == 0 ? wanted : shown + (wanted - shown) * (1 - (float) Math.exp(-AnimationManager.delta() * speed));
		}
		return isEnabled() || Math.abs(shown - wanted) >= 0.5F && Math.abs(shown - wanted) < 80 ? shown : current;
	}

	public float hand(float current) {
		return isEnabled() ? hand.asFloat() : current;
	}
}
