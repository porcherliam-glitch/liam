package de.novaclient.ui.skin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import de.novaclient.Modules;
import de.novaclient.feature.misc.Friends;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** The list of players in the style of the client: heads, ping as a number, friends with a heart. */
public final class TabList {
	private static final int ROWS = 20;
	private static final Anim OPEN = new Anim(0);
	private static long lastFrame = -10;
	private static float[] area = new float[4];

	private TabList() {
	}

	/** True for a place on the screen, in real pixels, that lies under the open list. */
	public static boolean covers(float[] place) {
		return AnimationManager.frame() - lastFrame <= 2 && place[0] < area[0] + area[2] && place[0] + place[2] > area[0] && place[1] < area[1] + area[3] && place[1] + place[3] > area[1];
	}

	/** Returns false if the game should draw its own list. */
	public static boolean render(GuiGraphics graphics, int screenWidth, List<PlayerInfo> players, Function<PlayerInfo, Component> names, Component header, Component footer, Scoreboard scoreboard, Objective objective) {
		if (!Modules.GUI_THEME.players()) {
			return false;
		}
		try {
			draw(graphics, screenWidth, players, names, header, footer, scoreboard, objective);
			return true;
		} catch (RuntimeException exception) {
			Skin.failed(exception);
			return false;
		}
	}

	private static int ping(int latency) {
		return latency < 0 ? ThemeManager.FAINT : latency < 90 ? ThemeManager.SUCCESS : latency < 200 ? ThemeManager.WARNING : ThemeManager.ERROR;
	}

	private static void draw(GuiGraphics graphics, int screenWidth, List<PlayerInfo> players, Function<PlayerInfo, Component> names, Component header, Component footer, Scoreboard scoreboard, Objective objective) {
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		if (AnimationManager.frame() - lastFrame > 2) {
			OPEN.set(0);
		}
		lastFrame = AnimationManager.frame();
		float open = Anim.easeOut(OPEN.to(1, Anim.FAST));
		List<FormattedCharSequence> above = header == null || header.getString().isBlank() ? List.of() : font.split(header, screenWidth - 60);
		List<FormattedCharSequence> below = footer == null || footer.getString().isBlank() ? List.of() : font.split(footer, screenWidth - 60);
		boolean hearts = objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;
		List<Component> shown = new ArrayList<>();
		List<Component> scores = new ArrayList<>();
		int nameWidth = 60;
		int scoreWidth = 0;
		for (PlayerInfo player : players) {
			Component name = names.apply(player);
			shown.add(name);
			nameWidth = Math.max(nameWidth, font.width(name));
			ReadOnlyScoreInfo info = objective == null ? null : scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(player.getProfile()), objective);
			Component score = info == null || player.getGameMode() == GameType.SPECTATOR ? null
					: hearts ? Component.literal(String.valueOf(info.value())) : ReadOnlyScoreInfo.safeFormatValue(info, objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT));
			scores.add(score);
			scoreWidth = score == null ? scoreWidth : Math.max(scoreWidth, font.width(score) + (hearts ? 10 : 0) + 6);
		}
		int columns = Math.max(1, (players.size() + ROWS - 1) / ROWS);
		int rows = Math.max(1, (players.size() + columns - 1) / columns);
		float row = Mth.clamp((graphics.guiHeight() - 92 - (above.size() + below.size()) * 9) / (float) rows, 9, 13);
		int column = Math.min(nameWidth + scoreWidth + 56, (screenWidth - 40) / columns - 4);
		float inner = Math.max(150, columns * (column + 4) - 4);
		for (List<FormattedCharSequence> lines : List.of(above, below)) {
			for (FormattedCharSequence line : lines) {
				inner = Math.max(inner, font.width(line));
			}
		}
		float width = inner + 20;
		float left = (screenWidth - width) / 2F;
		float top = 8 - (1 - open) * 8;
		float height = 30 + above.size() * 9 + (above.isEmpty() ? 0 : 5) + rows * row + 7 + (below.isEmpty() ? 0 : below.size() * 9 + 6);
		float pixels = (float) client.getWindow().getGuiScale();
		area = new float[] {left * pixels, top * pixels, width * pixels, height * pixels};
		Canvas canvas = Skin.begin(graphics);
		canvas.save();
		canvas.opacity(open);
		Skin.window(canvas, left, top, width, height);
		Glow.aurora(canvas, left, top, width, height, 6, 0.8F);
		float middle = top + 14;
		canvas.iconGradient(Icon.LOGO, left + 17, middle, 15, Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.3F), Skin.accent(1));
		ServerData server = client.getCurrentServer();
		canvas.textCentered(UiFont.SEMIBOLD, 9.5F, UiFont.SEMIBOLD.fit(server == null ? "Einzelspieler" : server.name, 9.5F, width - 110), left + 29, middle, 0xFFFFFFFF);
		PlayerInfo self = client.player == null ? null : client.player.connection.getPlayerInfo(client.player.getUUID());
		String count = players.size() == 1 ? "1 Spieler" : players.size() + " Spieler";
		canvas.textRight(UiFont.MEDIUM, 8, count + (self == null || server == null ? "" : "  ·  " + self.getLatency() + " ms"), left + width - 11, middle, ThemeManager.MUTED);
		canvas.gradientX(left + 10, top + 25, width - 20, canvas.hairline(), 0, Colors.fade(Skin.accent(0), 0.7F), 0x10FFFFFF);
		float listTop = top + 30 + above.size() * 9 + (above.isEmpty() ? 0 : 5);
		float listLeft = left + (width - columns * (column + 4) + 4) / 2;
		for (int i = 0; i < players.size(); i++) {
			PlayerInfo player = players.get(i);
			float x = listLeft + i / rows * (column + 4);
			float y = listTop + i % rows * row;
			float high = row - 1.4F;
			boolean own = player == self;
			boolean friend = Modules.FRIENDS.isEnabled() && Friends.contains(player.getProfile().name());
			canvas.rect(x, y, column, high, 3, own ? Colors.fade(Skin.accent(0), 0.24F) : friend ? Colors.fade(ThemeManager.SUCCESS, 0.13F) : i % rows % 2 == 0 ? 0x12FFFFFF : 0x0AFFFFFF);
			if (own || friend) {
				canvas.rect(x, y + 1.5F, 1.2F, high - 3, 0.6F, own ? Skin.accent(0) : ThemeManager.SUCCESS);
			}
			canvas.face(player.getSkin(), x + 4, y + (high - 8) / 2, 8);
			if (friend) {
				canvas.icon("heart", x + 12, y + high / 2 + 3, 5, 0xFFFF5C7A);
			}
			int tint = ping(player.getLatency());
			String latency = player.getLatency() < 0 ? "?" : String.valueOf(player.getLatency());
			canvas.textRight(UiFont.SEMIBOLD, 7, latency, x + column - 13, y + high / 2, tint);
			for (int bar = 0; bar < 4; bar++) {
				boolean full = player.getLatency() >= 0 && player.getLatency() < new int[] {1000, 300, 150, 80}[bar];
				float tall = 2 + bar * 1.4F;
				canvas.rect(x + column - 11 + bar * 2.2F, y + high / 2 + 3 - tall, 1.5F, tall, 0.5F, full || bar == 0 ? tint : 0x30FFFFFF);
			}
			if (scores.get(i) != null && hearts) {
				canvas.icon("heart", x + column - 33 - font.width(scores.get(i)), y + high / 2, 6.5F, 0xFFFF5566);
			}
		}
		canvas.restore();
		canvas.end();
		int alpha = Math.round(open * 255) << 24;
		if (alpha >>> 24 < 8) {
			return;
		}
		float line = top + 30;
		for (FormattedCharSequence text : above) {
			graphics.drawString(font, text, Math.round((screenWidth - font.width(text)) / 2F), Math.round(line), alpha | 0xFFFFFF);
			line += 9;
		}
		for (int i = 0; i < players.size(); i++) {
			int x = Math.round(listLeft + i / rows * (column + 4));
			int y = Math.round(listTop + i % rows * row + (row - 1.4F - 8) / 2 + 0.3F);
			boolean spectator = players.get(i).getGameMode() == GameType.SPECTATOR;
			graphics.drawString(font, shown.get(i), x + 16, y, (spectator ? alpha >>> 1 & 0xFF000000 : alpha) | 0xFFFFFF);
			if (scores.get(i) != null) {
				graphics.drawString(font, scores.get(i), x + column - 28 - font.width(scores.get(i)), y, alpha | 0xFFFFFF);
			}
		}
		line = listTop + rows * row + 5;
		for (FormattedCharSequence text : below) {
			graphics.drawString(font, text, Math.round((screenWidth - font.width(text)) / 2F), Math.round(line), alpha | 0xFFFFFF);
			line += 9;
		}
	}
}
