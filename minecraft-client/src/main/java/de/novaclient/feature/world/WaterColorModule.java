package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Water in another color. Chunks are built again after a change. */
public final class WaterColorModule extends Module {
	private final ThemedColor color = themedColor();
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private int shown;

	public WaterColorModule() {
		super("water_color", "Water Color", Category.WORLD, "Färbt Wasser in deiner Farbe.");
	}

	public int change(int original) {
		return isEnabled() ? Colors.mix(original, color.argb(), strength.asFloat() / 100) & 0xFFFFFF : original;
	}

	@Override
	protected void onEnable(Minecraft client) {
		rebuild(client);
	}

	@Override
	protected void onDisable(Minecraft client) {
		rebuild(client);
	}

	@Override
	public void onTick(Minecraft client) {
		// The theme color drifts a little; only real changes count.
		int now = color.followsTheme().on() ? ThemeManager.primary() : color.own().argb();
		now = now * 31 + strength.asInt();
		if (now != shown && client.screen == null) {
			shown = now;
			rebuild(client);
		}
	}

	private static void rebuild(Minecraft client) {
		if (client.level != null) {
			client.level.clearTintCaches();
			client.levelRenderer.allChanged();
		}
	}
}
