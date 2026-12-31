package de.liamclient.hud;

import de.liamclient.module.HudModule;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;

/** Shows WASD, both mouse buttons and the jump key and lights them up while pressed. */
public final class KeystrokesModule extends HudModule {
	private static final int KEY = 20;
	private static final int GAP = 2;
	private static final int WIDTH = 3 * KEY + 2 * GAP;
	private static final int BAR = 12;
	private static final int HEIGHT = 2 * KEY + KEY + BAR + 3 * GAP;
	private static final int PRESSED = 0xC0FFFFFF;
	private static final int PRESSED_TEXT = 0xFF000000;

	private final CpsModule cps;

	public KeystrokesModule(CpsModule cps) {
		super("keystrokes", "Tastenanzeige", true, 0.01, 0.5);
		this.cps = cps;
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		return WIDTH;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return HEIGHT;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		Options options = client.options;
		int step = KEY + GAP;

		key(graphics, client, options.keyUp, "W", x + step, y, KEY, KEY);
		key(graphics, client, options.keyLeft, "A", x, y + step, KEY, KEY);
		key(graphics, client, options.keyDown, "S", x + step, y + step, KEY, KEY);
		key(graphics, client, options.keyRight, "D", x + 2 * step, y + step, KEY, KEY);

		int mouseWidth = (WIDTH - GAP) / 2;
		key(graphics, client, options.keyAttack, "LMB " + cps.leftCps(), x, y + 2 * step, mouseWidth, KEY);
		key(graphics, client, options.keyUse, "RMB " + cps.rightCps(), x + mouseWidth + GAP, y + 2 * step, mouseWidth, KEY);

		key(graphics, client, options.keyJump, "———", x, y + 3 * step, WIDTH, BAR);
	}

	private void key(GuiGraphics graphics, Minecraft client, KeyMapping mapping, String label, int x, int y, int width, int height) {
		boolean pressed = mapping.isDown();
		graphics.fill(x, y, x + width, y + height, pressed ? PRESSED : BACKGROUND);
		int textX = x + (width - client.font.width(label)) / 2;
		int textY = y + (height - client.font.lineHeight) / 2 + 1;
		graphics.drawString(client.font, label, textX, textY, pressed ? PRESSED_TEXT : TEXT, false);
	}
}
