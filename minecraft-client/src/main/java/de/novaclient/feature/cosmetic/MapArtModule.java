package de.novaclient.feature.cosmetic;

import java.util.Arrays;

import com.mojang.blaze3d.platform.NativeImage;
import de.novaclient.NovaClient;
import de.novaclient.fx.OwnPicture;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.resources.Identifier;

/** Own pictures on all maps you see. */
public final class MapArtModule extends Module {
	private static final String[] FILES = {"nova", "galaxy", "sunset", "hole", "aurora"};
	private final ModeSetting picture = mode("picture", "Bild", "NOVA", "Galaxie", "Sonnenuntergang", "Schwarzes Loch", "Polarlicht", "Wechselt von selbst", "Jede Karte ein anderes", "Eigenes Bild (map.png)");
	private final NumberSetting seconds = number("seconds", "Wechsel alle (Sek.)", 8, 2, 60, 1);
	private final Identifier[] textures = Arrays.stream(FILES).map(name -> NovaClient.id("textures/map/" + name + ".png")).toArray(Identifier[]::new);
	private final OwnPicture own = new OwnPicture("map.png", MapArtModule::square);

	public MapArtModule() {
		super("map_art", "Maparts", Category.COSMETICS, "Zeigt auf Karten und in Rahmen eigene Bilder, auch ein Bild von deinem PC.");
		seconds.showIf(() -> picture.index() == 5);
		action("open", "Ordner für map.png öffnen", own::openFolder);
	}

	/** The middle of the picture, as large as a map needs. */
	private static NativeImage square(NativeImage image) {
		int side = Math.min(image.getWidth(), image.getHeight());
		NativeImage result = new NativeImage(512, 512, false);
		OwnPicture.paint(image, (image.getWidth() - side) / 2F, (image.getHeight() - side) / 2F, side, side, result, 0, 0, 512, 512);
		image.close();
		return result;
	}

	public Identifier change(Identifier original, int map) {
		if (!isEnabled()) {
			return original;
		}
		return switch (picture.index()) {
			case 5 -> textures[(int) (System.currentTimeMillis() / 1000 / seconds.asInt() % textures.length)];
			case 6 -> textures[Math.floorMod(map, textures.length)];
			case 7 -> {
				Identifier mine = own.texture();
				yield mine == null ? original : mine;
			}
			default -> textures[picture.index()];
		};
	}
}
