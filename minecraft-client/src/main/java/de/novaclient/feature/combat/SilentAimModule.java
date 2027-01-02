package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** A click near an opponent hits as if you had aimed exactly. */
public final class SilentAimModule extends TargetingModule implements ScreenOverlay, WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 3, 2, 6, 0.1);
	private final NumberSetting angle = number("angle", "Winkel um das Fadenkreuz", 25, 5, 180, 5);
	private final BoolSetting walls = bool("walls", "Auch durch Wände", false);
	private final NumberSetting chance = number("chance", "Trefferquote (%)", 100, 10, 100, 5);
	private final BoolSetting circle = bool("circle", "Kreis um das Fadenkreuz zeigen", true);
	private final BoolSetting mark = bool("mark", "Zeigen, wen der Klick treffen würde", true);
	private final ThemedColor color = themedColor();
	private final Anim found = new Anim(0);
	private LivingEntity aimed;

	public SilentAimModule() {
		super("silent_aim", "Silent Aim", Category.RAGE, "Klicks neben dem Gegner treffen trotzdem, deine Kamera bleibt ruhig.");
	}

	/** Called for every left click. Returns true if it was used up. */
	public boolean onClick(Minecraft client) {
		if (!isEnabled() || client.hitResult instanceof EntityHitResult) {
			return false;
		}
		LivingEntity target = find(client);
		if (target == null || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return false;
		}
		float[] rotation = Targets.rotationTo(client.player, target);
		Rotations.send(client.player, rotation[0], rotation[1]);
		Targets.attack(client, target);
		return true;
	}

	private LivingEntity find(Minecraft client) {
		return Targets.nearest(client, range.get(), walls.on(), entity -> isTarget(entity) && offset(client, entity) <= angle.get());
	}

	@Override
	public void onTick(Minecraft client) {
		aimed = mark.on() || circle.on() ? find(client) : null;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!circle.on() || angle.get() > 75 || !client.options.getCameraType().isFirstPerson()) {
			return;
		}
		double view = Math.toRadians(client.options.fov().get()) / 2;
		float radius = (float) (Math.tan(Math.toRadians(angle.get())) / Math.tan(view) * height / 2);
		float hot = found.to(aimed != null, Anim.NORMAL);
		int tint = Colors.mix(Colors.fade(color.argb(), 0.45F), ThemeManager.ERROR, hot);
		canvas.arc(width / 2, height / 2, radius, 1.2F + 0.8F * hot, 0, 1, tint, tint);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (mark.on() && aimed != null && aimed.isAlive()) {
			Vec3 middle = aimed.getPosition(partialTick).add(0, aimed.getBbHeight() * 0.55, 0);
			canvas.throughWalls(true);
			canvas.billboard(Shape.BRACKETS, middle.x, middle.y, middle.z, 0.34F, AnimationManager.time() * 0.8F, color.argb(), 0.3F, 0, 0, 0);
		}
	}

	private static double offset(Minecraft client, Entity entity) {
		Vec3 way = entity.getBoundingBox().getCenter().subtract(client.player.getEyePosition()).normalize();
		return Math.toDegrees(Math.acos(Mth.clamp(way.dot(client.player.getLookAngle()), -1, 1)));
	}
}
