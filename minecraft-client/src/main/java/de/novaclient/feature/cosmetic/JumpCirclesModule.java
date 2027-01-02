package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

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
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class JumpCirclesModule extends Module implements WorldEffect {
	private static final class Circle {
		private final Vec3 center;
		private final float size;
		private int age;

		private Circle(Vec3 center, float size) {
			this.center = center;
			this.size = size;
		}
	}

	private final ModeSetting type = mode("type", "Art", "Magiekreis", "Ring", "Welle", "Sechsecke", "Blüte", "Stern", "Risse im Boden", "Dreifacher Ring", "Lichtsäule");
	private final ThemedColor color = themedColor();
	private final NumberSetting size = number("size", "Größe", 1.5, 0.5, 4, 0.1);
	private final NumberSetting duration = number("duration", "Dauer (Ticks)", 24, 10, 60, 2);
	private final ModeSetting when = mode("when", "Wann", "Beim Springen", "Beim Landen", "Bei beidem");
	private final ModeSetting sparkle = mode("sparkle", "Teilchen dazu", Stream.concat(Stream.of("Keine"), Arrays.stream(Sparkle.names())).toArray(String[]::new));
	private final BoolSetting fall = bool("fall", "Nach tiefem Fall größer", true);
	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;
	private double fallen;

	public JumpCirclesModule() {
		super("jump_circles", "JumpFX", Category.COSMETICS, "Leuchtende Kreise am Boden, wenn du springst oder landest: Magiekreis, Blüte, Sechsecke, Risse und mehr.");
		fall.showIf(() -> when.index() > 0);
	}

	@Override
	protected void onDisable(Minecraft client) {
		circles.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		circles.removeIf(circle -> ++circle.age >= duration.asInt());
		boolean onGround = client.player.onGround();
		if (wasOnGround && !onGround && client.player.getDeltaMovement().y > 0 && when.index() != 1) {
			add(new Vec3(client.player.getX(), client.player.yo + 0.04, client.player.getZ()), 1);
		}
		if (!wasOnGround && onGround && when.index() != 0) {
			add(client.player.position().add(0, 0.04, 0), fall.on() ? (float) Mth.clamp(0.9 + fallen * 0.09, 1, 2.4) : 1);
		}
		fallen = onGround ? 0 : Math.max(fallen, client.player.fallDistance);
		wasOnGround = onGround;
	}

	private void add(Vec3 place, float scale) {
		if (circles.size() > 20) {
			circles.removeFirst();
		}
		circles.add(new Circle(place, scale));
		Sparkle kind = Sparkle.of(sparkle.get());
		if (kind != null) {
			kind.kind(color.argb(), 0.8F).tail(1.5F).ring(place.x, place.y + 0.08, place.z, 12, 0.35 * size.get(), 0.13 * size.get() * scale, 0.05);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Circle circle : circles) {
			float progress = (circle.age + partialTick) / duration.asFloat();
			float open = 1 - (float) Math.pow(1 - Math.min(1, progress * 1.8F), 3);
			float fade = Mth.clamp((1 - progress) * 2, 0, 1);
			int main = Colors.fade(color.followsTheme().on() ? ThemeManager.accentWave((float) (circle.center.x + circle.center.z) * 0.3F) : color.own().argb(), fade);
			int light = Colors.mix(main, Colors.fade(0xFFFFFFFF, fade), 0.35F);
			float big = size.asFloat() * circle.size;
			Vec3 at = circle.center;
			float turn = (float) (at.x * 1.7 + at.z);
			switch (type.index()) {
				case 0 -> canvas.ground(Shape.RUNE, at.x, at.y, at.z, big * open, 0, main, 1, 0, 0, progress * 3 + (float) at.x);
				case 1 -> canvas.ground(Shape.RING, at.x, at.y, at.z, big * 1.15F, 0, main, 1, 0.15F + 0.68F * open, 0.035F, 0);
				case 3 -> {
					// A honeycomb that opens from the middle
					for (int i = 0; i < 7; i++) {
						float angle = turn + i * Mth.TWO_PI / 6;
						float far = i == 6 ? 0 : big * 0.60F * open;
						float late = i == 6 ? 1 : Mth.clamp(progress * 5 - i * 0.12F, 0, 1);
						canvas.ground(Shape.HEX, at.x + Mth.cos(angle) * far, at.y, at.z + Mth.sin(angle) * far, big * 0.36F * late, angle + Mth.PI / 6, main, 1, 0.84F, 0.06F, 0);
					}
				}
				case 4 -> {
					for (int i = 0; i < 8; i++) {
						float angle = turn + progress * 0.8F + i * Mth.TWO_PI / 8;
						float far = big * 0.52F * open;
						canvas.ground(Shape.PETAL, at.x + Mth.cos(angle) * far, at.y + 0.002 * i, at.z + Mth.sin(angle) * far, big * 0.42F * open, -angle + Mth.HALF_PI, i % 2 == 0 ? main : light, 0.7F, 0, 0, 0);
					}
					canvas.ground(Shape.GLOW, at.x, at.y + 0.02, at.z, big * 0.45F * open, 0, Colors.fade(0xFFFFE08A, fade), 1, 0.4F, 0, 0);
				}
				case 5 -> {
					canvas.ground(Shape.STAR, at.x, at.y, at.z, big * open, turn + progress * 1.2F, Colors.fade(main, 0.75F), 1, 0, 0, 0);
					canvas.ground(Shape.RING, at.x, at.y + 0.004, at.z, big * 1.1F * open, 0, light, 1, 0.92F, 0.03F, 0);
				}
				case 6 -> {
					canvas.ground(Shape.CRACKS, at.x, at.y, at.z, big * 1.3F, turn, main, 0.9F, open, 0, turn);
					canvas.ground(Shape.GLOW, at.x, at.y + 0.004, at.z, big * 0.8F, 0, Colors.fade(main, 0.5F), 1, 0.1F, 0, 0);
				}
				case 7 -> {
					for (int i = 0; i < 3; i++) {
						float late = Mth.clamp(progress * 1.6F - i * 0.16F, 0, 1);
						float out = 1 - (1 - late) * (1 - late);
						canvas.ground(Shape.RING, at.x, at.y + 0.003 * i, at.z, big * 1.2F, 0, Colors.fade(i == 1 ? light : main, 1 - late), 1, 0.08F + 0.84F * out, 0.03F, 0);
					}
				}
				case 8 -> {
					canvas.beam(at.x, at.y, at.z, big * 0.55F * (1 - progress), 2.2F + 1.4F * open, Colors.fade(main, 0.7F), progress * 2);
					canvas.ground(Shape.SHOCKWAVE, at.x, at.y, at.z, big * 1.2F, 0, light, 1, 0.1F + 0.85F * open, 0, turn);
				}
				default -> canvas.ground(Shape.SHOCKWAVE, at.x, at.y, at.z, big * 1.1F, 0, Colors.mix(main, Colors.fade(0xFFFFFFFF, fade), 0.25F), 1, 0.1F + 0.85F * open, 0, (float) at.z);
			}
		}
	}
}
