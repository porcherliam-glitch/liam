package de.novaclient.feature.render;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.skin.Skin;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A chat on dark glass whose messages glide in. Two mixins ask this module. */
public final class CustomChatModule extends Module {
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("HH:mm:ss");
	private final ModeSetting plate = mode("plate", "Hintergrund", "Dunkles Glas", "Ohne", "Wie Minecraft");
	private final NumberSetting opacity = number("opacity", "Deckkraft (%)", 62, 10, 100, 2);
	private final BoolSetting slide = bool("slide", "Neue Nachrichten gleiten hinein", true);
	private final BoolSetting stack = bool("stack", "Gleiche Nachrichten zusammenfassen (x3)", true);
	private final BoolSetting longer = bool("longer", "Viel längerer Verlauf (1000 Zeilen)", true);
	private final BoolSetting bars = bool("bars", "Graue Striche links ausblenden", true);
	private final BoolSetting time = bool("time", "Uhrzeit vor Nachrichten", true);
	private final BoolSetting seconds = bool("seconds", "Mit Sekunden", false);
	private final BoolSetting mentions = bool("mentions", "Dein Name leuchtet", true);
	private final BoolSetting sound = bool("sound", "Ton, wenn dein Name fällt", true);
	private final TextSetting words = text("words", "Auch bei diesen Wörtern", "", "zum Beispiel admin, tpa");
	private final TextSetting hide = text("hide", "Nachrichten mit diesen Wörtern ausblenden", "", "zum Beispiel Werbung, Shop");
	private final Anim moved = new Anim(0);
	private String last = "";
	private int repeated = 1;
	private long lastTime;

	public CustomChatModule() {
		super("custom_chat", "Custom Chat", Category.RENDER, "Chat auf dunklem Glas: Nachrichten gleiten hinein, gleiche werden zusammengefasst, dein Name leuchtet.");
		opacity.showIf(() -> plate.index() == 0);
		seconds.showIf(time::on);
		sound.showIf(mentions::on);
		words.showIf(mentions::on);
	}

	private static boolean containsOne(String text, String list) {
		return Arrays.stream(list.toLowerCase(Locale.ROOT).split(",")).anyMatch(word -> !word.isBlank() && text.contains(word.trim()));
	}

	/** True for messages nobody wants to read. */
	public boolean hides(Component message) {
		return isEnabled() && !hide.get().isBlank() && containsOne(message.getString().toLowerCase(Locale.ROOT), hide.get());
	}

	/** How often this message came in a row, this one included. One means that it is new. */
	public int count(Component message) {
		if (!isEnabled() || !stack.on()) {
			return 1;
		}
		String text = message.getString();
		long now = System.currentTimeMillis();
		repeated = text.equals(last) && now - lastTime < 60_000 ? repeated + 1 : 1;
		last = text;
		lastTime = now;
		return repeated;
	}

	public Component change(Component message, int count) {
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
		if (mentions.on() && client.player != null && (text.contains(client.player.getGameProfile().name()) || containsOne(lower, words.get()))) {
			if (sound.on() && count == 1) {
				SoundFx.play("hit.bell", 0.6F, 1.3F);
			}
			result.append(Component.literal("» ").withColor(ThemeManager.primary() & 0xFFFFFF));
		}
		result.append(message);
		if (count > 1) {
			result.append(Component.literal("  x" + count).withColor(Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.3F) & 0xFFFFFF));
		}
		if (count == 1) {
			moved.set(1);
		}
		return result;
	}

	/** True if the gray boxes of the game must go. */
	public boolean hidesBackground() {
		return isEnabled() && plate.index() != 2;
	}

	public boolean hidesBars() {
		return isEnabled() && bars.on();
	}

	public int history() {
		return isEnabled() && longer.on() ? 1000 : 100;
	}

	/** How far the lines still have to move up, 0 to 1. Called once per picture. */
	public float slide() {
		return isEnabled() && slide.on() ? Anim.easeOut(moved.to(0, 9)) : 0;
	}

	/** The glass behind all lines that can be seen. */
	public void plate(GuiGraphics graphics, int width, int bottom, int high, float visible) {
		if (isEnabled() && plate.index() == 0 && high > 0) {
			Skin.chat(graphics, -4, bottom - high, width + 12, high, visible * opacity.asFloat() / 100);
		}
	}
}
