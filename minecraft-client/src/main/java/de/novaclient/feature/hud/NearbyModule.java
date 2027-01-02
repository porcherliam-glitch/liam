package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Everyone close to you, the nearest first. */
public final class NearbyModule extends ListHudModule {
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final BoolSetting health = bool("health", "Leben zeigen", true);
	private final BoolSetting direction = bool("direction", "Richtung zeigen", true);
	private final BoolSetting friends = bool("friends", "Freunde zeigen", true);
	private final BoolSetting warn = bool("warn", "Melden, wenn jemand neu dazukommt", false);
	private final Set<UUID> known = new HashSet<>();

	public NearbyModule() {
		super("nearby", "Spieler in der Nähe", "In der Nähe", "Spieler um dich mit Kopf, Leben, Entfernung und Richtung.", 0.992, 0.16);
		defaults(false, NO_KEY);
	}

	@Override
	protected void onDisable(Minecraft client) {
		known.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		Set<UUID> now = new HashSet<>();
		for (Player player : client.level.players()) {
			if (player != client.player && player.distanceTo(client.player) <= range.get()) {
				now.add(player.getUUID());
				if (warn.on() && !known.contains(player.getUUID()) && !Targets.isFriend(player)) {
					Toasts.error(name(), player.getGameProfile().name() + " ist " + Math.round(player.distanceTo(client.player)) + " m entfernt");
				}
			}
		}
		known.clear();
		known.addAll(now);
	}

	/** An arrow seen from where you look. */
	private static String arrow(Minecraft client, Player player) {
		double angle = Math.toDegrees(Math.atan2(player.getZ() - client.player.getZ(), player.getX() - client.player.getX())) - 90 - client.player.getYRot();
		String[] arrows = {"↑", "→", "↓", "←"};
		return arrows[Math.floorMod((int) Math.round(Mth.wrapDegrees(angle) / 90), 4)];
	}

	@Override
	protected List<Row> rows(Minecraft client) {
		List<Row> rows = new ArrayList<>();
		if (client.level == null || client.player == null) {
			return rows;
		}
		client.level.players().stream().filter(player -> player != client.player && player.distanceTo(client.player) <= range.get() && (friends.on() || !Targets.isFriend(player)))
				.sorted(Comparator.comparingDouble(player -> player.distanceToSqr(client.player))).forEach(player -> {
					float share = Mth.clamp(player.getHealth() / player.getMaxHealth(), 0, 1);
					String text = (health.on() ? Math.round(player.getHealth()) + " HP  " : "") + Math.round(player.distanceTo(client.player)) + " m" + (direction.on() ? " " + arrow(client, player) : "");
					rows.add(new Row(player.getGameProfile().name(), text, !Targets.isFriend(player), player.getSkin(), health.on() ? share : -1, Targets.isFriend(player) ? ThemeManager.SUCCESS : health(share)));
				});
		return rows;
	}

	@Override
	protected List<Row> previewRows() {
		return List.of(new Row("Alex", "18 HP  12 m →", true, "user-round", 0.9F, ThemeManager.SUCCESS), new Row("Steve", "7 HP  34 m ↑", true, "user-round", 0.35F, ThemeManager.WARNING));
	}
}
