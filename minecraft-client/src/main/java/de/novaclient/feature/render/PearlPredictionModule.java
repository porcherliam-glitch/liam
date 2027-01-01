package de.novaclient.feature.render;

import java.util.Locale;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where flying ender pearls of all players will land. */
public final class PearlPredictionModule extends Module implements WorldEffect {
	private final BoolSetting own = bool("own", "Auch deine eigenen", true);
	private final ThemedColor color = themedColor();
	private int shown;

	public PearlPredictionModule() {
		super("pearl_prediction", "Pearl Prediction", Category.RENDER, "Zeigt, wo geworfene Enderperlen landen und wann.");
	}

	/** For the test. */
	public int shown() {
		return shown;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		shown = 0;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof ThrownEnderpearl pearl) || !own.on() && pearl.getOwner() == client.player) {
				continue;
			}
			shown++;
			Vec3 position = pearl.getPosition(partialTick);
			Vec3 velocity = pearl.getDeltaMovement();
			for (int step = 1; step < 200; step++) {
				Vec3 next = position.add(velocity);
				BlockHitResult hit = client.level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pearl));
				Vec3 end = hit.getType() == HitResult.Type.MISS ? next : hit.getLocation();
				float width = (float) Math.max(0.02, canvas.distance(end.x, end.y, end.z) * 0.002);
				canvas.ribbon(position, end, width, width, Colors.fade(color.argb(), 0.55F), Colors.fade(color.argb(), 0.55F), 0.9F);
				if (hit.getType() != HitResult.Type.MISS) {
					canvas.throughWalls(true);
					canvas.decal(Shape.RUNE, end, hit.getDirection(), 0.8F, 0, color.argb(), 1, 0, 0, AnimationManager.time());
					String who = pearl.getOwner() == null ? "Enderperle" : pearl.getOwner().getName().getString();
					canvas.label(end.add(0, 1.1, 0), who, String.format(Locale.ROOT, "landet in %.1f s", step / 20F), color.argb());
					canvas.throughWalls(false);
					break;
				}
				position = next;
				velocity = velocity.scale(0.99).subtract(0, 0.03, 0);
			}
		}
	}
}
