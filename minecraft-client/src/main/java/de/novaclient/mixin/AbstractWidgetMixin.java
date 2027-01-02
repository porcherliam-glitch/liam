package de.novaclient.mixin;

import de.novaclient.Modules;
import de.novaclient.config.ClientSettings;
import de.novaclient.fx.SoundFx;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
abstract class AbstractWidgetMixin {
	/** All buttons sound like the menu of the client. */
	@Inject(method = "playButtonClickSound", at = @At("HEAD"), cancellable = true)
	private static void nova$click(SoundManager sounds, CallbackInfo info) {
		if (Modules.GUI_THEME.windows() && ClientSettings.INSTANCE.menuSounds()) {
			SoundFx.menu("click");
			info.cancel();
		}
	}
}
