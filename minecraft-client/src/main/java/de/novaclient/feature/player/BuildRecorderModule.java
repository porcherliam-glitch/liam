package de.novaclient.feature.player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.novaclient.NovaClient;
import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Remembers every block you place. The printer builds the same again somewhere else. */
public final class BuildRecorderModule extends Module implements WorldEffect {
	/** Places relative to the first block, and what was there. */
	private final Map<BlockPos, BlockState> recorded = new LinkedHashMap<>();
	private BlockPos origin;
	private boolean loaded;

	private final NumberSetting slot = number("slot", "Platz zum Speichern (1 bis 9)", 1, 1, 9, 1);
	private final BoolSetting show = bool("show", "Aufgenommene Blöcke zeigen", true);
	private final ThemedColor color = themedColor();
	private int loadedSlot = 1;

	public BuildRecorderModule() {
		super("build_recorder", "Build Recorder", Category.PLAYER, "Nimmt auf, was du baust, auf neun Plätzen. Der Printer baut es woanders nach.");
		action("clear", "Aufnahme löschen", () -> {
			clear();
			Toasts.success(name(), "Aufnahme gelöscht");
		});
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		clear();
		loadedSlot = slot.asInt();
	}

	private void clear() {
		recorded.clear();
		origin = null;
		loaded = true;
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (!recorded.isEmpty()) {
			save();
			Toasts.success(name(), recorded.size() + " Blöcke aufgenommen");
		}
	}

	/** Called by the mixin of the block item. */
	public void onPlaced(BlockPos pos, BlockState state) {
		if (isEnabled()) {
			if (origin == null) {
				origin = pos.immutable();
			}
			recorded.put(pos.subtract(origin), state);
		}
	}

	public Map<BlockPos, BlockState> recorded() {
		if (!loaded || loadedSlot != slot.asInt()) {
			loadedSlot = slot.asInt();
			recorded.clear();
			loaded = true;
			load();
		}
		return recorded;
	}

	private Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/build" + (slot.asInt() == 1 ? "" : slot.asInt()) + ".json");
	}

	private void save() {
		JsonArray list = new JsonArray();
		recorded.forEach((pos, state) -> {
			JsonObject entry = new JsonObject();
			entry.addProperty("x", pos.getX());
			entry.addProperty("y", pos.getY());
			entry.addProperty("z", pos.getZ());
			entry.addProperty("block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
			list.add(entry);
		});
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), list.toString());
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not save the recorded building", exception);
		}
	}

	private void load() {
		if (!Files.exists(file())) {
			return;
		}
		try {
			for (JsonElement element : JsonParser.parseString(Files.readString(file())).getAsJsonArray()) {
				JsonObject entry = element.getAsJsonObject();
				Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(entry.get("block").getAsString()));
				recorded.put(new BlockPos(entry.get("x").getAsInt(), entry.get("y").getAsInt(), entry.get("z").getAsInt()), block.defaultBlockState());
			}
		} catch (IOException | RuntimeException exception) {
			NovaClient.LOGGER.warn("Could not read the recorded building", exception);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!show.on() || origin == null) {
			return;
		}
		int number = 0;
		for (BlockPos pos : recorded.keySet()) {
			AABB box = new AABB(origin.offset(pos)).inflate(0.004);
			if (number++ > 400) {
				break;
			}
			canvas.box(box, color.argb(), 0.08F, 0);
			Marks.corners(canvas, box, Colors.fade(color.argb(), 0.7F), 0.2F);
		}
		Vec3 first = Vec3.atCenterOf(origin).add(0, 0.8, 0);
		canvas.throughWalls(true);
		canvas.label(first, "Aufnahme", recorded.size() + " Blöcke", color.argb());
	}
}
