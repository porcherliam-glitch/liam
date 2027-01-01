package de.novaclient.feature.misc;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The text of the song stands in the world in front of you. */
public final class WorldLyricsModule extends Module implements WorldEffect {
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting distance = number("distance", "Entfernung", 7, 3, 20, 1);
	private Vec3 place;
	private String shown = "";

	public WorldLyricsModule() {
		super("world_lyrics", "WorldLyrics", Category.MISC, "Songtext vom Music Player schwebt groß in der Welt.");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		String line = MusicPlayer.line();
		if (line.isEmpty()) {
			return;
		}
		if (!line.equals(shown) || place == null || place.distanceTo(canvas.camera()) > distance.get() * 2.5) {
			// Every new line appears where you are looking now and stays there.
			shown = line;
			double yaw = Math.toRadians(client.player.getViewYRot(partialTick));
			place = canvas.camera().add(-Math.sin(yaw) * distance.get(), 1.1, Math.cos(yaw) * distance.get());
		}
		float age = MusicPlayer.lineAge();
		float fade = Math.min(1, age * 3);
		float height = 0.75F * size.asFloat() / 100 * (1.15F - 0.15F * fade);
		double y = place.y + 0.06 * Mth.sin(AnimationManager.time() * 1.5F);
		int tint = Colors.mix(ThemeManager.accent(0.4F), 0xFFFFFFFF, 0.6F);
		canvas.throughWalls(true);
		canvas.glow(place.x, y, place.z, height * 3.2F, Colors.fade(ThemeManager.primary(), 0.22F * fade));
		canvas.text(UiFont.SEMIBOLD, line, place.x, y, place.z, height, 0, 0, Colors.fade(tint, fade), true);
	}
}
