package de.novaclient.feature.render;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;

/** Remembers where others used a firework rocket: somebody started to fly there. */
public final class FireworkSpotsModule extends Module implements WorldEffect {
	private record Spot(Vec3 place, Vec3 way, long time) {
	}

	private final NumberSetting seconds = number("seconds", "Merken (Sek.)", 60, 5, 600, 5);
	private final NumberSetting away = number("away", "Erst ab Entfernung", 4, 0, 50, 1);
	private final BoolSetting flights = bool("flights", "Flugrichtung zeigen", true);
	private final BoolSetting beam = bool("beam", "Lichtstrahl", false);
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
				spots.putIfAbsent(entity.getId(), new Spot(entity.position(), entity.getDeltaMovement(), now));
				Spot known = spots.get(entity.getId());
				Vec3 flown = entity.position().subtract(known.place);
				if (flown.length() > 1.5) {
					spots.put(entity.getId(), new Spot(known.place, flown.normalize(), known.time));
				}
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
			float time = AnimationManager.time();
			canvas.billboard(Shape.STAR, spot.place.x, spot.place.y, spot.place.z, 0.22F, time * 0.7F, tint, 0.5F, 0, 0, 0);
			if (flights.on() && spot.way.length() > 0.2) {
				Vec3 way = spot.way.normalize();
				for (int i = 0; i < 5; i++) {
					float share = (time * 0.8F + i / 5F) % 1;
					Vec3 at = spot.place.add(way.scale(0.5 + share * 5));
					canvas.billboard(Shape.DISC, at.x, at.y, at.z, 0.09F, 0, Colors.fade(tint, Mth.sin(share * Mth.PI)), 0.8F, 0.4F, 0, 0);
				}
				Vec3 tip = spot.place.add(way.scale(5.6));
				canvas.ribbon(spot.place, tip, 0.05F, 0.01F, Colors.fade(tint, 0.5F), 0, 0.9F);
			}
			if (beam.on()) {
				canvas.beam(spot.place.x, spot.place.y, spot.place.z, 0.25F, 40, Colors.fade(tint, 0.5F), time * 0.3F);
			}
			canvas.label(spot.place.add(0, 0.8, 0), "Rakete", Math.round(canvas.distance(spot.place.x, spot.place.y, spot.place.z)) + " m, vor " + Math.round(age * seconds.asInt()) + " s", tint);
			canvas.throughWalls(false);
		}
	}
}
