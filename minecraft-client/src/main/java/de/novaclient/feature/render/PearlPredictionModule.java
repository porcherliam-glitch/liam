package de.novaclient.feature.render;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where flying ender pearls of all players will land. */
public final class PearlPredictionModule extends Module implements WorldEffect {
	private final BoolSetting own = bool("own", "Auch deine eigenen", true);
	private final BoolSetting warn = bool("warn", "Warnen, wenn eine fremde Perle bei dir landet", true);
	private final BoolSetting kinds = bool("kinds", "Freund grün, Gegner rot", true);
	private final Set<Integer> warned = new HashSet<>();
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
			boolean mine = pearl.getOwner() == client.player;
			int tint = !kinds.on() || mine ? color.argb() : pearl.getOwner() instanceof Player thrower && Targets.isFriend(thrower) ? ThemeManager.SUCCESS : ThemeManager.ERROR;
			Vec3 position = pearl.getPosition(partialTick);
			canvas.glow(position.x, position.y + 0.1, position.z, 0.45F, tint);
			Vec3 velocity = pearl.getDeltaMovement();
			for (int step = 1; step < 200; step++) {
				Vec3 next = position.add(velocity);
				BlockHitResult hit = client.level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pearl));
				Vec3 end = hit.getType() == HitResult.Type.MISS ? next : hit.getLocation();
				float width = (float) Math.max(0.02, canvas.distance(end.x, end.y, end.z) * 0.002);
				float run = 0.45F + 0.35F * Mth.sin(step * 0.6F - AnimationManager.time() * 10);
				canvas.ribbon(position, end, width, width, Colors.fade(tint, run), Colors.fade(tint, run), 0.9F);
				if (hit.getType() != HitResult.Type.MISS) {
					canvas.throughWalls(true);
					float share = Mth.clamp(step / 40F, 0, 1);
					canvas.decal(Shape.RUNE, end, hit.getDirection(), 0.9F, 0, tint, 1, 0, 0, AnimationManager.time());
					canvas.decal(Shape.ARC, end, hit.getDirection(), 1.25F, 0, tint, 1, 0.85F, 0.05F, share);
					canvas.beam(end.x, end.y, end.z, 0.18F, 5, Colors.fade(tint, 0.6F), AnimationManager.time());
					if (warn.on() && !mine && tint != ThemeManager.SUCCESS && end.distanceTo(client.player.position()) < 6 && warned.add(pearl.getId())) {
						Toasts.error(name(), "Eine Perle landet gleich bei dir");
					}
					String who = pearl.getOwner() == null ? "Enderperle" : pearl.getOwner().getName().getString();
					canvas.label(end.add(0, 1.1, 0), who, String.format(Locale.GERMANY, "landet in %.1f s  ·  %.0f m von dir", step / 20F, end.distanceTo(client.player.position())), tint);
					canvas.throughWalls(false);
					break;
				}
				position = next;
				velocity = velocity.scale(0.99).subtract(0, 0.03, 0);
			}
		}
	}
}
