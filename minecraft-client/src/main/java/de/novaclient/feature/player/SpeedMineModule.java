package de.novaclient.feature.player;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.mixin.MultiPlayerGameModeAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;

/** Blocks break a little earlier. The mixin of the game mode asks for the share. */
public final class SpeedMineModule extends Module implements ScreenOverlay {
	private final NumberSetting share = number("share", "Fertig bei (%)", 75, 70, 99, 1);
	private final BoolSetting tool = bool("tool", "Nur mit passendem Werkzeug", false);
	private final BoolSetting ring = bool("ring", "Fortschritt als Ring am Fadenkreuz", true);
	private final ThemedColor color = themedColor();
	private final Anim shown = new Anim(0);

	public SpeedMineModule() {
		super("speed_mine", "Speed Mine", Category.PLAYER, "Baut Blöcke schneller ab (bis 30 %) und zeigt den Fortschritt als Ring am Fadenkreuz.");
	}

	public float share() {
		if (!isEnabled()) {
			return 1;
		}
		Minecraft client = Minecraft.getInstance();
		if (tool.on() && client.player != null && client.hitResult instanceof BlockHitResult hit && !client.player.hasCorrectToolForDrops(client.level.getBlockState(hit.getBlockPos()))) {
			return 1;
		}
		return share.asFloat() / 100;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		boolean digging = ring.on() && client.gameMode != null && client.gameMode.isDestroying();
		float done = digging ? Math.min(1, ((MultiPlayerGameModeAccessor) client.gameMode).nova$destroyProgress() / share()) : 0;
		float progress = shown.glide(done, done > shown.get() ? 30 : 14);
		if (progress > 0.01F) {
			int tint = Colors.mix(color.argb(), ThemeManager.SUCCESS, progress);
			canvas.arc(width / 2, height / 2, 15, 2.4F, 0, 1, 0x38000000, 0x38000000);
			canvas.arc(width / 2, height / 2, 15, 2.4F, 0, progress, tint, Colors.mix(tint, 0xFFFFFFFF, 0.35F));
		}
	}
}
