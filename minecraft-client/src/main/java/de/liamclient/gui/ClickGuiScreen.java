package de.liamclient.gui;

import java.util.List;

import de.liamclient.LiamClient;
import de.liamclient.feature.ZoomModule;
import de.liamclient.module.Module;
import de.liamclient.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The client menu (right shift): click an entry to switch it on or off. */
public final class ClickGuiScreen extends Screen {
	private static final int ROW_WIDTH = 190;
	private static final int ROW_HEIGHT = 20;
	private static final int GAP = 4;
	private static final int ON = 0xFF55FF55;
	private static final int OFF = 0xFFFF5555;

	private final ModuleManager modules;

	public ClickGuiScreen(ModuleManager modules) {
		super(Component.literal(LiamClient.NAME));
		this.modules = modules;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, LiamClient.NAME, width / 2, top() - 16, 0xFF55FFFF);

		List<Module> all = modules.all();
		for (int i = 0; i < all.size(); i++) {
			Module module = all.get(i);
			int x = rowX(i);
			int y = rowY(i);
			boolean hovered = isOver(mouseX, mouseY, x, y, ROW_WIDTH);
			graphics.fill(x, y, x + ROW_WIDTH, y + ROW_HEIGHT, hovered ? 0xC0404040 : 0xA0101010);
			graphics.fill(x, y, x + 2, y + ROW_HEIGHT, module.isEnabled() ? ON : OFF);
			graphics.drawString(font, label(module), x + 8, y + 6, 0xFFFFFFFF);
			String state = module.isEnabled() ? "AN" : "AUS";
			graphics.drawString(font, state, x + ROW_WIDTH - 6 - font.width(state), y + 6, module.isEnabled() ? ON : OFF);
		}

		int x = editButtonX();
		int y = editButtonY();
		graphics.fill(x, y, x + ROW_WIDTH, y + ROW_HEIGHT, isOver(mouseX, mouseY, x, y, ROW_WIDTH) ? 0xE02A6FBF : 0xC01E4F8A);
		graphics.drawCenteredString(font, "Anzeigen verschieben", x + ROW_WIDTH / 2, y + 6, 0xFFFFFFFF);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x70000000);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		List<Module> all = modules.all();
		for (int i = 0; i < all.size(); i++) {
			if (isOver(event.x(), event.y(), rowX(i), rowY(i), ROW_WIDTH)) {
				all.get(i).toggle();
				LiamClient.saveConfig();
				return true;
			}
		}
		if (isOver(event.x(), event.y(), editButtonX(), editButtonY(), ROW_WIDTH)) {
			minecraft.setScreen(new HudEditScreen(modules, this));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// The key that opened the menu closes it again.
		if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	/** Middle of the entry for a module in GUI pixels (used by the in-game test). */
	public int[] entryCenter(int index) {
		return new int[] {rowX(index) + ROW_WIDTH / 2, rowY(index) + ROW_HEIGHT / 2};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private String label(Module module) {
		if (module instanceof ZoomModule zoom) {
			return module.name() + " (" + zoom.key().getTranslatedKeyMessage().getString() + " halten)";
		}
		return module.name();
	}

	private int rows() {
		return (modules.all().size() + 1) / 2;
	}

	private int top() {
		return Math.max(20, (height - (rows() + 1) * (ROW_HEIGHT + GAP)) / 2);
	}

	private int rowX(int index) {
		return index < rows() ? width / 2 - ROW_WIDTH - GAP / 2 : width / 2 + GAP / 2;
	}

	private int rowY(int index) {
		return top() + (index % rows()) * (ROW_HEIGHT + GAP);
	}

	private int editButtonX() {
		return width / 2 - ROW_WIDTH / 2;
	}

	private int editButtonY() {
		return top() + rows() * (ROW_HEIGHT + GAP) + GAP;
	}

	private static boolean isOver(double mouseX, double mouseY, int x, int y, int rowWidth) {
		return mouseX >= x && mouseX < x + rowWidth && mouseY >= y && mouseY < y + ROW_HEIGHT;
	}
}
