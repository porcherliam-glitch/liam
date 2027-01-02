package de.novaclient.mixin;

import de.novaclient.Modules;
import de.novaclient.ui.clickgui.Preview;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Shadow
	protected abstract void move(float forward, float up, float left);

	@Shadow
	private float getMaxZoom(float distance) {
		throw new AssertionError();
	}

	@Inject(method = "setup", at = @At("TAIL"))
	private void nova$moveCamera(Level level, Entity entity, boolean thirdPerson, boolean mirrored, float partialTick, CallbackInfo info) {
		if (Preview.isOn()) {
			Preview.frame();
			detached = true;
			setRotation(Preview.yaw(), Preview.pitch());
			setPosition(entity.getPosition(partialTick).add(0, entity.getBbHeight() * 0.55, 0));
			float back = getMaxZoom(Preview.distance());
			move(-back, 0.0F, 0.0F);
			// The settings are on the right, so the figure stands a little to the left.
			move(0.0F, 0.0F, back * 0.26F);
		} else if (Modules.FREECAM.isEnabled()) {
			// "detached" makes the game draw your own character.
			detached = true;
			setRotation(entity.getViewYRot(partialTick), entity.getViewXRot(partialTick));
			setPosition(Modules.FREECAM.cameraPosition(partialTick));
		} else if (Modules.FREELOOK.looking()) {
			setRotation(Modules.FREELOOK.yaw(), Modules.FREELOOK.pitch());
			setPosition(entity.getEyePosition(partialTick));
			move(-getMaxZoom(Modules.FREELOOK.distance()), 0.0F, 0.0F);
		}
	}
}
