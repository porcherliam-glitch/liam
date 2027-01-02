package de.novaclient.feature.finder;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import de.novaclient.NovaClient;
import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Watches who is around. */
public final class PlayerScannerModule extends Module implements WorldEffect, ScreenOverlay {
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
	private final BoolSetting gear = bool("gear", "Ausrüstung dazusagen", true);
	private final BoolSetting pointer = bool("pointer", "Pfeil zum nächsten", true);
	private final BoolSetting leave = bool("leave", "Auch melden, wenn jemand wieder weg ist", false);
	private final Map<UUID, String> names = new HashMap<>();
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
				Vec3 middle = middle();
				yield middle != null && player.position().distanceTo(middle) < radius.get();
			}
		};
	}

	/** The place that is being guarded, or null. */
	private Vec3 middle() {
		String[] parts = base.get().trim().split("\\s+");
		try {
			return parts.length == 3 ? new Vec3(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2])) : null;
		} catch (NumberFormatException exception) {
			return null;
		}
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
					names.put(player.getUUID(), player.getGameProfile().name());
					String text = Math.round(player.distanceTo(client.player)) + " m entfernt, Höhe " + player.getBlockY() + (gear.on() ? gear(player) : "");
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
		if (leave.on()) {
			for (UUID id : known) {
				if (!now.contains(id) && names.containsKey(id)) {
					Toasts.info(names.get(id), "ist nicht mehr in deiner Nähe");
				}
			}
		}
		known.clear();
		known.addAll(now);
	}

	/** The best material somebody wears, and what is dangerous in the hands. */
	private static String gear(Player player) {
		String best = "";
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET}) {
			String name = BuiltInRegistries.ITEM.getKey(player.getItemBySlot(slot).getItem()).getPath();
			if (name.contains("netherite")) {
				best = "Netherit-Rüstung";
			} else if (name.contains("diamond") && best.isEmpty()) {
				best = "Diamant-Rüstung";
			}
		}
		boolean totem = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
		boolean mace = player.getMainHandItem().is(Items.MACE);
		return (best.isEmpty() ? "" : ", " + best) + (totem ? ", Totem" : "") + (mace ? ", Streitkolben" : "");
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!pointer.on()) {
			return;
		}
		Player nearest = null;
		for (Player player : client.level.players()) {
			if (counts(client, player) && (nearest == null || player.distanceTo(client.player) < nearest.distanceTo(client.player))) {
				nearest = player;
			}
		}
		if (nearest != null) {
			Marks.pointer(canvas, client, width, height, nearest.getPosition(partialTick).add(0, 1, 0), nearest.getGameProfile().name() + " " + Math.round(nearest.distanceTo(client.player)) + " m",
					kind == Kind.ALERT ? ThemeManager.ERROR : color.argb(), 0);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (kind == Kind.SCANNER) {
			return;
		}
		canvas.throughWalls(true);
		Vec3 middle = kind == Kind.ALERT ? middle() : null;
		if (middle != null && canvas.distance(middle.x, middle.y, middle.z) < radius.get() * 2 + 60) {
			float time = AnimationManager.time();
			boolean danger = !known.isEmpty();
			int tint = danger ? ThemeManager.ERROR : color.argb();
			canvas.ground(Shape.RING, middle.x, middle.y + 0.05, middle.z, radius.asFloat(), 0, Colors.fade(tint, 0.45F), 1, 0.985F, 0.006F, 0);
			canvas.ground(Shape.ARC, middle.x, middle.y + 0.05, middle.z, radius.asFloat(), time * (danger ? 2 : 0.5F), Colors.fade(tint, 0.8F), 1, 0.985F, 0.01F, 0.12F);
			canvas.ground(Shape.RUNE, middle.x, middle.y + 0.06, middle.z, 1.6F, 0, tint, 1, 0, 0, time * 0.5F);
			canvas.label(middle.add(0, 1.6, 0), "Deine Basis", danger ? "Alarm: " + known.size() + " Fremde" : "alles ruhig", tint);
		}
		for (Player player : client.level.players()) {
			if (counts(client, player)) {
				Vec3 at = player.getPosition(partialTick);
				Marks.figure(canvas, player, at, color.argb(), 0.9F);
				canvas.beam(at.x, at.y + 2, at.z, 0.2F, 30, Colors.fade(color.argb(), 0.45F), AnimationManager.time() * 0.3F);
				canvas.tracer(at.add(0, 1, 0), 1, color.argb());
				canvas.label(at.add(0, 2.7, 0), player.getGameProfile().name(), "Höhe " + player.getBlockY() + ", " + Math.round(canvas.distance(at.x, at.y, at.z)) + " m", color.argb());
			}
		}
	}
}
