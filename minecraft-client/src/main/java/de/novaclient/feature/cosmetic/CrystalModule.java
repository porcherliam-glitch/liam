package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** End crystals as cut stones with turning rings. The normal model is left out by a mixin. */
public final class CrystalModule extends Module implements WorldEffect {
	private static final double RANGE = 96;

	private final ModeSetting type = mode("type", "Aussehen", "Edelstein", "Planet", "Stern", "Herz");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 10);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 0, 300, 10);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();

	public CrystalModule() {
		super("crystal_look", "Crystal View", Category.COSMETICS, "Endkristalle als Edelstein, Planet, Stern oder Herz mit Ringen.");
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
			float light = Math.max(0.7F, Body.light(client, at.add(0, 1, 0)));
			canvas.place(place, at.x, y, at.z).rotateY(time * 1.4F);
			switch (type.index()) {
				case 1 -> {
					canvas.draw(Model3d.PLANET, place.rotateZ(0.3F).scale(scale * 1.25F), tint, time, light, false);
					canvas.draw(Model3d.PLANET_RING, place, tint, time, light, false);
				}
				case 2 -> canvas.draw(Model3d.STAR, place.scale(scale), Colors.mix(tint, 0xFFFFC04D, 0.7F), time, light, false);
				case 3 -> canvas.draw(Model3d.HEART, place.scale(scale), Colors.mix(tint, 0xFFFF4D78, 0.7F), time, light, false);
				default -> canvas.draw(Model3d.CRYSTAL, place.scale(scale * 0.95F, scale * 1.05F, scale * 0.95F), tint, time, light, false);
			}
			for (int ring = 0; ring < 2; ring++) {
				float turn = time * (ring == 0 ? 1.1F : -0.8F);
				canvas.place(place, at.x, y, at.z).rotateY(turn).rotateX(ring == 0 ? 0.55F : -0.75F).rotateY(turn * 1.5F).scale(scale * (ring == 0 ? 1.55F : 1.25F));
				canvas.draw(Model3d.ORBIT_RING, place, tint, time, light, false);
			}
			canvas.glow(at.x, y, at.z, scale * 3.0F, Colors.fade(tint, 0.30F));
			canvas.ground(Shape.RING, at.x, at.y + 0.03, at.z, scale * 1.9F, 0, Colors.fade(tint, 0.5F), 1, 0.7F, 0.05F, 0);
		}
	}
}
