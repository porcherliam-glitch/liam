package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Water in another color. Chunks are built again after a change. */
public final class WaterColorModule extends Module {
	private static final int[] PRESETS = {0, 0xFF1FD8D0, 0xFF0B3F8C, 0xFF39E06A, 0xFFFF5FA8, 0xFFFF4A1F, 0xFF12121C, 0xFFB06AFF};
	private final ModeSetting preset = mode("preset", "Farbe", "Eigene Farbe", "Karibik", "Tiefsee", "Gift", "Erdbeere", "Lava", "Tinte", "Lavendel");
	private final ThemedColor color = themedColor();
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private int shown;

	private int paint() {
		return preset.index() == 0 ? color.argb() : PRESETS[preset.index()];
	}

	public WaterColorModule() {
		super("water_color", "Water Color", Category.WORLD, "Färbt Wasser in deiner Farbe oder wie Karibik, Tiefsee, Gift, Lava, Tinte und mehr.");
		color.followsTheme().showIf(() -> preset.index() == 0);
		color.own().showIf(() -> preset.index() == 0);
	}

	public int change(int original) {
		return isEnabled() ? Colors.mix(original, paint(), strength.asFloat() / 100) & 0xFFFFFF : original;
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
		int now = preset.index() > 0 ? PRESETS[preset.index()] : color.followsTheme().on() ? ThemeManager.primary() : color.own().argb();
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
