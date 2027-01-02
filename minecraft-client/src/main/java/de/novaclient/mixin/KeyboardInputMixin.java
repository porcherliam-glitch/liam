package de.novaclient.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import de.novaclient.Modules;
import de.novaclient.ui.input.KeyState;
import de.novaclient.util.Walker;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void nova$changeInput(CallbackInfo info) {
		Minecraft client = Minecraft.getInstance();
		Input walker = client.player == null ? null : Walker.keys(client.player);
		if (Modules.FREECAM.isEnabled()) {
			// The keys move the camera, not the character.
			keyPresses = Input.EMPTY;
			moveVector = Vec2.ZERO;
		} else if (Modules.INVENTORY_MOVE.isEnabled() && client.screen instanceof AbstractContainerScreen<?> screen
				&& !(screen.getFocused() instanceof EditBox)) {
			apply(new Input(
					nova$held(client.options.keyUp),
					nova$held(client.options.keyDown),
					nova$held(client.options.keyLeft),
					nova$held(client.options.keyRight),
					Modules.INVENTORY_MOVE.jumps() && nova$held(client.options.keyJump),
					Modules.INVENTORY_MOVE.sneaks() && nova$held(client.options.keyShift),
					nova$held(client.options.keySprint)));
		} else if (walker != null) {
			keyPresses = walker;
			moveVector = Walker.vector(client.player);
		} else if (Modules.W_TAP.releasesForward() && keyPresses.forward()) {
			apply(new Input(false, keyPresses.backward() || Modules.W_TAP.goesBack(), keyPresses.left(), keyPresses.right(), keyPresses.jump(),
					keyPresses.shift(), false));
		} else if (Modules.W_TAP.sneaks() && keyPresses.forward()) {
			apply(new Input(true, keyPresses.backward(), keyPresses.left(), keyPresses.right(), keyPresses.jump(), true, false));
		} else if (Modules.NULL_MOVE.isEnabled() && client.screen == null) {
			int sideways = Modules.NULL_MOVE.winner(nova$key(client.options.keyLeft), nova$key(client.options.keyRight), false);
			int ahead = Modules.NULL_MOVE.winner(nova$key(client.options.keyUp), nova$key(client.options.keyDown), true);
			if (sideways != 0 || ahead != 0) {
				apply(new Input(ahead == 0 ? keyPresses.forward() : ahead > 0, ahead == 0 ? keyPresses.backward() : ahead < 0,
						sideways == 0 ? keyPresses.left() : sideways > 0, sideways == 0 ? keyPresses.right() : sideways < 0, keyPresses.jump(), keyPresses.shift(),
						keyPresses.sprint()));
			}
		}
		Walker.done();
	}

	@Unique
	private void apply(Input input) {
		keyPresses = input;
		float forward = input.forward() == input.backward() ? 0.0F : input.forward() ? 1.0F : -1.0F;
		float left = input.left() == input.right() ? 0.0F : input.left() ? 1.0F : -1.0F;
		moveVector = new Vec2(left, forward).normalized();
	}

	@Unique
	private static int nova$key(KeyMapping mapping) {
		return KeyBindingHelper.getBoundKeyOf(mapping).getValue();
	}

	@Unique
	private static boolean nova$held(KeyMapping mapping) {
		InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(mapping);
		return key.getType() == InputConstants.Type.KEYSYM && KeyState.isDown(key.getValue());
	}
}
