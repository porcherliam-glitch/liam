package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Writes sounds of others where they come from. */
public final class SoundEspModule extends Module implements WorldEffect, SoundEventListener {
	private static final int LIFETIME = 40;

	private static final class Heard {
		private final String text;
		private final Vec3 place;
		private int age;

		private Heard(String text, Vec3 place) {
			this.text = text;
			this.place = place;
		}
	}

	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 48, 8, 128, 4);
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 250, 10);
	private final BoolSetting players = bool("players", "Nur Schritte, Kisten und Türen", false);
	private final BoolSetting text = bool("text", "Name des Geräuschs", true);
	private final ThemedColor color = themedColor();
	private final List<Heard> sounds = new ArrayList<>();
	private boolean listening;

	public SoundEspModule() {
		super("sound_esp", "Sound ESP", Category.RENDER, "Zeigt Geräusche dort an, wo sie herkommen.");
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
		// Your own steps are not interesting.
		String path = sound.getIdentifier().getPath();
		boolean wanted = !players.on() || path.contains("step") || path.contains("chest") || path.contains("door") || path.contains("barrel") || path.contains("shulker") || path.contains("pearl");
		double away = place.distanceTo(client.player.position());
		if (wanted && away > 1.5 && away < this.range.get() && sounds.size() < 60) {
			sounds.add(new Heard(events.getSubtitle().getString(), place));
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Heard sound : sounds) {
			float progress = (sound.age + partialTick) / LIFETIME;
			float fade = Mth.clamp((1 - progress) * 2, 0, 1);
			canvas.billboard(Shape.RING, sound.place.x, sound.place.y, sound.place.z, 0.7F * size.asFloat() / 100, 0, Colors.fade(color.argb(), fade), 1, 0.15F + 0.75F * Math.min(1, progress * 3), 0.05F, 0);
			if (!text.on()) {
				continue;
			}
			double away = canvas.distance(sound.place.x, sound.place.y, sound.place.z);
			canvas.text(UiFont.SEMIBOLD, sound.text, sound.place.x, sound.place.y + 0.5, sound.place.z, (float) (0.20 * Math.max(1, away / 8)) * size.asFloat() / 100, 0, 0,
					Colors.fade(0xFFFFFFFF, fade), true);
		}
	}
}
