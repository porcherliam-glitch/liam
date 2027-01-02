package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;

/** Players of the list whose rank sounds like the team of the server. */
public final class StaffListModule extends ListHudModule {
	private final TextSetting words = text("words", "Wörter im Rang", "owner, admin, mod, helper, staff, builder, team", "admin, mod, helper");

	private final BoolSetting tell = bool("tell", "Melden, wenn jemand kommt oder geht", true);
	private Set<String> online;

	public StaffListModule() {
		super("staff_list", "Staff List", "Team online", "Zeigt Team-Mitglieder aus der Spielerliste (Owner, Admin, Mod ...) und meldet, wenn sie kommen oder gehen.", 0.992, 0.62);
		defaults(false, NO_KEY);
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		if (client.getConnection() == null) {
			return rows;
		}
		List<String> wanted = Arrays.stream(words.get().toLowerCase(Locale.ROOT).split(",")).map(String::trim).filter(word -> !word.isEmpty()).toList();
		for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
			String name = info.getProfile().name();
			String shown = client.gui.getTabList().getNameForDisplay(info).getString().toLowerCase(Locale.ROOT).replace(name.toLowerCase(Locale.ROOT), "");
			wanted.stream().filter(shown::contains).findFirst().ifPresent(word -> rows.add(new Row(name, word, true, info.getSkin(), -1, color(word))));
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Alex", "admin", true, "user-star", -1, color("admin")), new Row("Steve", "helper", true, "user-star", -1, color("helper")));
	}

	/** The same rank always has the same color. */
	private static int color(String word) {
		return switch (word) {
			case "owner" -> 0xFFFF5D6C;
			case "admin" -> 0xFFFF8A4C;
			case "mod" -> 0xFF5CC8FF;
			case "helper" -> 0xFF62E39B;
			default -> Mth.hsvToRgb((word.hashCode() & 0xFF) / 255F, 0.5F, 1) | 0xFF000000;
		};
	}

	@Override
	protected void onDisable(Minecraft client) {
		online = null;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.tickCount % 20 != 0) {
			return;
		}
		Set<String> now = new HashSet<>();
		rows(client).forEach(row -> now.add(row.name()));
		if (tell.on() && online != null) {
			now.stream().filter(name -> !online.contains(name)).forEach(name -> Toasts.error(name(), name + " ist jetzt online"));
			online.stream().filter(name -> !now.contains(name)).forEach(name -> Toasts.success(name(), name + " ist nicht mehr da"));
		}
		online = now;
	}
}
