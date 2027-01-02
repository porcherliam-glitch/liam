package de.novaclient.feature.misc;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

/** Hides your name on your own screen, for videos and streams. */
public final class NameProtectModule extends Module {
	private final ModeSetting alias;
	private final TextSetting text;
	private final ModeSetting paint;
	private final BoolSetting bold;
	private final BoolSetting others;
	private final Map<String, String> numbers = new LinkedHashMap<>();

	/** @param free with a text of your own instead of a few words */
	public NameProtectModule(boolean free) {
		super(free ? "name_changer" : "name_protect", free ? "Name Changer" : "Name Protect", Category.MISC,
				free ? "Zeigt dir einen eigenen Namen in Chat und Spielerliste, auch mit Farbverlauf (nur auf deinem Bildschirm)."
						: "Ersetzt deinen Namen und auf Wunsch alle anderen in Chat und Spielerliste (nur auf deinem Bildschirm).");
		alias = free ? null : mode("alias", "Anzeigen als", "Du", "Spieler", "NOVA", "Niemand");
		text = free ? text("name", "Dein Name", "", "zum Beispiel xX_Nova_Xx") : null;
		paint = free ? mode("paint", "Farbe", "Wie vom Server", "Verlauf in deiner Farbe", "Regenbogen", "Gold", "Eis", "Feuer") : null;
		bold = free ? bool("bold", "Fett", false) : null;
		others = free ? null : bool("others", "Andere Spieler auch verstecken (Spieler 1, 2, 3 …)", false);
	}

	private String shown() {
		return alias != null ? alias.get() : text.get();
	}

	/** Everybody keeps the same number as long as the game runs. */
	private String number(String name) {
		return numbers.computeIfAbsent(name, key -> "Spieler " + (numbers.size() + 1));
	}

	private static int mix(float share, int... colors) {
		float place = Mth.clamp(share, 0, 0.999F) * (colors.length - 1);
		return Colors.mix(colors[(int) place], colors[(int) place + 1], place - (int) place);
	}

	private MutableComponent painted(Style style) {
		String name = shown();
		if (paint == null || paint.index() == 0) {
			return Component.literal(name).withStyle(bold != null && bold.on() ? style.withBold(true) : style);
		}
		MutableComponent result = Component.empty();
		float time = AnimationManager.time() * 0.35F;
		for (int i = 0; i < name.length(); i++) {
			float share = i / (float) Math.max(1, name.length() - 1);
			// Runs there and back, so that there is no edge in the moving colors
			float wave = 1 - Math.abs((share * 0.8F + time) % 2 - 1);
			int color = switch (paint.index()) {
				case 1 -> Colors.mix(ThemeManager.primary(), ThemeManager.secondary(), wave);
				case 2 -> Colors.fromHsv((share * 0.7F + time * 0.5F) % 1, 0.62F, 1, 1);
				case 3 -> mix(wave, 0xFFB8801F, 0xFFFFE08A, 0xFFFFF6D0);
				case 4 -> mix(wave, 0xFF3A9BFF, 0xFF9CE8FF, 0xFFFFFFFF);
				default -> mix(wave, 0xFFE32A12, 0xFFFF8A1F, 0xFFFFE36B);
			};
			result.append(Component.literal(String.valueOf(name.charAt(i))).withStyle(style.withColor(color & 0xFFFFFF).withBold(bold.on() ? Boolean.TRUE : style.isBold())));
		}
		return result;
	}

	public Component change(Component message) {
		if (!isEnabled()) {
			return message;
		}
		Minecraft client = Minecraft.getInstance();
		String name = client.getUser().getName();
		String whole = message.getString();
		Map<String, String> found = new LinkedHashMap<>();
		if (!shown().isBlank() && whole.contains(name)) {
			found.put(name, null);
		}
		if (others != null && others.on() && client.getConnection() != null) {
			for (PlayerInfo player : client.getConnection().getOnlinePlayers()) {
				String other = player.getProfile().name();
				if (!other.equals(name) && other.length() > 2 && whole.contains(other)) {
					found.put(other, number(other));
				}
			}
		}
		if (found.isEmpty()) {
			return message;
		}
		MutableComponent result = Component.empty();
		message.visit((style, part) -> {
			append(result, style, part, found);
			return Optional.empty();
		}, message.getStyle());
		return result;
	}

	/** Cuts a text at the first name that appears in it and goes on with the rest. */
	private void append(MutableComponent result, Style style, String part, Map<String, String> found) {
		String rest = part;
		while (!rest.isEmpty()) {
			int first = -1;
			String match = null;
			for (String name : found.keySet()) {
				int at = rest.indexOf(name);
				if (at >= 0 && (first < 0 || at < first || at == first && name.length() > match.length())) {
					first = at;
					match = name;
				}
			}
			if (match == null) {
				break;
			}
			if (first > 0) {
				result.append(Component.literal(rest.substring(0, first)).withStyle(style));
			}
			result.append(found.get(match) == null ? painted(style) : Component.literal(found.get(match)).withStyle(style));
			rest = rest.substring(first + match.length());
		}
		if (!rest.isEmpty()) {
			result.append(Component.literal(rest).withStyle(style));
		}
	}
}
