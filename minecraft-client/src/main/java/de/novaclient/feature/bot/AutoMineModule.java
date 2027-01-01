package de.novaclient.feature.bot;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.util.Miner;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class AutoMineModule extends Module {
	private final BoolSetting hold = bool("hold", "Blick festhalten", true);
	private final BoolSetting walk = bool("walk", "Dabei vorwärts laufen", false);
	private float yaw;
	private float pitch;

	public AutoMineModule() {
		super("auto_mine", "AutoMine", Category.BOTS, "Baut immer weiter ab, was vor dir ist (gut für Generatoren).");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		if (client.player != null) {
			yaw = client.player.getYRot();
			pitch = client.player.getXRot();
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (hold.on()) {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		}
		if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			Miner.dig(client, hit.getBlockPos());
		}
		if (walk.on()) {
			Walker.press(true, false, false, false, false, false, false);
		}
	}
}
