package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A body wrapped in flames of energy. */
public final class PowerAuraModule extends Module implements WorldEffect {
	private final ModeSetting who = mode("who", "Bei wem", "Bei dir (Außenansicht)", "Beim Gegner", "Bei beiden");
	private final ModeSetting style = mode("style", "Art", "Energie", "Feuer", "Blitze", "Schatten");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 5);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 90, 20, 100, 5);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur im Kampf", "Nur beim Sprinten");
	private final BoolSetting sparks = bool("sparks", "Funken steigen auf", true);
	private final BoolSetting ground = bool("ground", "Kreis am Boden", true);
	private final BoolSetting pulse = bool("pulse", "Bei Treffern aufflammen", true);
	private final ThemedColor color = themedColor();
	private final Anim shown = new Anim(0);
	private float flare;
	private float phase;

	public PowerAuraModule() {
		super("power_aura", "Power Aura", Category.COSMETICS, "Flammende Energie-Aura um dich oder deinen Gegner, mit Blitzen und Funken.");
	}

	public void onHit() {
		if (pulse.on()) {
			flare = 1;
		}
	}

	private int tint() {
		return style.index() == 1 ? 0xFFFF7A22 : color.argb();
	}

	private boolean wanted(Minecraft client) {
		return when.index() == 0 || when.index() == 1 && Combat.target() != null || when.index() == 2 && client.player.isSprinting();
	}

	@Override
	public void onTick(Minecraft client) {
		flare = Math.max(0, flare - 0.1F);
		if (!sparks.on() || !wanted(client)) {
			return;
		}
		if (who.index() != 1 && Body.isVisible(client)) {
			rise(client.player);
		}
		if (who.index() != 0 && Combat.target() != null) {
			rise(Combat.target());
		}
	}

	private void rise(LivingEntity body) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		int main = tint();
		Particles.Kind kind = new Particles.Kind(random.nextInt(3) == 0 ? Shape.SPARK : Shape.GLOW).size(0.055F * size.asFloat() / 100, 0.5F).life(22).gravity(-0.006F).drag(0.95F)
				.color(Colors.mix(main, 0xFFFFFFFF, 0.5F), main);
		for (int i = 0; i < 2 + (int) (flare * 5); i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double far = body.getBbWidth() * (0.55 + random.nextDouble() * 0.45);
			kind.add(body.getX() + Math.cos(angle) * far, body.getY() + random.nextDouble() * body.getBbHeight() * 0.6, body.getZ() + Math.sin(angle) * far, 0, 0.05 + random.nextDouble() * 0.07, 0);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		phase += AnimationManager.delta() * speed.asFloat() / 100;
		float appear = shown.to(wanted(client), 6);
		if (appear <= 0.01F) {
			return;
		}
		if (who.index() != 1 && Body.isVisible(client)) {
			wrap(canvas, client.player, partialTick, appear);
		}
		if (who.index() != 0 && Combat.target() != null && Combat.target().isAlive()) {
			wrap(canvas, Combat.target(), partialTick, appear);
		}
	}

	private void wrap(WorldCanvas canvas, LivingEntity body, float partialTick, float appear) {
		Vec3 feet = body.getPosition(partialTick);
		float high = body.getBbHeight();
		float big = high * 0.80F * size.asFloat() / 100 * (0.8F + 0.2F * appear) * (1 + 0.14F * flare);
		int argb = Colors.fade(tint(), appear * strength.asFloat() / 100);
		canvas.front(Shape.AURA, feet.x, feet.y + big * 0.93, feet.z, big, 0, argb, style.index() == 3 ? 0.15F : 0.95F, 0, style.index(), phase, 0.6F);
		canvas.front(Shape.AURA, feet.x, feet.y + big * 0.93, feet.z, big * 1.12F, 0, Colors.fade(argb, 0.45F), style.index() == 3 ? 0.3F : 1, 0, style.index(), phase * 0.8F + 11, 0.6F);
		if (ground.on()) {
			float beat = 0.5F + 0.5F * Mth.sin(phase * 4);
			canvas.ground(Shape.GLOW, feet.x, feet.y + 0.03, feet.z, big * 1.05F, 0, Colors.fade(argb, 0.40F + 0.15F * beat), 1, 0.2F, 0, 0);
			canvas.ground(Shape.SHOCKWAVE, feet.x, feet.y + 0.04, feet.z, big * 1.25F, 0, Colors.fade(argb, 0.8F * (1 - phase * 0.8F % 1)), 1, phase * 0.8F % 1, 0, phase);
		}
	}
}
