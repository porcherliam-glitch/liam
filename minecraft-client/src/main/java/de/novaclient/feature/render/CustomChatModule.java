package de.novaclient.feature.render;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Small improvements for the chat. Two mixins ask this module. */
public final class CustomChatModule extends Module {
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private final BoolSetting time = bool("time", "Uhrzeit vor Nachrichten", true);
	private final BoolSetting noBackground = bool("no_background", "Ohne Hintergrund", true);
	private final BoolSetting mentions = bool("mentions", "Dein Name leuchtet", true);

	public CustomChatModule() {
		super("custom_chat", "Custom Chat", Category.RENDER, "Chat mit Uhrzeit, ohne grauen Kasten und mit Hinweis auf deinen Namen.");
	}

	public Component change(Component message) {
		if (!isEnabled()) {
			return message;
		}
		MutableComponent result = Component.empty();
		if (time.on()) {
			result.append(Component.literal(LocalTime.now().format(CLOCK) + "  ").withColor(0x8A8DA3));
		}
		Minecraft client = Minecraft.getInstance();
		if (mentions.on() && client.player != null && message.getString().replaceFirst("^<[^>]*>", "").contains(client.player.getGameProfile().name())) {
			result.append(Component.literal("» ").withColor(ThemeManager.primary() & 0xFFFFFF));
		}
		return result.append(message);
	}

	public boolean hidesBackground() {
		return isEnabled() && noBackground.on();
	}
}
