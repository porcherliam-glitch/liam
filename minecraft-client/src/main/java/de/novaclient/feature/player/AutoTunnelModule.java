package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Miner;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Digs a tunnel straight ahead and walks through it. */
public final class AutoTunnelModule extends Module {
	private final NumberSetting height = number("height", "Höhe", 2, 2, 3, 1);
	private final BoolSetting walk = bool("walk", "Automatisch weiterlaufen", true);

	public AutoTunnelModule() {
		super("auto_tunnel", "Auto Tunnel", Category.PLAYER, "Gräbt einen Tunnel geradeaus und stoppt vor Lava und Abgründen.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		LocalPlayer player = client.player;
		Direction ahead = player.getDirection();
		player.setYRot(Mth.rotLerp(0.3F, player.getYRot(), ahead.toYRot()));
		BlockPos feet = player.blockPosition();
		for (int step = 1; step <= 2; step++) {
			BlockPos next = feet.relative(ahead, step);
			for (BlockPos pos : BlockPos.betweenClosed(next.offset(-1, -1, -1), next.offset(1, height.asInt(), 1))) {
				if (client.level.getFluidState(pos).is(FluidTags.LAVA)) {
					stop("Lava voraus");
					return;
				}
			}
			for (int y = height.asInt() - 1; y >= 0; y--) {
				BlockPos pos = next.above(y);
				BlockState state = client.level.getBlockState(pos);
				if (!state.getCollisionShape(client.level, pos).isEmpty()) {
					if (state.getDestroySpeed(client.level, pos) < 0) {
						stop("Unzerstörbarer Block voraus");
						return;
					}
					Miner.dig(client, pos);
					walk(step == 2);
					return;
				}
			}
			if (client.level.getBlockState(next.below()).getCollisionShape(client.level, next.below()).isEmpty()
					&& client.level.getBlockState(next.below(2)).getCollisionShape(client.level, next.below(2)).isEmpty()) {
				stop("Abgrund voraus");
				return;
			}
		}
		walk(true);
	}

	private void walk(boolean free) {
		if (walk.on() && free) {
			Walker.press(true, false, false, false, false, false, false);
		}
	}

	private void stop(String why) {
		setEnabled(false);
		Toasts.error("Auto Tunnel", why + ", angehalten");
	}
}
