package de.liamclient.gui;

import java.util.List;

import de.liamclient.LiamClient;
import de.liamclient.module.HudModule;
import de.liamclient.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD boxes to where you want them. */
public final class HudEditScreen extends Screen {
	private final ModuleManager modules;
	private final Screen parent;
	private HudModule dragged;
	private double grabX;
	private double grabY;

	public HudEditScreen(ModuleManager modules, Screen parent) {
		super(Component.literal("Anzeigen verschieben"));
		this.modules = modules;
		this.parent = parent;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, "Kästen mit der Maus ziehen – ESC zum Speichern", width / 2, height / 2 - 24, 0xFFFFFFFF);
		for (HudModule module : enabled()) {
			int boxWidth = module.width(minecraft, true);
			int boxHeight = module.height(minecraft, true);
			int x = module.x(width, boxWidth);
			int y = module.y(height, boxHeight);
			module.draw(graphics, minecraft, x, y, true);
			graphics.renderOutline(x - 1, y - 1, boxWidth + 2, boxHeight + 2, module == dragged ? 0xFF55FFFF : 0x80FFFFFF);
		}
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x50000000);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			// Last drawn is on top, so search backwards.
			List<HudModule> boxes = enabled();
			for (int i = boxes.size() - 1; i >= 0; i--) {
				HudModule module = boxes.get(i);
				int boxWidth = module.width(minecraft, true);
				int boxHeight = module.height(minecraft, true);
				int x = module.x(width, boxWidth);
				int y = module.y(height, boxHeight);
				if (event.x() >= x && event.x() < x + boxWidth && event.y() >= y && event.y() < y + boxHeight) {
					dragged = module;
					grabX = event.x() - x;
					grabY = event.y() - y;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragged == null) {
			return super.mouseDragged(event, deltaX, deltaY);
		}
		dragged.moveTo((int) Math.round(event.x() - grabX), (int) Math.round(event.y() - grabY), width, height,
				dragged.width(minecraft, true), dragged.height(minecraft, true));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragged = null;
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		LiamClient.saveConfig();
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private List<HudModule> enabled() {
		return modules.hudModules().stream().filter(HudModule::isEnabled).toList();
	}
}
