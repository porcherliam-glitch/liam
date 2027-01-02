package de.novaclient.feature.player;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Miner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Asks the server what the blocks around you really are, in case your picture of the world is wrong. */
public final class AntiGhostModule extends OneShotModule {
	private final NumberSetting radius = number("radius", "Umkreis", 4, 1, 5, 1);
	private final BoolSetting effect = bool("effect", "Lichtwelle zeigen", true);
	private final BoolSetting message = bool("message", "Meldung", true);

	public AntiGhostModule() {
		super("anti_ghost", "Anti Ghost", Category.PLAYER, "Eigene Taste: entfernt Geisterblöcke um dich herum.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		BlockPos center = client.player.blockPosition();
		BlockPos last = center;
		int size = radius.asInt();
		// Starting to dig the next block makes the server send the truth about the one before.
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-size, -size, -size), center.offset(size, size, size))) {
			BlockState state = client.level.getBlockState(pos);
			boolean instant = !state.isAir() && state.getDestroyProgress(client.player, client.level, pos) >= 1;
			if (!instant && Miner.inReach(client, pos)) {
				last = pos.immutable();
				client.player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, last, Direction.UP));
			}
		}
		client.player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, last, Direction.UP));
		if (effect.on()) {
			Vec3 at = client.player.position().add(0, 1, 0);
			new Particles.Kind(Shape.SHOCKWAVE).size(size * 1.6F, 0).life(12).color(0xFFFFFFFF, ThemeManager.primary()).add(at.x, at.y, at.z, 0, 0, 0);
			Marks.arrival(client.player.position(), ThemeManager.primary(), 0.9F);
		}
		if (message.on()) {
			Toasts.success(name(), "Blöcke neu geladen");
		}
		return false;
	}
}
