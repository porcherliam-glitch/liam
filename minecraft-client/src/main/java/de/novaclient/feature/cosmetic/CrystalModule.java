package de.novaclient.feature.cosmetic;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Explosions;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** End crystals as cut stones with turning rings. The normal model is left out by a mixin. */
public final class CrystalModule extends Module implements WorldEffect {
	private static final double RANGE = 96;
	private final ModeSetting type = mode("type", "Aussehen", "Edelstein", "Planet", "Stern", "Herz", "Schneeflocke", "Geist", "Flamme", "Münze", "Seifenblase");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 10);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 0, 300, 10);
	private final NumberSetting rings = number("rings", "Ringe", 2, 0, 4, 1);
	private final BoolSetting beam = bool("beam", "Lichtstrahl nach oben", false);
	private final BoolSetting burst = bool("burst", "Zerspringt in deiner Farbe", true);
	private final BoolSetting danger = bool("danger", "Wird rot, wenn er dich stark trifft", false);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();
	private final Map<Integer, Vec3> known = new HashMap<>();

	public CrystalModule() {
		super("crystal_look", "Crystal View", Category.COSMETICS, "Endkristalle als Edelstein, Planet, Herz, Geist oder Seifenblase mit Ringen. Sie zerspringen in deiner Farbe.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		known.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		if (!burst.on()) {
			known.clear();
			return;
		}
		Set<Integer> here = new HashSet<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal && entity.distanceToSqr(client.player) < 48 * 48) {
				here.add(entity.getId());
				known.put(entity.getId(), entity.position());
			}
		}
		known.entrySet().removeIf(entry -> {
			if (here.contains(entry.getKey())) {
				return false;
			}
			Vec3 at = entry.getValue().add(0, 1, 0);
			if (at.distanceToSqr(client.player.position()) < 40 * 40) {
				int main = color.argb();
				double floor = Particles.ground(at.x, at.y, at.z);
				new Particles.Kind(Model3d.CRYSTAL).size(0.11F, 0.5F).life(40).gravity(0.026F).drag(0.92F).spin(0.5F).tail(3).bounce(floor, 0.45F).color(main, main).burst(at.x, at.y, at.z, 24, 0.55);
				new Particles.Kind(Shape.SHOCKWAVE).size(2.6F, 0).life(10).color(Colors.mix(main, 0xFFFFFFFF, 0.5F), main).add(at.x, at.y, at.z, 0, 0, 0);
			}
			return true;
		});
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof EndCrystal crystal) || crystal.distanceToSqr(canvas.camera()) > RANGE * RANGE) {
				continue;
			}
			float time = (crystal.time + partialTick) / 20 * speed.asFloat() / 100;
			Vec3 at = crystal.getPosition(partialTick);
			double y = at.y + 1.05 + 0.13 * Mth.sin(time * 2.2F);
			float scale = 0.52F * size.asFloat() / 100;
			int tint = color.argb();
			if (danger.on() && crystal.distanceTo(client.player) < 12) {
				float hurt = (float) (Explosions.damage(client.player, at, Explosions.CRYSTAL) / Math.max(1, client.player.getHealth()));
				tint = Colors.mix(tint, 0xFFFF2B3D, Mth.clamp(hurt * 1.4F - 0.2F, 0, 1));
			}
			float light = Math.max(0.7F, Body.light(client, at.add(0, 1, 0)));
			canvas.place(place, at.x, y, at.z);
			switch (type.index()) {
				case 1 -> {
					canvas.draw(Model3d.PLANET, place.rotateY(time * 1.4F).rotateZ(0.3F).scale(scale * 1.25F), tint, time, light, false);
					canvas.draw(Model3d.PLANET_RING, place, tint, time, light, false);
				}
				case 2 -> canvas.draw(Model3d.STAR, place.rotateY(time * 1.4F).scale(scale), Colors.mix(tint, 0xFFFFC04D, 0.7F), time, light, false);
				case 3 -> canvas.draw(Model3d.HEART, place.rotateY(time * 1.4F).scale(scale * (1 + 0.07F * Math.max(0, Mth.sin(time * 6)))), Colors.mix(tint, 0xFFFF4D78, 0.7F), time, light, false);
				case 4 -> canvas.draw(Model3d.SNOWFLAKE, place.rotateY(time * 1.1F).rotateZ(time * 0.6F).scale(scale * 1.05F), Colors.mix(tint, 0xFFBFF2FF, 0.5F), time, light, false);
				case 5 -> canvas.draw(Model3d.GHOST, canvas.faceCamera(place, at.x, at.z).rotateZ(0.1F * Mth.sin(time * 2)).scale(scale), tint, time, light, false);
				case 6 -> canvas.draw(Model3d.FLAME, canvas.faceCamera(place, at.x, at.z).scale(scale), tint, time, 1, false);
				case 7 -> canvas.draw(Model3d.COIN, place.rotateY(time * 2.2F).rotateX(Mth.HALF_PI).scale(scale * 1.05F), tint, time, light, false);
				case 8 -> {
					canvas.draw(Model3d.CRYSTAL, place.rotateY(time * 1.4F).scale(scale * 0.5F), tint, time, light, false);
					canvas.draw(Model3d.BUBBLE, canvas.place(place, at.x, y, at.z).scale(scale * (1.15F + 0.03F * Mth.sin(time * 3))), tint, time, light, false);
				}
				default -> canvas.draw(Model3d.CRYSTAL, place.rotateY(time * 1.4F).scale(scale * 0.95F, scale * 1.05F, scale * 0.95F), tint, time, light, false);
			}
			for (int ring = 0; ring < rings.asInt(); ring++) {
				float turn = time * (ring % 2 == 0 ? 1.1F : -0.8F) * (1 - ring * 0.12F);
				canvas.place(place, at.x, y, at.z).rotateY(turn).rotateX(ring % 2 == 0 ? 0.55F + ring * 0.3F : -0.75F - ring * 0.2F).rotateY(turn * 1.5F).scale(scale * (1.25F + 0.28F * ((ring + 1) % 4)));
				canvas.draw(Model3d.ORBIT_RING, place, tint, time, light, false);
			}
			if (beam.on()) {
				canvas.beam(at.x, at.y, at.z, 0.22F * size.asFloat() / 100, 24, Colors.fade(tint, 0.5F), time);
			}
			canvas.glow(at.x, y, at.z, scale * 3.0F, Colors.fade(tint, 0.30F));
			canvas.ground(Shape.RING, at.x, at.y + 0.03, at.z, scale * 1.9F, 0, Colors.fade(tint, 0.5F), 1, 0.7F, 0.05F, 0);
		}
	}
}
