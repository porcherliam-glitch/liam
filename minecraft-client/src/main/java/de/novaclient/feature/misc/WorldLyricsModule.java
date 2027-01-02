package de.novaclient.feature.misc;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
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
	private final ModeSetting style = mode("style", "Art", "Schwebt vor dir", "Wort für Wort", "Im Kreis um dich", "Groß am Himmel");
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting distance = number("distance", "Entfernung", 7, 3, 20, 1);
	private final BoolSetting title = bool("title", "Am Anfang den Titel zeigen", true);
	private final BoolSetting beat = bool("beat", "Wippt im Takt", true);
	private Vec3 place;
	private String shown = "";

	public WorldLyricsModule() {
		super("world_lyrics", "WorldLyrics", Category.MISC, "Songtext vom Music Player in der Welt: schwebend, Wort für Wort, im Kreis oder am Himmel.");
		distance.showIf(() -> style.index() < 2);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		String line = MusicPlayer.line();
		float age = MusicPlayer.lineAge();
		float length = MusicPlayer.lineLength();
		if (line.isEmpty() && title.on() && MusicPlayer.seconds() < 6) {
			line = MusicPlayer.title();
			age = MusicPlayer.seconds();
			length = 6;
		}
		if (line.isEmpty()) {
			shown = "";
			return;
		}
		if (!line.equals(shown) || place == null || place.distanceTo(canvas.camera()) > distance.get() * 2.5) {
			// Every new line appears where you are looking now and stays there.
			shown = line;
			double yaw = Math.toRadians(client.player.getViewYRot(partialTick));
			place = canvas.camera().add(-Math.sin(yaw) * distance.get(), 1.1, Math.cos(yaw) * distance.get());
		}
		float fade = Math.min(1, age * 3) * Mth.clamp((length - age) * 3, 0, 1);
		float pulse = beat.on() ? 1 + 0.05F * MusicPlayer.pulse() : 1;
		float height = 0.75F * size.asFloat() / 100 * (1.15F - 0.15F * Math.min(1, age * 3)) * pulse;
		int tint = Colors.mix(ThemeManager.accent(0.4F), 0xFFFFFFFF, 0.6F);
		canvas.throughWalls(true);
		if (style.index() == 2) {
			ring(canvas, client.player.getPosition(partialTick), line, height * 0.5F, Colors.fade(tint, fade), client.options.getCameraType().isFirstPerson());
			return;
		}
		Vec3 at = place.add(0, 0.06 * Mth.sin(AnimationManager.time() * 1.5F), 0);
		if (style.index() == 3) {
			// Far away and high up, as if it was written into the clouds
			Vec3 way = new Vec3(place.x - canvas.camera().x, 0, place.z - canvas.camera().z).normalize();
			at = canvas.camera().add(way.scale(40)).add(0, 20, 0);
			height *= 7;
		}
		canvas.glow(at.x, at.y, at.z, height * 3.2F, Colors.fade(ThemeManager.primary(), 0.22F * fade));
		if (style.index() != 1) {
			canvas.text(UiFont.SEMIBOLD, line, at.x, at.y, at.z, height, 0, 0, Colors.fade(tint, fade), true);
			return;
		}
		String[] words = line.split(" ");
		float space = UiFont.SEMIBOLD.width("i", height);
		float whole = -space;
		for (String word : words) {
			whole += UiFont.SEMIBOLD.width(word, height) + space;
		}
		float left = -whole / 2;
		float now = age / Math.max(0.5F, length * 0.8F) * words.length;
		for (int i = 0; i < words.length; i++) {
			float wide = UiFont.SEMIBOLD.width(words[i], height);
			float sung = Mth.clamp(now - i, 0, 1);
			// The word of the moment jumps up a little
			float hop = sung > 0 && sung < 1 ? Mth.sin(sung * Mth.PI) * height * 0.18F : 0;
			int paint = Colors.mix(Colors.fade(0xFFFFFFFF, 0.28F), sung >= 1 ? tint : ThemeManager.primary(), sung > 0 ? 1 : 0);
			canvas.text(UiFont.SEMIBOLD, words[i], at.x, at.y, at.z, height, left + wide / 2, hop, Colors.fade(paint, fade), true);
			left += wide + space;
		}
	}

	/**
	 * Every letter stands in its own place on a circle that turns around you.
	 *
	 * @param inside read from the middle, otherwise from the outside
	 */
	private static void ring(WorldCanvas canvas, Vec3 feet, String line, float height, int color, boolean inside) {
		float radius = 2.3F;
		float whole = UiFont.SEMIBOLD.width(line + "   ", height);
		int times = Math.max(1, (int) (Math.PI * 2 * radius / whole));
		float turn = AnimationManager.time() * 0.35F;
		for (int copy = 0; copy < times; copy++) {
			float way = copy * (float) Math.PI * 2 * radius / times;
			for (int i = 0; i < line.length(); i++) {
				String letter = line.substring(i, i + 1);
				float wide = UiFont.SEMIBOLD.width(letter, height);
				double angle = turn + (inside ? 1 : -1) * (way + wide / 2) / radius;
				double x = feet.x + Math.cos(angle) * radius;
				double z = feet.z + Math.sin(angle) * radius;
				// From outside, the far half would be written backwards, so it fades away
				double facing = Math.cos(angle) * (canvas.camera().x - x) + Math.sin(angle) * (canvas.camera().z - z);
				float seen = inside ? 1 : (float) Mth.clamp(facing / 1.2 + 0.15, 0, 1);
				if (seen > 0.02F) {
					canvas.text(UiFont.SEMIBOLD, letter, x, feet.y + (inside ? 1.75 : 1.35) + 0.05 * Math.sin(angle * 3 + turn * 4), z, height, 0, 0, Colors.fade(color, seen), true);
				}
				way += wide;
			}
		}
	}
}
