package de.novaclient.feature.render;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;

/** Marks dark places where monsters can appear. */
public final class LightEspModule extends Module implements WorldEffect {
	private final NumberSetting range = number("range", "Umkreis", 12, 4, 24, 2);
	private final List<BlockPos> dark = new ArrayList<>();
	private final List<Boolean> always = new ArrayList<>();
	private int ticks;

	public LightEspModule() {
		super("light_esp", "Light Debug", Category.RENDER, "Markiert dunkle Stellen, an denen Monster erscheinen können.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (ticks++ % 10 != 0) {
			return;
		}
		dark.clear();
		always.clear();
		BlockPos center = client.player.blockPosition();
		int radius = range.asInt();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 4, radius))) {
			BlockPos below = pos.below();
			if (client.level.getBrightness(LightLayer.BLOCK, pos) == 0 && client.level.isEmptyBlock(pos)
					&& client.level.getBlockState(below).isFaceSturdy(client.level, below, Direction.UP)) {
				dark.add(pos.immutable());
				always.add(client.level.getBrightness(LightLayer.SKY, pos) < 8);
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (int i = 0; i < dark.size(); i++) {
			BlockPos pos = dark.get(i);
			int color = always.get(i) ? ThemeManager.ERROR : ThemeManager.WARNING;
			canvas.ground(Shape.RING, pos.getX() + 0.5, pos.getY() + 0.02, pos.getZ() + 0.5, 0.46F, 0, Colors.fade(color, 0.8F), 0.6F, 0.62F, 0.09F, 0);
		}
	}
}
