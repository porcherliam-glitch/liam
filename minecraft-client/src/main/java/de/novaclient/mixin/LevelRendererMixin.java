package de.novaclient.mixin;

import java.util.Set;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.fx.Fx;
import de.novaclient.module.Module;
import de.novaclient.module.WorldOverlay;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@Shadow
	@Final
	private LevelTargetBundle targets;
	@Shadow
	@Final
	private LevelRenderState levelRenderState;
	@Shadow
	private RenderTarget entityOutlineTarget;

	@Shadow
	protected abstract boolean shouldShowEntityOutlines();

	@Unique
	private boolean nova$silhouettes;

	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void nova$beginWorld(GraphicsResourceAllocator allocator, DeltaTracker tracker, boolean outline, Camera camera, Matrix4f rotation,
			Matrix4f projection, Matrix4f culling, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo info) {
		Fx.beginWorld(projection, rotation);
	}

	// Without the outline of the game the plain silhouettes stay in their picture and we draw them ourselves.
	@WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"))
	private PostChain nova$keepSilhouettes(ShaderManager shaders, Identifier id, Set<Identifier> allowed, Operation<PostChain> original) {
		nova$silhouettes = levelRenderState.haveGlowingEntities;
		return Modules.ESP.hasOwnStyle() ? null : original.call(shaders, id, allowed);
	}

	@Inject(method = "doEntityOutline", at = @At("HEAD"), cancellable = true)
	private void nova$drawSilhouettes(CallbackInfo info) {
		if (shouldShowEntityOutlines() && Fx.drawSilhouettes(entityOutlineTarget.getColorTextureView(), nova$silhouettes)) {
			info.cancel();
		}
	}

	// After everything in the world and before lines that show through walls, which empty the depth picture.
	@Inject(method = "addLateDebugPass", at = @At("HEAD"))
	private void nova$worldEffects(FrameGraphBuilder builder, CameraRenderState camera, GpuBufferSlice fog, Matrix4f view, CallbackInfo info) {
		FramePass pass = builder.addPass("nova_effects");
		targets.main = pass.readsAndWrites(targets.main);
		pass.executes(() -> Fx.drawWorld(camera));
	}

	@Inject(method = "addCloudsPass", at = @At("HEAD"), cancellable = true)
	private void nova$noClouds(CallbackInfo info) {
		if (Modules.SKY.hidesClouds()) {
			info.cancel();
		}
	}

	// Lines and boxes added here are drawn in this very frame.
	@Inject(method = "finalizeGizmoCollection", at = @At("HEAD"))
	private void nova$worldOverlays(CallbackInfo info) {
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
						NovaClient.LOGGER.error("Overlay of {} failed, switching it off", module.id(), exception);
						module.setEnabled(false);
					}
				}
			}
		}
	}
}
