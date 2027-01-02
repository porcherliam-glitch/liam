package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.Sparkle;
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
import org.joml.Matrix4f;

/** A body wrapped in flames of energy. */
public final class PowerAuraModule extends Module implements WorldEffect {
	private final ModeSetting who = mode("who", "Bei wem", "Bei dir (Außenansicht)", "Beim Gegner", "Bei beiden");
	private final ModeSetting style = mode("style", "Art", "Energie", "Feuer", "Blitze", "Schatten", "Goldene Kraft mit Blitzen", "Eis", "Kirschblüten-Wirbel", "Regenbogen");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 5);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 90, 20, 100, 5);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur im Kampf", "Nur beim Sprinten");
	private final BoolSetting sparks = bool("sparks", "Funken steigen auf", true);
	private final BoolSetting ground = bool("ground", "Kreis am Boden", true);
	private final BoolSetting stones = bool("stones", "Steine schweben um dich", false);
	private final Matrix4f stone = new Matrix4f();
	private final BoolSetting pulse = bool("pulse", "Bei Treffern aufflammen", true);
	private final ThemedColor color = themedColor();
	private final Anim shown = new Anim(0);
	private float flare;
	private float phase;

	public PowerAuraModule() {
		super("power_aura", "Power Aura", Category.COSMETICS, "Flammende Energie-Aura um dich oder deinen Gegner in acht Arten, mit Blitzen, Funken und schwebenden Steinen.");
	}

	public void onHit() {
		if (pulse.on()) {
			flare = 1;
		}
	}

	private int tint() {
		return switch (style.index()) {
			case 1 -> 0xFFFF7A22;
			case 4 -> 0xFFFFC93D;
			case 5 -> Colors.mix(color.argb(), 0xFF8FE4FF, 0.75F);
			case 6 -> 0xFFFF8FBF;
			case 7 -> Colors.fromHsv(phase * 0.22F % 1, 0.75F, 1, 1);
			default -> color.argb();
		};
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
		if (style.index() == 5 || style.index() == 6) {
			// Snow and petals circle around the body instead of rising
			Particles.Kind around = (style.index() == 5 ? Sparkle.SNOW : Sparkle.PETALS).kind(main, 0.8F * size.asFloat() / 100).gravity(-0.002F).drag(0.96F).life(30);
			for (int i = 0; i < 2 + (int) (flare * 4); i++) {
				double angle = phase * 5 + i * Math.PI + random.nextDouble() * 0.4;
				double far = body.getBbWidth() * 1.25;
				around.add(body.getX() + Math.cos(angle) * far, body.getY() + random.nextDouble() * body.getBbHeight() * 0.4, body.getZ() + Math.sin(angle) * far, -Math.sin(angle) * 0.10, 0.05, Math.cos(angle) * 0.10);
			}
			return;
		}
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
		int pattern = style.index() < 4 ? style.index() : style.index() == 4 ? 1 : 0;
		float thin = style.index() == 5 || style.index() == 6 ? 0.55F : 1;
		canvas.front(Shape.AURA, feet.x, feet.y + big * 0.93, feet.z, big, 0, Colors.fade(argb, thin), style.index() == 3 ? 0.15F : 0.95F, 0, pattern, phase, 0.6F);
		canvas.front(Shape.AURA, feet.x, feet.y + big * 0.93, feet.z, big * 1.12F, 0, Colors.fade(argb, 0.45F * thin), style.index() == 3 ? 0.3F : 1, 0, pattern, phase * 0.8F + 11, 0.6F);
		if (style.index() == 4) {
			// Blue flashes over the gold
			canvas.front(Shape.AURA, feet.x, feet.y + big * 0.93, feet.z, big * 1.05F, 0, Colors.fade(0xFF9FD8FF, appear * strength.asFloat() / 100), 1, 0, 2, phase * 1.4F + 5, 0.7F);
		}
		if (stones.on()) {
			float bright = Math.max(0.5F, Body.light(Minecraft.getInstance(), feet.add(0, 1, 0)));
			for (int i = 0; i < 9; i++) {
				float share = (phase * (0.13F + 0.02F * (i % 3)) + i * 0.37F) % 1;
				float angle = i * 2.4F + phase * 0.25F;
				float far = body.getBbWidth() * (1.1F + 0.5F * (i % 4) / 3F) * size.asFloat() / 100;
				float small = (0.045F + 0.022F * (i % 3)) * Mth.sin(share * Mth.PI) * appear;
				canvas.place(stone, feet.x + Mth.cos(angle) * far, feet.y + 0.1 + share * high * 0.95, feet.z + Mth.sin(angle) * far).rotateXYZ(phase + i, phase * 0.7F + i * 2, i).scale(small);
				canvas.draw(Model3d.CUBE_SMALL, stone, 0xFF8A8794, phase, bright, false);
			}
		}
		if (ground.on()) {
			float beat = 0.5F + 0.5F * Mth.sin(phase * 4);
			canvas.ground(Shape.GLOW, feet.x, feet.y + 0.03, feet.z, big * 1.05F, 0, Colors.fade(argb, 0.40F + 0.15F * beat), 1, 0.2F, 0, 0);
			canvas.ground(Shape.SHOCKWAVE, feet.x, feet.y + 0.04, feet.z, big * 1.25F, 0, Colors.fade(argb, 0.8F * (1 - phase * 0.8F % 1)), 1, phase * 0.8F % 1, 0, phase);
		}
	}
}
