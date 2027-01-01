package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import de.novaclient.setting.TextSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Players of the list whose rank sounds like the team of the server. */
public final class StaffListModule extends ListHudModule {
	private final TextSetting words = text("words", "Wörter im Rang", "owner, admin, mod, helper, staff, builder, team", "admin, mod, helper");

	public StaffListModule() {
		super("staff_list", "Staff List", "Team online", "Zeigt Team-Mitglieder aus der Spielerliste (Owner, Admin, Mod ...).", Icon.PLAYER, 0.992, 0.42);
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
			wanted.stream().filter(shown::contains).findFirst().ifPresent(word -> rows.add(new Row(name, word, true)));
		}
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Alex", "admin", true), new Row("Steve", "helper", true));
	}
}
