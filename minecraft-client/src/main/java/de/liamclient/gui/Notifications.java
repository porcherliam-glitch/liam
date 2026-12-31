package de.liamclient.gui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import de.liamclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Short messages above the hotbar, for example when a key switches a module. */
public final class Notifications {
	private static final long LIFETIME = 2000;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private record Entry(String text, int color, long until) {
	}

	private Notifications() {
	}

	public static void show(String text, boolean positive) {
		if (!Modules.CLIENT.notifications()) {
			return;
		}
		ENTRIES.add(new Entry(text, positive ? 0xFF55FF88 : 0xFFFF6B6B, System.currentTimeMillis() + LIFETIME));
		while (ENTRIES.size() > 4) {
			ENTRIES.removeFirst();
		}
	}

	public static void render(GuiGraphics graphics, Minecraft client) {
		long now = System.currentTimeMillis();
		int y = graphics.guiHeight() - 82;
		for (Iterator<Entry> iterator = ENTRIES.iterator(); iterator.hasNext();) {
			if (iterator.next().until() <= now) {
				iterator.remove();
			}
		}
		for (Entry entry : ENTRIES.reversed()) {
			int width = client.font.width(entry.text()) + 22;
			int x = (graphics.guiWidth() - width) / 2;
			Draw.pill(graphics, x, y, width, 15);
			Draw.round(graphics, x + 6, y + 5, 5, 5, 3, entry.color());
			graphics.drawString(client.font, entry.text(), x + 16, y + 4, Theme.TEXT);
			y -= 17;
		}
	}
}
