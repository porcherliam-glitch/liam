package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Shows sounds of others where they come from, and around the crosshair if they are behind you. */
public final class SoundEspModule extends Module implements WorldEffect, SoundEventListener, ScreenOverlay {
	private static final int LIFETIME = 40;

	/** What kind of sound it is: words in its name, icon and color. */
	private enum Kind {
		PEARL("circle-dot", 0xFF2BE0B0, "pearl", "teleport"),
		CHEST("archive", 0xFFFFC857, "chest", "barrel", "shulker"),
		DOOR("log-in", 0xFFE8A35A, "door", "gate"),
		FIGHT("swords", 0xFFFF4D5E, "attack", "hurt", "death", "shoot", "crit", "totem", "anchor", "explode", "primed"),
		STEP("footprints", 0xFF7FD4FF, "step", "land", "fall", "swim"),
		BLOCK("pickaxe", 0xFFB8BED4, "break", "place", "dig", "hit"),
		OTHER("volume-2", 0, "");

		private final String icon;
		private final int color;
		private final String[] words;

		Kind(String icon, int color, String... words) {
			this.icon = icon;
			this.color = color;
			this.words = words;
		}

		private static Kind of(String path) {
			for (Kind kind : values()) {
				for (String word : kind.words) {
					if (path.contains(word)) {
						return kind;
					}
				}
			}
			return OTHER;
		}
	}

	private static final class Heard {
		private final String text;
		private final Kind kind;
		private final Vec3 place;
		private int age;

		private Heard(String text, Kind kind, Vec3 place) {
			this.text = text;
			this.kind = kind;
			this.place = place;
		}
	}

	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 48, 8, 128, 4);
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 250, 10);
	private final BoolSetting players = bool("players", "Nur Schritte, Kisten, Türen und Kampf", false);
	private final BoolSetting text = bool("text", "Name des Geräuschs", true);
	private final BoolSetting around = bool("around", "Bögen am Fadenkreuz für Geräusche hinter dir", true);
	private final BoolSetting kinds = bool("kinds", "Jede Art in ihrer eigenen Farbe", true);
	private final ThemedColor color = themedColor();
	private final List<Heard> sounds = new ArrayList<>();
	private boolean listening;

	public SoundEspModule() {
		super("sound_esp", "Sound ESP", Category.RENDER, "Zeigt Geräusche dort an, wo sie herkommen, auch hinter dir.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!listening) {
			listening = true;
			client.getSoundManager().addListener(this);
		}
		sounds.removeIf(sound -> ++sound.age > LIFETIME);
	}

	@Override
	public void onPlaySound(SoundInstance sound, WeighedSoundEvents events, float range) {
		Minecraft client = Minecraft.getInstance();
		if (!isEnabled() || client.player == null || events.getSubtitle() == null || sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.UI
				|| sound.isRelative()) {
			return;
		}
		Vec3 place = new Vec3(sound.getX(), sound.getY(), sound.getZ());
		Kind kind = Kind.of(sound.getIdentifier().getPath());
		boolean wanted = !players.on() || kind != Kind.OTHER && kind != Kind.BLOCK;
		// Your own steps are not interesting.
		double away = place.distanceTo(client.player.position());
		if (!wanted || away <= 1.5 || away >= this.range.get() || sounds.size() >= 60) {
			return;
		}
		String title = events.getSubtitle().getString();
		// Steps come in quick succession; one sign that follows is enough.
		sounds.removeIf(old -> old.text.equals(title) && old.place.distanceToSqr(place) < 6);
		sounds.add(new Heard(title, kind, place));
	}

	private int tint(Heard sound) {
		return kinds.on() && sound.kind.color != 0 ? sound.kind.color : color.argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Heard sound : sounds) {
			float progress = (sound.age + partialTick) / LIFETIME;
			float fade = Mth.clamp((1 - progress) * 2, 0, 1);
			int tint = tint(sound);
			float big = 0.7F * size.asFloat() / 100;
			for (int wave = 0; wave < 2; wave++) {
				float grown = Mth.clamp(progress * 3 - wave * 0.35F, 0, 1);
				if (grown > 0) {
					canvas.billboard(Shape.RING, sound.place.x, sound.place.y, sound.place.z, big, 0, Colors.fade(tint, fade * (1 - grown * 0.6F)), 1, 0.15F + 0.75F * grown, 0.05F, 0);
				}
			}
			canvas.glow(sound.place.x, sound.place.y, sound.place.z, big * 0.45F, Colors.fade(tint, fade * 0.8F));
			if (text.on()) {
				double away = canvas.distance(sound.place.x, sound.place.y, sound.place.z);
				canvas.text(UiFont.SEMIBOLD, sound.text, sound.place.x, sound.place.y + 0.5, sound.place.z, (float) (0.20 * Math.max(1, away / 8)) * size.asFloat() / 100, 0, 0,
						Colors.fade(Colors.mix(tint, 0xFFFFFFFF, 0.55F), fade), true);
			}
		}
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!around.on() || sounds.isEmpty()) {
			return;
		}
		float yaw = client.gameRenderer.getMainCamera().yRot();
		for (Heard sound : sounds) {
			Vec3 way = sound.place.subtract(client.player.getPosition(partialTick));
			float angle = (float) (Math.atan2(way.z, way.x) - Math.toRadians(yaw) - Math.PI / 2);
			if (Math.abs(Mth.wrapDegrees(Math.toDegrees(angle))) < 50) {
				continue; // In front of you it can be seen anyway
			}
			float fade = Mth.clamp((1 - (sound.age + partialTick) / LIFETIME) * 2, 0, 1) * (float) Mth.clamp(1.25 - way.length() / range.get(), 0.25, 1);
			int tint = Colors.fade(tint(sound), fade);
			canvas.arc(width / 2, height / 2, 66, 3, angle / Mth.TWO_PI - 0.03F, 0.06F, tint, tint);
			canvas.icon(sound.kind.icon, width / 2 + Mth.sin(angle) * 78, height / 2 - Mth.cos(angle) * 78, 12, tint);
		}
	}
}
