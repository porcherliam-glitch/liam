package de.novaclient.feature.rage;

import java.util.List;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Warp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Jumps to the place you look at. */
public final class ClickTpModule extends OneShotModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 60, 5, 120, 5);
	private final BoolSetting show = bool("show", "Spur zeigen", true);
	private final BoolSetting preview = bool("preview", "Ziel schon beim Schleichen zeigen", true);
	private final BoolSetting sound = bool("sound", "Mit Ton", true);
	private final ThemedColor color = themedColor();
	private Vec3 goal;
	private Vec3 start = Vec3.ZERO;
	private Vec3 end = Vec3.ZERO;
	private float shown = -100;

	public ClickTpModule() {
		super("click_tp", "Click TP", Category.RAGE, "Eigene Taste: teleportiert dich dorthin, wo du hinschaust.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		LocalPlayer player = client.player;
		if (step == 0) {
			Vec3 eyes = player.getEyePosition();
			BlockHitResult hit = client.level.clip(new ClipContext(eyes, eyes.add(player.getLookAngle().scale(range.get())), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			if (hit.getType() == HitResult.Type.MISS) {
				return fail("Dort ist kein Boden in Reichweite");
			}
			BlockPos block = hit.getDirection() == Direction.UP ? hit.getBlockPos().above() : hit.getBlockPos().relative(hit.getDirection());
			goal = Vec3.atBottomCenterOf(block);
			if (hit.getDirection() == Direction.UP) {
				goal = new Vec3(goal.x, hit.getLocation().y, goal.z);
			}
			start = player.position();
		}
		if (step % 3 != 0) {
			return true; // The ticks of the server are not in step with yours, so leave room between two jumps.
		}
		// A server without protection allows about fifteen blocks per tick.
		Vec3 here = player.position();
		Vec3 left = goal.subtract(here);
		Vec3 next = left.length() <= 15.5 ? goal : here.add(left.normalize().scale(15));
		List<Vec3> way = Warp.way(client, here, next);
		if (way == null) {
			return fail("Der Weg dorthin ist versperrt");
		}
		Warp.idle(player, way);
		for (Vec3 place : way) {
			Warp.send(player, place);
		}
		player.setPos(next);
		player.setDeltaMovement(Vec3.ZERO);
		Warp.landSoftly(player, next);
		end = next;
		shown = AnimationManager.time();
		if (next.distanceTo(goal) <= 0.1) {
			if (show.on()) {
				Marks.arrival(next, color.argb(), 1.3F);
			}
			if (sound.on()) {
				SoundFx.play("hit.zap", 0.4F, 1.2F);
			}
		}
		return next.distanceTo(goal) > 0.1 && step < 36;
	}

	@Override
	public boolean drawsWhileOff() {
		return preview.on() && key() != NO_KEY;
	}

	/** Where the next jump would end, while you sneak. */
	private void drawPreview(WorldCanvas canvas, Minecraft client, float partialTick) {
		Vec3 eyes = client.player.getEyePosition(partialTick);
		BlockHitResult hit = client.level.clip(new ClipContext(eyes, eyes.add(client.player.getViewVector(partialTick).scale(range.get())), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, client.player));
		if (hit.getType() == HitResult.Type.MISS) {
			return;
		}
		BlockPos block = hit.getDirection() == Direction.UP ? hit.getBlockPos().above() : hit.getBlockPos().relative(hit.getDirection());
		Vec3 place = new Vec3(block.getX() + 0.5, hit.getDirection() == Direction.UP ? hit.getLocation().y : block.getY(), block.getZ() + 0.5);
		Marks.figure(canvas, client.player, place, color.argb(), 0.8F);
		canvas.label(place.add(0, 2.15, 0), Math.round(place.distanceTo(eyes)) + " m", null, color.argb());
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!isEnabled() && preview.on() && client.player.isShiftKeyDown() && client.screen == null) {
			drawPreview(canvas, client, partialTick);
		}
		float fade = 1 - (AnimationManager.time() - shown) / 0.8F;
		if (show.on() && fade > 0) {
			canvas.ribbon(start.add(0, 1, 0), end.add(0, 1, 0), 0.12F, 0.12F, Colors.fade(color.argb(), fade * 0.2F), Colors.fade(color.argb(), fade), 1);
			canvas.ground(Shape.SHOCKWAVE, end.x, end.y + 0.05, end.z, 2.4F, 0, Colors.fade(color.argb(), fade), 1, (1 - fade) * 0.9F, 0, 0);
		}
	}
}
