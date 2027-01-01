package de.novaclient.feature.render;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Small improvements for the chat. Two mixins ask this module. */
public final class CustomChatModule extends Module {
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final BoolSetting time = bool("time", "Uhrzeit vor Nachrichten", true);
	private final BoolSetting noBackground = bool("no_background", "Ohne Hintergrund", true);
	private final BoolSetting mentions = bool("mentions", "Dein Name leuchtet", true);

	private final BoolSetting seconds = bool("seconds", "Mit Sekunden", false);
	private final BoolSetting sound = bool("sound", "Ton, wenn dein Name fällt", true);
	private final TextSetting words = text("words", "Auch bei diesen Wörtern", "", "zum Beispiel admin, tpa");

	public CustomChatModule() {
		super("custom_chat", "Custom Chat", Category.RENDER, "Chat mit Uhrzeit, ohne grauen Kasten und mit Hinweis auf deinen Namen.");
	}

	public Component change(Component message) {
		if (!isEnabled()) {
			return message;
		}
		MutableComponent result = Component.empty();
		if (time.on()) {
			result.append(Component.literal(LocalTime.now().format(seconds.on() ? LONG : CLOCK) + "  ").withColor(0x8A8DA3));
		}
		Minecraft client = Minecraft.getInstance();
		String text = message.getString().replaceFirst("^<[^>]*>", "");
		String lower = text.toLowerCase(Locale.ROOT);
		if (mentions.on() && client.player != null && (text.contains(client.player.getGameProfile().name())
				|| Arrays.stream(words.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(word -> !word.isBlank() && lower.contains(word.trim())))) {
			if (sound.on()) {
				SoundFx.menu("on");
			}
			result.append(Component.literal("» ").withColor(ThemeManager.primary() & 0xFFFFFF));
		}
		return result.append(message);
	}

	public boolean hidesBackground() {
		return isEnabled() && noBackground.on();
	}
}
