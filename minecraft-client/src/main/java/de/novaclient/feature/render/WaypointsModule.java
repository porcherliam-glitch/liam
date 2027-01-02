package de.novaclient.feature.render;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.novaclient.NovaClient;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Places you want to find again. Kept per world or server, independent of profiles. */
public final class WaypointsModule extends Module implements WorldEffect {
	private static final int[] PAINTS = {0, 0xFFFF5D6C, 0xFFFFC857, 0xFF62E39B, 0xFF4FC3FF, 0xFFB57BFF, 0xFFFF7AC8, 0xFFFFFFFF};

	/** @param paint 0 follows the color of the module */
	private record Waypoint(String name, String dimension, double x, double y, double z, int paint) {
	}

	/** Receives the places of this world, for the map. */
	@FunctionalInterface
	public interface MapSink {
		void accept(double x, double z, int color);
	}

	private final BoolSetting beam = bool("beam", "Lichtstrahl", true);
	private final BoolSetting death = bool("death", "Beim Sterben automatisch setzen", false);
	private final BoolSetting nether = bool("nether", "Im Nether die Oberwelt-Punkte umgerechnet zeigen", true);
	private final BoolSetting arrived = bool("arrived", "Melden, wenn du ankommst", true);
	private final NumberSetting most = number("most", "Nur bis zu dieser Entfernung (0 = alle)", 0, 0, 20000, 100);
	private final TextSetting title = text("title", "Name für den nächsten Punkt", "", "zum Beispiel Basis");
	private final ModeSetting paint = mode("paint", "Farbe für den nächsten Punkt", "Wie das Modul", "Rot", "Gelb", "Grün", "Blau", "Lila", "Pink", "Weiß");
	private final ThemedColor color = themedColor();
	private final Map<String, List<Waypoint>> all = new HashMap<>();
	private final Set<Waypoint> reached = new HashSet<>();
	private boolean loaded;
	private boolean wasDead;

	public WaypointsModule() {
		super("waypoints", "Waypoints", Category.RENDER, "Merkt sich Orte und zeigt sie dir mit Lichtstrahl, Entfernung und auf der Karte.");
		action("add", "Wegpunkt hier setzen", () -> add(title.get().isBlank() ? "Punkt" : title.get().strip()));
		action("remove", "Nächsten Wegpunkt löschen", this::removeNearest);
		action("clear", "Alle Wegpunkte dieser Welt löschen", this::removeAll);
	}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/waypoints.json");
	}

	private static String world() {
		Minecraft client = Minecraft.getInstance();
		return client.getCurrentServer() != null ? client.getCurrentServer().ip
				: client.getSingleplayerServer() != null ? "welt:" + client.getSingleplayerServer().getWorldData().getLevelName() : "";
	}

	private List<Waypoint> here() {
		if (!loaded) {
			loaded = true;
			load();
		}
		return all.computeIfAbsent(world(), key -> new ArrayList<>());
	}

	private void add(String name) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		List<Waypoint> list = here();
		boolean taken = list.stream().anyMatch(point -> point.name.equals(name));
		String unique = name.equals("Punkt") || taken ? name + " " + (list.size() + 1) : name;
		Waypoint point = new Waypoint(unique, client.level.dimension().identifier().toString(), client.player.getX(), client.player.getY(), client.player.getZ(), PAINTS[paint.index()]);
		list.add(point);
		// You stand on it; that is no arrival.
		reached.add(point);
		save();
		setEnabled(true);
		SoundFx.play("hit.marker", 0.5F, 1);
		Toasts.success(unique, "Wegpunkt gesetzt");
	}

	private void removeNearest() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		String dimension = client.level.dimension().identifier().toString();
		here().stream().filter(point -> point.dimension.equals(dimension)).min(Comparator.comparingDouble(point -> client.player.distanceToSqr(point.x, point.y, point.z))).ifPresent(point -> {
			here().remove(point);
			save();
			Toasts.success(point.name, "Wegpunkt gelöscht");
		});
	}

	private void removeAll() {
		here().clear();
		save();
		Toasts.success("Waypoints", "Alle Wegpunkte dieser Welt gelöscht");
	}

	/** The closest place of this world and dimension, or null. */
	public Vec3 nearest() {
		Minecraft client = Minecraft.getInstance();
		String dimension = client.level.dimension().identifier().toString();
		return here().stream().filter(point -> point.dimension.equals(dimension)).min(Comparator.comparingDouble(point -> client.player.distanceToSqr(point.x, point.y, point.z)))
				.map(point -> new Vec3(point.x, point.y, point.z)).orElse(null);
	}

	/** For the test. */
	public int count() {
		return here().size();
	}

	private void save() {
		JsonObject root = new JsonObject();
		all.forEach((world, points) -> {
			JsonArray list = new JsonArray();
			for (Waypoint point : points) {
				JsonObject entry = new JsonObject();
				entry.addProperty("name", point.name);
				entry.addProperty("dimension", point.dimension);
				entry.addProperty("x", point.x);
				entry.addProperty("y", point.y);
				entry.addProperty("z", point.z);
				entry.addProperty("color", point.paint);
				list.add(entry);
			}
			root.add(world, list);
		});
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), root.toString());
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not save the waypoints", exception);
		}
	}

	private void load() {
		if (!Files.exists(file())) {
			return;
		}
		try {
			for (Map.Entry<String, JsonElement> world : JsonParser.parseString(Files.readString(file())).getAsJsonObject().entrySet()) {
				List<Waypoint> points = new ArrayList<>();
				for (JsonElement element : world.getValue().getAsJsonArray()) {
					JsonObject entry = element.getAsJsonObject();
					points.add(new Waypoint(entry.get("name").getAsString(), entry.get("dimension").getAsString(), entry.get("x").getAsDouble(),
							entry.get("y").getAsDouble(), entry.get("z").getAsDouble(), entry.has("color") ? entry.get("color").getAsInt() : 0));
				}
				all.put(world.getKey(), points);
			}
		} catch (IOException | RuntimeException exception) {
			NovaClient.LOGGER.warn("Could not read the waypoints", exception);
		}
	}

	/** Where a point is in this dimension, or null. Eight blocks up there are one block in the Nether. */
	private Vec3 place(Minecraft client, Waypoint point) {
		String dimension = client.level.dimension().identifier().toString();
		if (point.dimension.equals(dimension)) {
			return new Vec3(point.x, point.y, point.z);
		}
		boolean below = client.level.dimension() == Level.NETHER && point.dimension.equals("minecraft:overworld");
		return nether.on() && below ? new Vec3(point.x / 8, client.player.getY(), point.z / 8) : null;
	}

	private int tint(Waypoint point) {
		return point.paint == 0 ? color.argb() : point.paint;
	}

	public void forMap(Minecraft client, MapSink sink) {
		if (!isEnabled()) {
			return;
		}
		for (Waypoint point : here()) {
			Vec3 place = place(client, point);
			if (place != null) {
				sink.accept(place.x, place.z, tint(point));
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		boolean dead = client.player.isDeadOrDying();
		if (dead && !wasDead && death.on()) {
			add("Gestorben");
		}
		wasDead = dead;
		for (Waypoint point : here()) {
			Vec3 place = place(client, point);
			double away = place == null ? 1000 : Math.hypot(place.x - client.player.getX(), place.z - client.player.getZ());
			if (away < 4 && reached.add(point) && arrived.on()) {
				Toasts.success(point.name, "Du bist angekommen");
			} else if (away > 24) {
				reached.remove(point);
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float time = AnimationManager.time();
		for (Waypoint point : here()) {
			Vec3 place = place(client, point);
			if (place == null) {
				continue;
			}
			double away = canvas.distance(place.x, place.y, place.z);
			if (most.get() > 0 && away > most.get()) {
				continue;
			}
			int tint = tint(point);
			canvas.throughWalls(true);
			if (beam.on()) {
				float wide = (float) Math.max(0.35, away * 0.008);
				canvas.beam(place.x, place.y, place.z, wide, 110, Colors.fade(tint, 0.55F), time * 0.3F);
				canvas.beam(place.x, place.y, place.z, wide * 0.35F, 110, Colors.fade(Colors.mix(tint, 0xFFFFFFFF, 0.6F), 0.5F), -time * 0.5F);
			}
			if (away < 64) {
				float pulse = time * 0.5F % 1;
				canvas.ground(Shape.RUNE, place.x, place.y + 0.05, place.z, 1.5F, 0, tint, 1, 0, 0, time * 0.6F);
				canvas.ground(Shape.SHOCKWAVE, place.x, place.y + 0.06, place.z, 2.6F, 0, Colors.fade(tint, 1 - pulse), 1, pulse * 0.9F, 0, 0);
				// A crystal that turns above the place
				double y = place.y + 1.25 + 0.1 * Math.sin(time * 1.8);
				canvas.glow(place.x, y, place.z, 0.9F, Colors.fade(tint, 0.75F));
				canvas.billboard(Shape.SOLID, place.x, y, place.z, 0.2F, (float) Math.PI / 4, tint, 0.6F, 0, 0, 0);
				canvas.billboard(Shape.SOLID, place.x, y, place.z, 0.11F, (float) Math.PI / 4, 0xFFFFFFFF, 0.5F, 0, 0, 0);
			}
			double seconds = away / 5.6;
			String way = away > 60 ? "  ·  " + (seconds >= 60 ? Math.round(seconds / 60) + " min" : Math.round(seconds) + " s") : "";
			canvas.label(new Vec3(place.x, place.y + 2.3, place.z), point.name, Math.round(away) + " m" + way, tint);
			canvas.throughWalls(false);
		}
	}
}
