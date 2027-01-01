package de.novaclient.feature.finder;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import de.novaclient.NovaClient;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Watches who is around. */
public final class PlayerScannerModule extends Module implements WorldEffect {
	public enum Kind {
		SCANNER("player_scanner", "Player Scanner", "Meldet jeden Spieler, der in deine Nähe kommt."),
		DEEP("deep_players", "Deep Player Finder", "Markiert Spieler tief unter der Erde, dort sind oft Basen."),
		ALERT("base_alert", "Base Alert", "Schlägt Alarm, wenn jemand deiner Basis zu nahe kommt.");

		private final String id;
		private final String title;
		private final String description;

		Kind(String id, String title, String description) {
			this.id = id;
			this.title = title;
			this.description = description;
		}
	}

	private final Kind kind;
	private final NumberSetting depth;
	private final NumberSetting radius;
	private final TextSetting base;
	private final BoolSetting sound = bool("sound", "Ton", true);
	private final ThemedColor color;
	private final Set<UUID> known = new HashSet<>();

	public PlayerScannerModule(Kind kind) {
		super(kind.id, kind.title, kind == Kind.ALERT ? Category.BOTS : Category.FINDER, kind.description);
		this.kind = kind;
		depth = kind == Kind.DEEP ? number("depth", "Unter Höhe (Y)", 20, -60, 60, 5) : null;
		radius = kind == Kind.ALERT ? number("radius", "Umkreis der Basis", 60, 10, 200, 10) : null;
		base = kind == Kind.ALERT ? text("base", "Mitte der Basis (X Y Z)", "", "Knopf unten benutzen") : null;
		if (kind == Kind.ALERT) {
			action("here", "Basis ist hier", () -> {
				Minecraft client = Minecraft.getInstance();
				if (client.player != null) {
					base.set(client.player.getBlockX() + " " + client.player.getBlockY() + " " + client.player.getBlockZ());
					NovaClient.config().changed();
				}
			});
		}
		color = themedColor();
	}

	@Override
	protected void onDisable(Minecraft client) {
		known.clear();
	}

	private boolean counts(Minecraft client, Player player) {
		if (player == client.player || Targets.isFriend(player) || player.getId() < 0 && kind != Kind.DEEP) {
			return false;
		}
		return switch (kind) {
			case SCANNER -> true;
			case DEEP -> player.getY() < depth.get();
			case ALERT -> {
				String[] parts = base.get().trim().split("\\s+");
				try {
					yield parts.length == 3 && player.position()
							.distanceTo(new Vec3(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2]))) < radius.get();
				} catch (NumberFormatException exception) {
					yield false;
				}
			}
		};
	}

	/** For the test. */
	public int count() {
		return known.size();
	}

	@Override
	public void onTick(Minecraft client) {
		Set<UUID> now = new HashSet<>();
		for (Player player : client.level.players()) {
			if (counts(client, player)) {
				now.add(player.getUUID());
				if (!known.contains(player.getUUID())) {
					String text = Math.round(player.distanceTo(client.player)) + " m entfernt, Höhe " + player.getBlockY();
					if (kind == Kind.ALERT) {
						Toasts.error(name(), player.getGameProfile().name() + " ist an deiner Basis");
					} else {
						Toasts.success(player.getGameProfile().name(), text);
					}
					if (sound.on()) {
						SoundFx.play(kind == Kind.ALERT ? "hit.bell" : "hit.pling", 0.8F, 1);
					}
				}
			}
		}
		known.clear();
		known.addAll(now);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (kind == Kind.SCANNER) {
			return;
		}
		canvas.throughWalls(true);
		for (Player player : client.level.players()) {
			if (counts(client, player)) {
				Vec3 at = player.getPosition(partialTick);
				canvas.box(player.getBoundingBox().move(at.subtract(player.position())), color.argb(), 0.15F, 0.02F);
				canvas.tracer(at.add(0, 1, 0), 1, color.argb());
				canvas.label(at.add(0, 2.7, 0), player.getGameProfile().name(), "Höhe " + player.getBlockY() + ", " + Math.round(canvas.distance(at.x, at.y, at.z)) + " m", color.argb());
			}
		}
	}
}
