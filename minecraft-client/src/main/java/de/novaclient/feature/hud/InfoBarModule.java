package de.novaclient.feature.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** The bar at the top: NOVA logo and whatever else is wanted. */
public final class InfoBarModule extends HudModule {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final float SIZE = 11.5F;
	private static final float GAP = 17;
	private static final float LOGO = 72;

	private final BoolSetting fps = bool("fps", "FPS", true);
	private final BoolSetting ping = bool("ping", "Ping", true);
	private final BoolSetting server = bool("server", "Server", true);
	private final BoolSetting player = bool("player", "Spielername", false);
	private final BoolSetting time = bool("time", "Uhrzeit", true);

	public InfoBarModule() {
		super("info_bar", "Info-Leiste", "NOVA-Logo mit FPS, Ping, Server, Name und Uhrzeit.", 0.5, 0.012, true);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		float width = LOGO + 5;
		for (String part : parts(client)) {
			width += partWidth(part) + GAP;
		}
		return width;
	}

	private static float partWidth(String part) {
		return (float) Math.ceil(UiFont.MEDIUM.width(part, SIZE) / 4) * 4;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 28;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 9);
		canvas.iconGradient(Icon.LOGO, 18, height / 2, 18, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F), ThemeManager.accent(1));
		canvas.textGradient(UiFont.SEMIBOLD, 12.5F, "NOVA", 31, height / 2 + UiFont.SEMIBOLD.capHeight(12.5F) / 2, 0.8F,
				0xFFFFFFFF, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.4F));
		float x = LOGO + 6;
		for (String part : parts(client)) {
			canvas.rect(x, height / 2 - 5, 1, 10, 0, ThemeManager.LINE_STRONG);
			canvas.textCentered(UiFont.MEDIUM, SIZE, part, x + GAP / 2 + 1, height / 2, 0xFFD6D7E3);
			x += partWidth(part) + GAP;
		}
	}

	private List<String> parts(Minecraft client) {
		List<String> parts = new ArrayList<>();
		if (fps.on()) {
			parts.add(client.getFps() + " FPS");
		}
		if (ping.on()) {
			parts.add(ServerInfoModule.ping(client) + " ms");
		}
		if (server.on()) {
			parts.add(ServerInfoModule.address(client));
		}
		if (player.on()) {
			parts.add(client.getUser().getName());
		}
		if (time.on()) {
			parts.add(LocalTime.now().format(TIME));
		}
		return parts;
	}
}
