package de.novaclient.feature.render;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.novaclient.NovaClient;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Places you want to find again. Kept per world or server, independent of profiles. */
public final class WaypointsModule extends Module implements WorldEffect {
	private record Waypoint(String name, String dimension, double x, double y, double z) {
	}

	private final BoolSetting beam = bool("beam", "Lichtstrahl", true);
	private final BoolSetting death = bool("death", "Beim Sterben automatisch setzen", false);
	private final ThemedColor color = themedColor();
	private final Map<String, List<Waypoint>> all = new HashMap<>();
	private boolean loaded;
	private boolean wasDead;

	public WaypointsModule() {
		super("waypoints", "Waypoints", Category.RENDER, "Merkt sich Orte und zeigt sie dir mit Lichtstrahl und Entfernung.");
		action("add", "Wegpunkt hier setzen", () -> add("Punkt"));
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
		String title = name + " " + (list.size() + 1);
		list.add(new Waypoint(title, client.level.dimension().identifier().toString(), client.player.getX(), client.player.getY(), client.player.getZ()));
		save();
		setEnabled(true);
		Toasts.success(title, "Wegpunkt gesetzt");
	}

	private void removeNearest() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		here().stream().min(Comparator.comparingDouble(point -> client.player.distanceToSqr(point.x, point.y, point.z))).ifPresent(point -> {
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
							entry.get("y").getAsDouble(), entry.get("z").getAsDouble()));
				}
				all.put(world.getKey(), points);
			}
		} catch (IOException | RuntimeException exception) {
			NovaClient.LOGGER.warn("Could not read the waypoints", exception);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		boolean dead = client.player.isDeadOrDying();
		if (dead && !wasDead && death.on()) {
			add("Gestorben");
		}
		wasDead = dead;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		String dimension = client.level.dimension().identifier().toString();
		int tint = color.argb();
		for (Waypoint point : here()) {
			if (!point.dimension.equals(dimension)) {
				continue;
			}
			double away = canvas.distance(point.x, point.y, point.z);
			canvas.throughWalls(true);
			if (beam.on()) {
				canvas.beam(point.x, point.y, point.z, (float) Math.max(0.35, away * 0.008), 90, Colors.fade(tint, 0.55F), AnimationManager.time() * 0.3F);
			}
			if (away < 48) {
				canvas.ground(Shape.RUNE, point.x, point.y + 0.05, point.z, 1.4F, 0, tint, 1, 0, 0, AnimationManager.time() * 0.6F);
			}
			canvas.label(new Vec3(point.x, point.y + 2.2, point.z), point.name, Math.round(away) + " m", tint);
			canvas.throughWalls(false);
		}
	}
}
