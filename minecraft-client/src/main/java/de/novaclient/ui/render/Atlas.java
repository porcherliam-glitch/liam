package de.novaclient.ui.render;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import de.novaclient.Modules;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** The texture with all letters and icons, built by {@code tools/ui-atlas/build_atlas.py}. */
final class Atlas {
	private static final String FOLDER = "/assets/novaclient/textures/ui/";

	static final float EM;
	static final float SPREAD;
	static final float WIDTH;
	static final float HEIGHT;
	private static final Map<UiFont, UiFont.Metrics> FONTS = new EnumMap<>(UiFont.class);
	/** x, y and size in the texture. */
	private static final Map<Icon, float[]> ICONS = new EnumMap<>(Icon.class);
	private static final Map<String, float[]> NAMED = new HashMap<>();
	/** Which icon belongs to which field in {@link Modules}. */
	private static final Map<String, String> MODULES = new HashMap<>();
	private static TextureSetup texture;

	static {
		JsonObject json;
		try (InputStream stream = Atlas.class.getResourceAsStream(FOLDER + "atlas.json")) {
			json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
		EM = json.get("em").getAsFloat();
		SPREAD = json.get("spread").getAsFloat();
		WIDTH = json.get("width").getAsFloat();
		HEIGHT = json.get("height").getAsFloat();
		for (UiFont font : UiFont.values()) {
			FONTS.put(font, readFont(json.getAsJsonObject("fonts").getAsJsonObject(font.name().toLowerCase(Locale.ROOT))));
		}
		JsonObject icons = json.getAsJsonObject("icons");
		for (String name : icons.keySet()) {
			JsonArray cell = icons.getAsJsonArray(name);
			NAMED.put(name, new float[] {cell.get(0).getAsFloat(), cell.get(1).getAsFloat(), cell.get(2).getAsFloat()});
		}
		for (Icon icon : Icon.values()) {
			ICONS.put(icon, NAMED.get(icon.name().toLowerCase(Locale.ROOT)));
		}
		JsonObject modules = json.getAsJsonObject("modules");
		modules.keySet().forEach(field -> MODULES.put(field, modules.get(field).getAsString()));
	}

	private Atlas() {
	}

	private static UiFont.Metrics readFont(JsonObject json) {
		UiFont.Metrics metrics = new UiFont.Metrics(json.get("cap").getAsFloat());
		for (JsonElement element : json.getAsJsonArray("glyphs")) {
			JsonArray glyph = element.getAsJsonArray();
			float[] values = new float[glyph.size() - 1];
			for (int i = 0; i < values.length; i++) {
				values[i] = glyph.get(i + 1).getAsFloat();
			}
			metrics.glyphs.put(glyph.get(0).getAsInt(), values);
		}
		for (JsonElement element : json.getAsJsonArray("kerning")) {
			JsonArray pair = element.getAsJsonArray();
			metrics.kerning.put(pair.get(0).getAsInt() << 16 | pair.get(1).getAsInt(), pair.get(2).getAsFloat());
		}
		return metrics;
	}

	static UiFont.Metrics font(UiFont font) {
		return FONTS.get(font);
	}

	static float[] icon(Icon icon) {
		return ICONS.get(icon);
	}

	static float[] icon(String name) {
		return NAMED.getOrDefault(name, NAMED.get("misc"));
	}

	static String ofModule(String field) {
		return MODULES.getOrDefault(field, "misc");
	}

	/** Uploads the texture on first use. */
	static TextureSetup texture() {
		if (texture == null) {
			try (InputStream stream = Atlas.class.getResourceAsStream(FOLDER + "atlas.png")) {
				DynamicTexture loaded = new DynamicTexture(() -> "NOVA Client atlas", NativeImage.read(stream));
				texture = TextureSetup.singleTexture(loaded.getTextureView(),
						RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}
		return texture;
	}
}
