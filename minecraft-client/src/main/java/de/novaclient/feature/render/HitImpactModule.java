package de.novaclient.feature.render;

import de.novaclient.fx.ScreenLook;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Hits that can be felt: the picture jolts, colors drift apart and lines rush past. */
public final class HitImpactModule extends Module {
	private final ModeSetting style = mode("style", "Art", "Wucht", "Anime", "Schnitt durchs Bild", "Farben", "Glas zerbricht", "Bildstörung");
	private final NumberSetting strength = number("strength", "Stärke (%)", 100, 10, 250, 10);
	private final NumberSetting length = number("length", "Dauer (%)", 100, 40, 300, 10);
	private final NumberSetting zoom = number("zoom", "Heranzoomen (%)", 100, 0, 250, 10);
	private final BoolSetting normal = bool("normal", "Bei normalen Treffern (schwächer)", true);
	private final BoolSetting critical = bool("critical", "Bei kritischen Treffern", true);
	private final BoolSetting kill = bool("kill", "Beim Kill (stärker)", true);
	private final BoolSetting hurt = bool("hurt", "Wenn du selbst getroffen wirst", true);
	private final BoolSetting beat = bool("beat", "Herzschlag am Rand bei wenig Leben", true);
	private final NumberSetting low = number("low", "Herzschlag unter (Leben)", 6, 1, 19, 1);
	private final ColorSetting pain = color("pain", "Farbe, wenn du getroffen wirst", 0xFFFF3348, false);
	private final ThemedColor color = themedColor();
	private float start = -100;
	private float power;
	private int tint = 0xFFFFFFFF;
	private int seed;
	private int hurtBefore;
	private boolean own;

	public HitImpactModule() {
		super("hit_impact", "Hit Impact", Category.RENDER, "Treffer mit Wucht: Zoom-Stoß, Speed-Linien, zerbrochenes Glas, Bildstörung und Herzschlag bei wenig Leben.");
		pain.showIf(() -> hurt.on() || beat.on());
		low.showIf(beat::on);
	}

	private void begin(float value, int argb, boolean mine) {
		// A weak hit must not cut a strong one short.
		if (isActive() && left() * power > value) {
			return;
		}
		start = AnimationManager.time();
		power = value;
		tint = argb;
		own = mine;
		seed++;
	}

	public void onHit(boolean wasCritical) {
		if (isEnabled() && (wasCritical ? critical.on() : normal.on())) {
			begin(wasCritical ? 1 : 0.45F, color.argb(), true);
		}
	}

	public void onKill() {
		if (isEnabled() && kill.on()) {
			begin(1.7F, color.argb(), true);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (hurt.on() && client.player.hurtTime > hurtBefore) {
			begin(0.8F, pain.argb(), false);
		}
		hurtBefore = client.player.hurtTime;
	}

	private float left() {
		float seconds = (0.20F + 0.12F * power) * length.asFloat() / 100;
		return Math.max(0, 1 - (AnimationManager.time() - start) / seconds);
	}

	public boolean isActive() {
		return left() > 0 || pulse() > 0;
	}

	/** Two quick beats and a pause, faster the less health is left. */
	private float pulse() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (!beat.on() || player == null || player.getHealth() > low.get() || player.isDeadOrDying()) {
			return 0;
		}
		float danger = 1 - player.getHealth() / Math.max(1, low.asFloat());
		float time = AnimationManager.time() * (1.0F + 0.8F * danger) % 1;
		float first = (float) Math.exp(-Math.pow((time - 0.10) / 0.07, 2));
		float second = (float) Math.exp(-Math.pow((time - 0.34) / 0.09, 2)) * 0.7F;
		return (0.25F + Math.max(first, second)) * (0.35F + 0.65F * danger);
	}

	public void draw() {
		float t = left();
		float pulse = pulse();
		if (t <= 0) {
			ScreenLook.impact(0, 0, 0.55F * pulse, 0.004F * pulse, 0, 0, 0, pain.argb(), 0, 0);
			return;
		}
		float k = t * t * power * strength.asFloat() / 100;
		float push = Mth.sin(Mth.clamp((1 - t) * 1.6F, 0, 1) * Mth.PI) * power * strength.asFloat() / 100 * zoom.asFloat() / 100;
		int kind = own ? style.index() : 0;
		float split = kind == 2 ? Mth.sin(Mth.clamp((1 - t) * 1.25F, 0, 1) * Mth.PI) * power * strength.asFloat() / 100 : 0;
		ScreenLook.impact((kind == 3 ? 2.4F : 1) * k, (kind == 0 ? 1.3F : kind == 1 ? 1 : 0.3F) * k, (own ? 0.30F : 0.55F) * k, 0.035F * push, split, kind == 1 ? Math.min(1, 1.1F * k) : 0, seed * 7.3F % 100, tint,
				kind == 5 ? Math.min(1, 1.2F * k) : 0, kind == 4 ? Math.min(1, 1.5F * k) : 0);
	}
}
