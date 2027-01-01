package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import de.novaclient.ui.render.Icon;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;

/** Everyone close to you, the nearest first. */
public final class NearbyModule extends ListHudModule {
	public NearbyModule() {
		super("nearby", "Spieler in der Nähe", "In der Nähe", "Liste der Spieler um dich mit Leben und Entfernung.", Icon.PLAYER, 0.992, 0.16);
		defaults(false, NO_KEY);
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		if (client.level == null) {
			return rows;
		}
		client.level.players().stream().filter(player -> player != client.player).sorted(Comparator.comparingDouble(player -> player.distanceToSqr(client.player))).limit(8)
				.forEach(player -> rows.add(new Row(player.getGameProfile().name(), Math.round(player.getHealth()) + " HP  " + Math.round(player.distanceTo(client.player)) + " m",
						!Targets.isFriend(player))));
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Alex", "18 HP  12 m", true), new Row("Steve", "20 HP  34 m", false));
	}
}
