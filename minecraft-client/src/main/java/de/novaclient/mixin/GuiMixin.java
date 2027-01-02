package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.novaclient.Modules;
import de.novaclient.ui.skin.Bars;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void nova$noPumpkin(GuiGraphics graphics, Identifier texture, float opacity, CallbackInfo info) {
		if (Modules.REMOVALS.pumpkin() && texture.getPath().contains("pumpkin") || Modules.REMOVALS.frost() && texture.getPath().contains("powder_snow")) {
			info.cancel();
		}
	}

	@Inject(method = "renderPlayerHealth", at = @At("HEAD"), cancellable = true)
	private void nova$bars(GuiGraphics graphics, CallbackInfo info) {
		if (Minecraft.getInstance().getCameraEntity() instanceof Player player && Bars.status(graphics, player)) {
			info.cancel();
		}
	}

	@WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V", ordinal = 0))
	private void nova$scoreboardTitle(GuiGraphics graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
		if (Modules.GUI_THEME.toasts()) {
			Bars.scoreboard(graphics, left, top, right, bottom, true);
		} else {
			original.call(graphics, left, top, right, bottom, color);
		}
	}

	@WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V", ordinal = 1))
	private void nova$scoreboardLines(GuiGraphics graphics, int left, int top, int right, int bottom, int color, Operation<Void> original) {
		if (Modules.GUI_THEME.toasts()) {
			Bars.scoreboard(graphics, left, top, right, bottom, false);
		} else {
			original.call(graphics, left, top, right, bottom, color);
		}
	}

	@Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
	private void nova$ownEffects(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
		if (Modules.POTIONS.replacesIcons()) {
			info.cancel();
		}
	}

	@Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true)
	private void nova$noVignette(GuiGraphics graphics, Entity entity, CallbackInfo info) {
		if (Modules.REMOVALS.vignette()) {
			info.cancel();
		}
	}

	@Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
	private void nova$noPortal(GuiGraphics graphics, float strength, CallbackInfo info) {
		if (Modules.REMOVALS.portal()) {
			info.cancel();
		}
	}

	@Inject(method = "renderConfusionOverlay", at = @At("HEAD"), cancellable = true)
	private void nova$noNausea(GuiGraphics graphics, float strength, CallbackInfo info) {
		if (Modules.REMOVALS.nausea()) {
			info.cancel();
		}
	}

	@Inject(method = "renderSpyglassOverlay", at = @At("HEAD"), cancellable = true)
	private void nova$noSpyglass(GuiGraphics graphics, float scale, CallbackInfo info) {
		if (Modules.REMOVALS.spyglass()) {
			info.cancel();
		}
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void nova$noScoreboard(GuiGraphics graphics, Objective objective, CallbackInfo info) {
		if (Modules.REMOVALS.scoreboard()) {
			info.cancel();
		}
	}

	@Inject(method = "renderBossOverlay", at = @At("HEAD"), cancellable = true)
	private void nova$noBosses(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
		if (Modules.REMOVALS.bosses()) {
			info.cancel();
		}
	}

	/** Nothing but the picture while you look through a scope. */
	@Inject(method = {"renderHotbarAndDecorations", "renderChat"}, at = @At("HEAD"), cancellable = true)
	private void nova$scope(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
		if (Modules.ZOOM.coversScreen()) {
			info.cancel();
		}
	}
}
