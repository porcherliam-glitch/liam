package de.novaclient.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import de.novaclient.ui.skin.TabList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@Shadow
	private Component header;
	@Shadow
	private Component footer;

	@Shadow
	private List<PlayerInfo> getPlayerInfos() {
		throw new AssertionError();
	}

	@Shadow
	public abstract Component getNameForDisplay(PlayerInfo player);

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void nova$list(GuiGraphics graphics, int width, Scoreboard scoreboard, Objective objective, CallbackInfo info) {
		if (TabList.render(graphics, width, getPlayerInfos(), this::getNameForDisplay, header, footer, scoreboard, objective)) {
			info.cancel();
		}
	}

	@ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
	private Component nova$hideName(Component name) {
		return Modules.NAME_PROTECT.change(Modules.NAME_CHANGER.change(name));
	}
}
