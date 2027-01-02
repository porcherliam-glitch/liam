package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapRenderer.class)
abstract class MapRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void nova$ownPicture(MapId id, MapItemSavedData data, MapRenderState state, CallbackInfo info) {
		state.texture = Modules.MAP_ART.change(state.texture, id.id());
	}
}
