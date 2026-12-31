package de.liamclient.visual;

import de.liamclient.gui.Theme;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;
import de.liamclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class CrosshairModule extends Module {
	private final NumberSetting length = number("length", "Länge", 4, 1, 12, 1);
	private final NumberSetting gap = number("gap", "Abstand", 2, 0, 8, 1);
	private final BoolSetting dot = bool("dot", "Punkt in der Mitte", false);

	public CrosshairModule() {
		super("crosshair", "Eigenes Fadenkreuz", Category.VISUAL, "Ersetzt das normale Fadenkreuz.");
	}

	public void draw(GuiGraphics graphics, Minecraft client) {
		if (!client.options.getCameraType().isFirstPerson()) {
			return;
		}
		int x = graphics.guiWidth() / 2;
		int y = graphics.guiHeight() / 2;
		int g = gap.asInt();
		int l = length.asInt();
		int color = Theme.accent();
		graphics.fill(x - g - l, y, x - g, y + 1, color);
		graphics.fill(x + g + 1, y, x + g + l + 1, y + 1, color);
		graphics.fill(x, y - g - l, x + 1, y - g, color);
		graphics.fill(x, y + g + 1, x + 1, y + g + l + 1, color);
		if (dot.on()) {
			graphics.fill(x, y, x + 1, y + 1, color);
		}
	}
}
