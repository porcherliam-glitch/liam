package de.novaclient.feature.movement;

import com.mojang.blaze3d.platform.InputConstants;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Mth;

/** The input mixin does the work. */
public final class InventoryMoveModule extends Module {
	private final BoolSetting jump = bool("jump", "Auch springen", true);
	private final BoolSetting sneak = bool("sneak", "Auch schleichen", false);
	private final BoolSetting sprint = bool("sprint", "Auch sprinten", true);
	private final BoolSetting turn = bool("turn", "Mit den Pfeiltasten umsehen", true);
	private final NumberSetting speed = number("speed", "Tempo beim Umsehen", 6, 1, 20, 1);

	public InventoryMoveModule() {
		super("inventory_move", "InventoryMove", Category.MOVEMENT, "Laufen, während Inventar oder Kiste offen ist.");
	}

	public boolean jumps() {
		return jump.on();
	}

	public boolean sneaks() {
		return sneak.on();
	}

	@Override
	public void onTick(Minecraft client) {
		if (sprint.on() && client.screen instanceof AbstractContainerScreen<?> && client.player.input.hasForwardImpulse() && client.player.getFoodData().getFoodLevel() > 6) {
			client.player.setSprinting(true);
		}
		if (!turn.on() || !(client.screen instanceof AbstractContainerScreen<?>) || client.screen.getFocused() instanceof EditBox) {
			return;
		}
		float yaw = (down(client, InputConstants.KEY_RIGHT) ? 1 : 0) - (down(client, InputConstants.KEY_LEFT) ? 1 : 0);
		float pitch = (down(client, InputConstants.KEY_DOWN) ? 1 : 0) - (down(client, InputConstants.KEY_UP) ? 1 : 0);
		client.player.setYRot(client.player.getYRot() + yaw * speed.asFloat());
		client.player.setXRot(Mth.clamp(client.player.getXRot() + pitch * speed.asFloat(), -90, 90));
	}

	private static boolean down(Minecraft client, int key) {
		return InputConstants.isKeyDown(client.getWindow(), key);
	}
}
