package de.novaclient.feature.movement;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Water and lava carry you. The mixin of living things asks this module. */
public final class JesusModule extends Module implements WorldEffect {
	private record Ripple(Vec3 place, float start) {
	}

	private final BoolSetting lava = bool("lava", "Auch auf Lava", false);

	private final ModeSetting way = mode("way", "Art", "Darauf laufen", "Wie ein Delfin hüpfen");
	private final BoolSetting ripples = bool("ripples", "Ringe unter jedem Schritt", true);
	private final ThemedColor color = themedColor();
	private final List<Ripple> rings = new ArrayList<>();
	private Vec3 lastStep = Vec3.ZERO;
	private final BoolSetting powder = bool("speed", "Auf dem Wasser schneller laufen", false);
	private final NumberSetting factor = number("factor", "Tempo auf dem Wasser", 0.3, 0.1, 1, 0.05);

	public JesusModule() {
		super("jesus", "Jesus", Category.MOVEMENT, "Auf Wasser laufen oder wie ein Delfin hüpfen, mit Ringen unter jedem Schritt (Schleichen zum Tauchen).");
		factor.showIf(powder::on);
	}

	public boolean carries(LocalPlayer player, FluidState fluid) {
		return isEnabled() && way.index() == 0 && !player.isShiftKeyDown() && player.fallDistance < 3 && (fluid.is(FluidTags.WATER) || lava.on() && fluid.is(FluidTags.LAVA));
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		Vec2 input = player.input.getMoveVector();
		if (powder.on() && player.onGround() && input.lengthSquared() > 0 && carries(player, client.level.getFluidState(player.blockPosition().below()))) {
			double yaw = Math.toRadians(player.getYRot()) - Math.atan2(input.x, input.y);
			player.setDeltaMovement(-Math.sin(yaw) * factor.get(), player.getDeltaMovement().y, Math.cos(yaw) * factor.get());
		}
		if (!player.isShiftKeyDown() && (player.isInWater() || lava.on() && player.isInLava())) {
			Vec3 movement = player.getDeltaMovement();
			player.setDeltaMovement(movement.x, way.index() == 1 ? 0.34 : 0.11, movement.z);
		}
		BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
		if (ripples.on() && lastStep.distanceTo(player.position()) > 0.8 && !client.level.getFluidState(below).isEmpty()) {
			lastStep = player.position();
			rings.add(new Ripple(new Vec3(player.getX(), Math.floor(player.getY() - 0.2) + 0.92, player.getZ()), AnimationManager.time()));
			if (rings.size() > 24) {
				rings.removeFirst();
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float now = AnimationManager.time();
		rings.removeIf(ring -> now - ring.start > 1.4F);
		for (Ripple ring : rings) {
			float t = (now - ring.start) / 1.4F;
			canvas.ground(Shape.RING, ring.place.x, ring.place.y, ring.place.z, 1.5F, 0, Colors.fade(color.argb(), 0.8F * (1 - t)), 1, 0.08F + 0.85F * t, 0.03F, 0);
			canvas.ground(Shape.RING, ring.place.x, ring.place.y, ring.place.z, 1.0F, 0, Colors.fade(color.argb(), 0.5F * (1 - t)), 1, 0.05F + 0.85F * t, 0.03F, 0);
		}
	}
}
