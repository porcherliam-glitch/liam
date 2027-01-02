package de.novaclient.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.novaclient.Modules;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@Shadow
	@Final
	private List<GuiMessage> allMessages;
	@Unique
	private static GuiGraphics nova$graphics;
	@Unique
	private int nova$count = 1;

	@Shadow
	@Final
	private List<GuiMessage.Line> trimmedMessages;
	@Shadow
	private int chatScrollbarPos;

	@Shadow
	private void refreshTrimmedMessages() {
		throw new AssertionError();
	}

	@Shadow
	public abstract int getLinesPerPage();

	@Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
	private void nova$count(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo info) {
		if (Modules.CUSTOM_CHAT.hides(message)) {
			info.cancel();
			return;
		}
		nova$count = Modules.CUSTOM_CHAT.count(message);
		if (nova$count > 1 && !allMessages.isEmpty()) {
			// The old line goes, the new one says how often.
			allMessages.removeFirst();
			refreshTrimmedMessages();
		}
	}

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
			at = @At(value = "NEW", target = "Lnet/minecraft/client/GuiMessage;"), argsOnly = true)
	private Component nova$message(Component message) {
		return Modules.CUSTOM_CHAT.change(Modules.NAME_PROTECT.change(Modules.NAME_CHANGER.change(message)), nova$count);
	}

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
			at = @At(value = "NEW", target = "Lnet/minecraft/client/GuiMessage;"), argsOnly = true)
	private GuiMessageTag nova$withoutBars(GuiMessageTag tag) {
		return Modules.CUSTOM_CHAT.hidesBars() ? null : tag;
	}

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
	private int nova$history(int lines) {
		return Modules.CUSTOM_CHAT.history();
	}

	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;", shift = At.Shift.AFTER))
	private void nova$slide(GuiGraphics graphics, Font font, int ticks, int mouseX, int mouseY, boolean focused, boolean queue, CallbackInfo info) {
		nova$graphics = graphics;
		graphics.pose().translate(0, 9 * Modules.CUSTOM_CHAT.slide());
	}

	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("TAIL"))
	private void nova$done(CallbackInfo info) {
		nova$graphics = null;
	}

	/** Glass behind all lines that can be seen right now, instead of one gray box per line. */
	@Inject(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER))
	private void nova$glass(@Coerce Object access, int screenHeight, int ticks, boolean focused, CallbackInfo info, @Local(ordinal = 3) int width, @Local(ordinal = 4) int bottom, @Local(ordinal = 7) int lineHeight) {
		if (nova$graphics == null || !Modules.CUSTOM_CHAT.hidesBackground()) {
			return;
		}
		int lines = 0;
		float strongest = 0;
		for (int i = chatScrollbarPos; i < trimmedMessages.size() && i < chatScrollbarPos + getLinesPerPage(); i++) {
			double left = Mth.clamp((1 - (ticks - trimmedMessages.get(i).addedTime()) / 200.0) * 10, 0, 1);
			float strength = focused ? 1 : (float) (left * left);
			if (strength > 1.0E-3F) {
				lines = i - chatScrollbarPos + 1;
				strongest = Math.max(strongest, strength);
			}
		}
		Modules.CUSTOM_CHAT.plate(nova$graphics, width, bottom, lines * lineHeight, strongest);
	}

	// The second floatValue() in this method is the darkness of the background.
	@ModifyExpressionValue(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
			at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	private float nova$noBackground(float opacity) {
		return Modules.CUSTOM_CHAT.hidesBackground() ? 0 : opacity;
	}
}
