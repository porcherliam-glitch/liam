package de.novaclient.feature.misc;

import java.util.Optional;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Hides your name on your own screen, for videos and streams. */
public final class NameProtectModule extends Module {
	private final ModeSetting alias;
	private final TextSetting text;

	/** @param free with a text of your own instead of a few words */
	public NameProtectModule(boolean free) {
		super(free ? "name_changer" : "name_protect", free ? "Name Changer" : "Name Protect", Category.MISC,
				free ? "Zeigt dir einen eigenen Namen in Chat und Spielerliste (nur auf deinem Bildschirm)."
						: "Ersetzt deinen Namen in Chat und Spielerliste (nur auf deinem Bildschirm).");
		alias = free ? null : mode("alias", "Anzeigen als", "Du", "Spieler", "NOVA", "Niemand");
		text = free ? text("name", "Dein Name", "", "zum Beispiel xX_Nova_Xx") : null;
	}

	private String shown() {
		return alias != null ? alias.get() : text.get();
	}

	public Component change(Component message) {
		Minecraft client = Minecraft.getInstance();
		String name = client.getUser().getName();
		if (!isEnabled() || shown().isBlank() || !message.getString().contains(name)) {
			return message;
		}
		MutableComponent result = Component.empty();
		message.visit((style, part) -> {
			result.append(Component.literal(part.replace(name, shown())).withStyle(style));
			return Optional.empty();
		}, message.getStyle());
		return result;
	}
}
