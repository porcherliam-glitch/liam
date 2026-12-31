package de.liamclient.mixin;

import de.liamclient.LiamClient;
import de.liamclient.Modules;
import de.liamclient.module.Module;
import de.liamclient.module.WorldOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.gizmos.Gizmos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	// Lines and boxes added here are drawn in this very frame.
	@Inject(method = "finalizeGizmoCollection", at = @At("HEAD"))
	private void liamclient$worldOverlays(CallbackInfo info) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) {
			return;
		}
		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		try (Gizmos.TemporaryCollection collection = ((LevelRenderer) (Object) this).collectPerFrameGizmos()) {
			for (Module module : Modules.all()) {
				if (module.isEnabled() && module instanceof WorldOverlay overlay) {
					try {
						overlay.renderWorld(client, partialTick);
					} catch (RuntimeException exception) {
						// One broken overlay must not crash the game.
						LiamClient.LOGGER.error("Overlay of {} failed, switching it off", module.id(), exception);
						module.setEnabled(false);
					}
				}
			}
		}
	}
}
