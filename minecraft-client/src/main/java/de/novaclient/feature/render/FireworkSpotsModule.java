package de.novaclient.feature.render;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;

/** Remembers where others used a firework rocket: somebody started to fly there. */
public final class FireworkSpotsModule extends Module implements WorldEffect {
	private record Spot(Vec3 place, long time) {
	}

	private final NumberSetting seconds = number("seconds", "Merken (Sek.)", 60, 5, 600, 5);
	private final NumberSetting away = number("away", "Erst ab Entfernung", 4, 0, 50, 1);
	private final ThemedColor color = themedColor();
	private final Map<Integer, Spot> spots = new HashMap<>();

	public FireworkSpotsModule() {
		super("firework_spots", "Firework Spots", Category.RENDER, "Markiert, wo andere Raketen gezündet haben.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		spots.clear();
	}

	/** For the test. */
	public int count() {
		return spots.size();
	}

	@Override
	public void onTick(Minecraft client) {
		long now = client.level.getGameTime();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof FireworkRocketEntity && entity.distanceTo(client.player) > away.get()) {
				spots.putIfAbsent(entity.getId(), new Spot(entity.position(), now));
			}
		}
		spots.values().removeIf(spot -> now - spot.time > seconds.asInt() * 20L || spot.time > now);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Spot spot : spots.values()) {
			float age = (float) (client.level.getGameTime() - spot.time) / (seconds.asInt() * 20);
			int tint = Colors.fade(color.argb(), 1 - age * 0.7F);
			canvas.throughWalls(true);
			canvas.billboard(Shape.SPARK, spot.place.x, spot.place.y, spot.place.z, 0.5F, AnimationManager.time(), tint, 1, 0, 0, 0);
			canvas.label(spot.place.add(0, 0.8, 0), "Rakete", Math.round(canvas.distance(spot.place.x, spot.place.y, spot.place.z)) + " m, vor " + Math.round(age * seconds.asInt()) + " s", tint);
			canvas.throughWalls(false);
		}
	}
}
