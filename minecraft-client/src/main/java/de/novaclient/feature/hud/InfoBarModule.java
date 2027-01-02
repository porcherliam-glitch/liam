package de.novaclient.feature.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.ServerClock;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** The bar at the top: NOVA logo and whatever else is wanted. */
public final class InfoBarModule extends HudModule {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final float SIZE = 11.5F;
	private static final float LOGO = 76;

	/** @param color 0 for the usual gray */
	private record Part(String icon, String text, int color) {
	}

	private final ModeSetting form = mode("form", "Form", "Leiste", "Einzelne Kapseln", "Nur Logo");
	private final BoolSetting icons = bool("icons", "Symbole zeigen", true);
	private final BoolSetting fps = bool("fps", "FPS", true);
	private final BoolSetting ping = bool("ping", "Ping", true);
	private final BoolSetting tps = bool("tps", "Tempo des Servers (TPS)", false);
	private final BoolSetting server = bool("server", "Server", true);
	private final BoolSetting player = bool("player", "Spielername", false);
	private final BoolSetting time = bool("time", "Uhrzeit", true);
	private final Anim wide = new Anim(0);

	public InfoBarModule() {
		super("info_bar", "Info-Leiste", "NOVA-Logo mit FPS, Ping, Server, Name und Uhrzeit.", 0.5, 0.012, true);
	}

	private float partWidth(Part part) {
		return (float) Math.ceil(UiFont.SEMIBOLD.width(part.text, SIZE) / 4) * 4 + (icons.on() ? 16 : 0);
	}

	private float gap() {
		return form.index() == 1 ? 21 : 18;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		float width = LOGO + 3;
		for (Part part : parts(client)) {
			width += partWidth(part) + gap();
		}
		if (wide.get() == 0) {
			wide.set(width);
		}
		return wide.glide(width, Anim.NORMAL);
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 30;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		boolean capsules = form.index() == 1;
		List<Part> parts = parts(client);
		if (capsules) {
			plate(canvas, 0, 0, LOGO, height, 15);
		} else {
			plate(canvas, 0, 0, width, height, 11);
		}
		float middle = height / 2;
		// Light that wanders through the logo
		float shine = AnimationManager.enabled() ? AnimationManager.time() * 0.35F % 1 * 3 - 1 : -1;
		canvas.shadow(12, middle - 7, 14, 14, 7, 10, Colors.fade(ThemeManager.accent(0), 0.45F));
		canvas.iconGradient(Icon.LOGO, 19, middle, 19, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F), ThemeManager.accent(1));
		int near = Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, Mth.clamp(1 - Math.abs(shine - 0.1F) * 2.2F, 0.35F, 1));
		int far = Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, Mth.clamp(1 - Math.abs(shine - 0.9F) * 2.2F, 0.35F, 1));
		canvas.textGradient(UiFont.SEMIBOLD, 13, "NOVA", 32, middle + UiFont.SEMIBOLD.capHeight(13) / 2, 0.9F, near, far);
		float x = LOGO + (capsules ? 4 : 1);
		for (Part part : parts) {
			float partWidth = partWidth(part);
			if (capsules) {
				plate(canvas, x, 0, partWidth + gap() - 4, height, 15);
			} else {
				canvas.gradientY(x, middle - 9, 1, 9, 0, 0x00FFFFFF, 0x34FFFFFF);
				canvas.gradientY(x, middle, 1, 9, 0, 0x34FFFFFF, 0x00FFFFFF);
			}
			float at = x + (capsules ? (gap() - 4) / 2 : gap() / 2);
			if (icons.on()) {
				canvas.icon(part.icon, at + 5, middle, 12, part.color == 0 ? Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F) : part.color);
				at += 16;
			}
			canvas.textCentered(UiFont.SEMIBOLD, SIZE, part.text, at, middle, 0xFFE0E1EC);
			x += partWidth + gap();
		}
	}

	private List<Part> parts(Minecraft client) {
		List<Part> parts = new ArrayList<>();
		if (form.index() == 2) {
			return parts;
		}
		if (fps.on()) {
			int value = client.getFps();
			parts.add(new Part("activity", Modules.FAKE_FPS.change(value) + " FPS", value < 30 ? ThemeManager.ERROR : value < 60 ? ThemeManager.WARNING : 0));
		}
		if (ping.on()) {
			int value = ServerInfoModule.ping(client);
			parts.add(new Part("wifi-high", value + " ms", value > 220 ? ThemeManager.ERROR : value > 110 ? ThemeManager.WARNING : 0));
		}
		if (tps.on()) {
			float value = ServerClock.tps();
			parts.add(new Part("circle-gauge", String.format(Locale.GERMANY, "%.1f TPS", value).replace(",0", ""), value < 12 ? ThemeManager.ERROR : value < 17 ? ThemeManager.WARNING : 0));
		}
		if (server.on()) {
			parts.add(new Part("server", ServerInfoModule.address(client), 0));
		}
		if (player.on()) {
			parts.add(new Part("user-round", client.getUser().getName(), 0));
		}
		if (time.on()) {
			parts.add(new Part("clock-3", LocalTime.now().format(TIME), 0));
		}
		return parts;
	}
}
