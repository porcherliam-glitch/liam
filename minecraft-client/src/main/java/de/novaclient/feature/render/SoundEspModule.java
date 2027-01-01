package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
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
		if (place.distanceTo(client.player.position()) > 1.5 && sounds.size() < 60) {
			sounds.add(new Heard(events.getSubtitle().getString(), place));
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		for (Heard sound : sounds) {
			float progress = (sound.age + partialTick) / LIFETIME;
			float fade = Mth.clamp((1 - progress) * 2, 0, 1);
			canvas.billboard(Shape.RING, sound.place.x, sound.place.y, sound.place.z, 0.7F, 0, Colors.fade(color.argb(), fade), 1, 0.15F + 0.75F * Math.min(1, progress * 3), 0.05F, 0);
			double away = canvas.distance(sound.place.x, sound.place.y, sound.place.z);
			canvas.text(UiFont.SEMIBOLD, sound.text, sound.place.x, sound.place.y + 0.5, sound.place.z, (float) (0.20 * Math.max(1, away / 8)), 0, 0,
					Colors.fade(0xFFFFFFFF, fade), true);
		}
	}
}
