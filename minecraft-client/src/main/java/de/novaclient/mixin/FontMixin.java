package de.novaclient.mixin;

import de.novaclient.ui.skin.SmoothFont;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
abstract class FontMixin {
	/** Everything that does not ask for a special font is written in the one of the client. */
	@ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
	private FontDescription nova$smooth(FontDescription font) {
		return SmoothFont.instead(font);
	}
}
