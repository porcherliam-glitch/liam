package de.novaclient.feature.cosmetic;

import java.util.Arrays;

import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import net.minecraft.resources.Identifier;

/** Own pictures on all maps you see. */
public final class MapArtModule extends Module {
	private static final String[] FILES = {"nova", "galaxy", "sunset", "hole", "aurora"};

	private final ModeSetting picture = mode("picture", "Bild", "NOVA", "Galaxie", "Sonnenuntergang", "Schwarzes Loch", "Polarlicht");
	private final Identifier[] textures = Arrays.stream(FILES).map(name -> NovaClient.id("textures/map/" + name + ".png")).toArray(Identifier[]::new);

	public MapArtModule() {
		super("map_art", "Maparts", Category.COSMETICS, "Zeigt auf Karten und in Rahmen eigene Bilder.");
	}

	public Identifier change(Identifier original) {
		return isEnabled() ? textures[picture.index()] : original;
	}
}
