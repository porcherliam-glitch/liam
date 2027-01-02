package de.novaclient.ui.hudeditor;

import java.util.IdentityHashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.module.HudModule;
import de.novaclient.ui.HudRoom;
import net.minecraft.client.Minecraft;

/** Where a display is right now, in menu units. */
record HudBox(HudModule module, float x, float y, float width, float height, float scale) {
	/** How far displays made room for others, in menu units; see {@link HudRoom}. */
	static final Map<HudModule, Float> ROOM = new IdentityHashMap<>();

	/** @param unit real pixels per menu unit */
	static HudBox of(HudModule module, float unit) {
		Minecraft client = Minecraft.getInstance();
		Window window = client.getWindow();
		float pixels = module.pixelsPerUnit();
		float boxWidth = module.width(client, true) * pixels;
		float boxHeight = module.height(client, true) * pixels;
		float room = module.isAtHome() ? ROOM.getOrDefault(module, 0F) : 0;
		return new HudBox(module, module.x(window.getWidth(), boxWidth) / unit, module.y(window.getHeight(), boxHeight) / unit + room,
				boxWidth / unit, boxHeight / unit, pixels / unit);
	}

	boolean contains(double mouseX, double mouseY) {
		return mouseX >= x - 2 && mouseX < x + width + 2 && mouseY >= y - 2 && mouseY < y + height + 2;
	}

	void moveTo(float newX, float newY, float screenWidth, float screenHeight) {
		module.moveTo(newX, newY, screenWidth, screenHeight, width, height);
	}
}
