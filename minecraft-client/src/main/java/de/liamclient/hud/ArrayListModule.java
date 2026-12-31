package de.liamclient.hud;

import java.util.Comparator;
import java.util.List;

import de.liamclient.Modules;
import de.liamclient.gui.Draw;
import de.liamclient.gui.Theme;
import de.liamclient.module.Category;
import de.liamclient.module.HudModule;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** The names of all active modules, longest first. */
public final class ArrayListModule extends HudModule {
	private static final int ROW = 12;

	public ArrayListModule() {
		super("array_list", "Aktive Module", "Liste der eingeschalteten Module.", 0.99, 0.02);
	}

	private static List<String> names(Minecraft client, boolean preview) {
		List<String> names = Modules.all().stream()
				.filter(module -> module.isEnabled() && module.listed() && module.category() != Category.HUD && module.category() != Category.MISC)
				.map(Module::name)
				.sorted(Comparator.comparingInt((String name) -> client.font.width(name)).reversed())
				.toList();
		return names.isEmpty() && preview ? List.of("Aktive Module") : names;
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		return names(client, preview).stream().mapToInt(name -> client.font.width(name) + 12).max().orElse(0);
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return names(client, preview).size() * ROW;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		int width = width(client, preview);
		boolean rightAligned = relativeX() > 0.5;
		int rowY = y;
		for (String name : names(client, preview)) {
			int rowWidth = client.font.width(name) + 12;
			int rowX = rightAligned ? x + width - rowWidth : x;
			Draw.round(graphics, rowX, rowY, rowWidth, ROW - 1, 4, Theme.PILL);
			Draw.round(graphics, rightAligned ? rowX + rowWidth - 3 : rowX + 1, rowY + 2, 2, ROW - 5, 1, Theme.accent());
			graphics.drawString(client.font, name, rowX + (rightAligned ? 4 : 7), rowY + 2, Theme.TEXT);
			rowY += ROW;
		}
	}
}
