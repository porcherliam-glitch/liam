package de.novaclient.feature.render;

import de.novaclient.feature.world.SkyColors;
import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Soft shadows in corners and rays of sunlight, as in a shader pack. */
public final class ShaderLightModule extends Module {
	private final NumberSetting corners = number("corners", "Schatten in Ecken (%)", 90, 0, 150, 5);
	private final NumberSetting radius = number("radius", "Breite der Schatten", 0.9, 0.3, 2.5, 0.1);
	private final NumberSetting rays = number("rays", "Sonnenstrahlen (%)", 90, 0, 200, 10);
	private final BoolSetting ownRays = bool("own_rays", "Strahlen in eigener Farbe", false);
	private final NumberSetting focus = number("focus", "Ferne unscharf wie bei einer Kamera (%)", 0, 0, 100, 5);
	private final NumberSetting wide = number("wide", "Wie weich die Unschärfe ist", 2, 1, 4, 1);
	private final ThemedColor color = themedColor();
	private final Anim sharpAt = new Anim(10);

	public ShaderLightModule() {
		super("shader_light", "Shader Light", Category.RENDER, "Weiche Schatten in Ecken, Sonnenstrahlen und Kamera-Unschärfe wie bei Shadern.");
		wide.showIf(() -> focus.get() > 0);
		color.followsTheme().showIf(ownRays::on);
		color.own().showIf(ownRays::on);
	}

	public void draw() {
		GroundPainter.shade(corners.asFloat() / 100, radius.asFloat(), rays.asFloat() / 100 * 1.5F, SkyColors.sun(), ownRays.on() ? color.argb() : SkyColors.sunColor());
	}

	public boolean blursDistance() {
		return isEnabled() && focus.get() > 0;
	}

	/** Sharp is whatever is in the middle of the picture. */
	public void drawFocus() {
		Minecraft client = Minecraft.getInstance();
		Entity camera = client.getCameraEntity();
		float away = 60;
		if (camera != null) {
			Vec3 eye = client.gameRenderer.getMainCamera().position();
			HitResult seen = camera.pick(80, 1, false);
			if (seen.getType() != HitResult.Type.MISS) {
				away = (float) seen.getLocation().distanceTo(eye);
			}
			if (client.crosshairPickEntity != null) {
				away = Math.min(away, (float) client.crosshairPickEntity.position().distanceTo(eye));
			}
		}
		GroundPainter.focus(focus.asFloat() / 100, sharpAt.glide(away, 6), wide.asInt());
	}
}
