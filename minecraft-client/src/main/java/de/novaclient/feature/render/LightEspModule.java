package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.AreaScanner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/** Marks dark places where monsters can appear. */
public final class LightEspModule extends Module implements WorldEffect {
	private final NumberSetting range = number("range", "Umkreis", 12, 4, 24, 2);
	private final BoolSetting night = bool("night", "Auch Stellen, die nur nachts dunkel sind", true);
	private final ModeSetting style = mode("style", "Aussehen", "Ring", "Fläche", "Kreuz aus Licht", "Weiche Kachel", "Kleiner Totenkopf");
	private final NumberSetting size = number("size", "Größe (%)", 92, 20, 100, 2);
	private final BoolSetting fade = bool("fade", "Zum Rand hin blasser", true);
	private final BoolSetting count = bool("count", "Anzahl melden, wenn alles hell ist", true);
	private int before = -1;
	private final ColorSetting always = color("always", "Farbe: immer dunkel", 0xFFFF5C7A, false);
	private final ColorSetting nightColor = color("night_color", "Farbe: nur nachts dunkel", 0xFFFFC857, false);
	private final AreaScanner<Boolean> scanner = new AreaScanner<>(LightEspModule::isDark);

	public LightEspModule() {
		super("light_esp", "Light Debug", Category.RENDER, "Markiert dunkle Stellen, an denen Monster erscheinen können.");
		nightColor.showIf(night::on);
	}

	@Override
	protected void onDisable(Minecraft client) {
		scanner.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		scanner.tick(client, range.asInt(), 6, 4, 4);
		int now = scanner.found().size();
		if (count.on() && before > 0 && now == 0) {
			Toasts.success(name(), "Hier ist jetzt alles hell, keine Monster mehr");
		}
		before = now;
	}

	/** True for dark at any time, false for only at night, null for bright. */
	private static Boolean isDark(ClientLevel level, BlockPos pos) {
		if (!level.isEmptyBlock(pos)) {
			return null;
		}
		BlockPos below = pos.below();
		if (level.isEmptyBlock(below) || level.getBrightness(LightLayer.BLOCK, pos) != 0 || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
			return null;
		}
		return level.getBrightness(LightLayer.SKY, pos) < 8;
	}

	/** For the test. */
	public int count() {
		return scanner.found().size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float half = size.asFloat() / 200;
		for (AreaScanner.Hit<Boolean> spot : scanner.found()) {
			if (!spot.value() && !night.on()) {
				continue;
			}
			BlockPos pos = spot.pos();
			int color = (spot.value() ? always : nightColor).argb();
			if (fade.on()) {
				color = Colors.fade(color, (float) Mth.clamp(1.6 - client.player.position().distanceTo(Vec3.atCenterOf(pos)) / range.get() * 1.3, 0.15, 1));
			}
			double x = pos.getX() + 0.5;
			double y = pos.getY() + 0.02;
			double z = pos.getZ() + 0.5;
			switch (style.index()) {
				case 1 -> canvas.ground(Shape.SOLID, x, y, z, half, 0, Colors.fade(color, 0.32F), 0.4F, 0, 0, 0);
				case 2 -> {
					canvas.ribbon(new Vec3(x - half, y, z - half), new Vec3(x + half, y, z + half), 0.03F, 0.03F, color, color, 0.5F);
					canvas.ribbon(new Vec3(x - half, y, z + half), new Vec3(x + half, y, z - half), 0.03F, 0.03F, color, color, 0.5F);
				}
				case 3 -> {
					canvas.ground(Shape.PLATE, x, y, z, half, 0, Colors.fade(color, 0.26F), 0.5F, 0.35F, 0.1F, 0);
					canvas.ground(Shape.GLOW, x, y + 0.005, z, half, 0, Colors.fade(color, 0.5F), 1, 0.2F, 0, 0);
				}
				case 4 -> {
					canvas.ground(Shape.GLOW, x, y, z, half, 0, Colors.fade(color, 0.45F), 1, 0, 0, 0);
					canvas.billboard(Shape.SKULL, x, y + 0.28, z, 0.22F * size.asFloat() / 100, 0, color, 0.4F, 0, 0, 0);
				}
				default -> canvas.ground(Shape.RING, x, y, z, half, 0, Colors.fade(color, 0.8F), 0.6F, 0.62F, 0.09F, 0);
			}
		}
	}
}
