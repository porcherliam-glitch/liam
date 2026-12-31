package de.liamclient.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import de.liamclient.LiamClient;
import de.liamclient.Modules;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;
import de.liamclient.setting.ModeSetting;
import de.liamclient.setting.NumberSetting;
import de.liamclient.setting.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * The client menu (right shift): categories on the left, modules on the right. Click a module
 * to switch it, right click (or the arrow) for its settings, just type to search.
 */
public final class ClickGuiScreen extends Screen {
	private static final int SIDEBAR = 92;
	private static final int ROW = 20;
	private static final int STEP = 22;
	private static final int HEADER = 30;
	private static final int BACK = 54;

	/** Remembered while the game runs. Null means the favorites. */
	private static Category selected = Category.COMBAT;

	private Module opened;
	private String search = "";
	private int scroll;
	private NumberSetting dragged;
	private boolean waitingForKey;

	private int left;
	private int top;
	private int windowWidth;
	private int windowHeight;

	public ClickGuiScreen() {
		super(Component.literal(LiamClient.NAME));
	}

	@Override
	protected void init() {
		windowWidth = Math.min(430, width - 16);
		windowHeight = Math.min(250, height - 12);
		left = (width - windowWidth) / 2;
		top = (height - windowHeight) / 2;
	}

	// Drawing

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Draw.round(graphics, left, top, windowWidth, windowHeight, 9, Theme.WINDOW);
		Draw.round(graphics, left, top, SIDEBAR, windowHeight, 9, Theme.SIDEBAR);
		renderSidebar(graphics, mouseX, mouseY);
		if (opened == null) {
			renderList(graphics, mouseX, mouseY);
		} else {
			renderSettings(graphics, mouseX, mouseY);
		}
	}

	private void renderSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(font, LiamClient.NAME, left + 10, top + 9, Theme.accent());
		graphics.drawString(font, "1.21.11", left + 10, top + 19, Theme.MUTED);
		for (int i = 0; i <= Category.values().length; i++) {
			Category category = category(i);
			int y = sidebarY(i);
			boolean active = category == selected && search.isEmpty();
			if (active || isOver(mouseX, mouseY, left + 6, y, SIDEBAR - 12, 17)) {
				Draw.round(graphics, left + 6, y, SIDEBAR - 12, 17, 5, active ? Theme.FIELD : Theme.HOVER);
			}
			if (active) {
				Draw.round(graphics, left + 9, y + 4, 2, 9, 1, Theme.accent());
			}
			String title = category == null ? "Favoriten" : category.title();
			graphics.drawString(font, title, left + 16, y + 5, active ? Theme.TEXT : Theme.MUTED);
		}
		int y = editButtonY();
		Draw.round(graphics, left + 6, y, SIDEBAR - 12, 16, 5,
				isOver(mouseX, mouseY, left + 6, y, SIDEBAR - 12, 16) ? Theme.HOVER : Theme.FIELD);
		graphics.drawCenteredString(font, "HUD ändern", left + SIDEBAR / 2, y + 4, Theme.TEXT);
	}

	private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
		Draw.round(graphics, listX(), top + 8, listWidth(), 16, 5, Theme.FIELD);
		boolean empty = search.isEmpty();
		graphics.drawString(font, empty ? "Module suchen..." : search + "_", listX() + 7, top + 12, empty ? Theme.MUTED : Theme.TEXT);

		List<Module> modules = visible();
		graphics.enableScissor(listX(), listTop(), listX() + listWidth(), listBottom());
		for (int i = 0; i < modules.size(); i++) {
			Module module = modules.get(i);
			int x = columnX(i);
			int y = rowY(i / 2);
			if (y + ROW < listTop() || y > listBottom()) {
				continue;
			}
			boolean hovered = isOver(mouseX, mouseY, x, y, columnWidth(), ROW) && mouseY >= listTop() && mouseY < listBottom();
			Draw.round(graphics, x, y, columnWidth(), ROW, 5, hovered ? Theme.HOVER : Theme.FIELD);
			graphics.drawString(font, module.isFavorite() ? "★" : "☆", x + 5, y + 6, module.isFavorite() ? 0xFFFFD24A : Theme.MUTED);
			int nameWidth = columnWidth() - 58;
			graphics.drawString(font, Draw.fit(font, module.name(), nameWidth), x + 17, y + 6,
					module.isEnabled() || !module.toggleable() ? Theme.TEXT : Theme.MUTED);
			graphics.drawString(font, "›", x + columnWidth() - 33, y + 6, Theme.MUTED);
			if (module.toggleable()) {
				Draw.toggle(graphics, x + columnWidth() - 23, y + 5, module.isEnabled());
			}
		}
		graphics.disableScissor();
		if (modules.isEmpty()) {
			String text = selected == null && search.isEmpty() ? "Klicke bei einem Modul auf den Stern." : "Nichts gefunden.";
			graphics.drawCenteredString(font, text, listX() + listWidth() / 2, listTop() + 20, Theme.MUTED);
		}
	}

	private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
		Draw.round(graphics, listX(), top + 8, BACK, 16, 5, isOver(mouseX, mouseY, listX(), top + 8, BACK, 16) ? Theme.HOVER : Theme.FIELD);
		graphics.drawCenteredString(font, "‹ Zurück", listX() + BACK / 2, top + 12, Theme.TEXT);
		graphics.drawString(font, opened.name(), listX() + BACK + 8, top + 12, Theme.accent());
		graphics.drawString(font, Draw.fit(font, opened.description(), listWidth()), listX(), listTop(), Theme.MUTED);

		graphics.enableScissor(listX(), settingsTop(), listX() + listWidth(), listBottom());
		for (int i = 0; i < settingRows(); i++) {
			int y = settingY(i);
			Draw.round(graphics, listX(), y, listWidth(), ROW, 5, Theme.FIELD);
			Setting<?> setting = i < opened.settings().size() ? opened.settings().get(i) : null;
			if (setting == null) {
				graphics.drawString(font, "Taste", listX() + 8, y + 6, Theme.TEXT);
				drawRight(graphics, waitingForKey ? "Taste drücken..." : keyName(opened.key()), y, waitingForKey ? Theme.accent() : Theme.MUTED);
				continue;
			}
			graphics.drawString(font, setting.name(), listX() + 8, y + 6, Theme.TEXT);
			switch (setting) {
				case BoolSetting bool -> Draw.toggle(graphics, listX() + listWidth() - 26, y + 5, bool.on());
				case ModeSetting mode -> drawRight(graphics, "< " + mode.get() + " >", y, Theme.accent());
				case NumberSetting number -> {
					drawRight(graphics, number.display(), y, Theme.TEXT);
					Draw.round(graphics, sliderX(), y + 8, sliderWidth(), 4, 2, Theme.SWITCH_OFF);
					int filled = (int) Math.round(number.fraction() * sliderWidth());
					Draw.round(graphics, sliderX(), y + 8, filled, 4, 2, Theme.accent());
					Draw.round(graphics, sliderX() + filled - 3, y + 7, 6, 6, 3, 0xFFFFFFFF);
				}
				default -> {
				}
			}
		}
		graphics.disableScissor();
	}

	private void drawRight(GuiGraphics graphics, String text, int y, int color) {
		graphics.drawString(font, text, listX() + listWidth() - 8 - font.width(text), y + 6, color);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x60000000);
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = event.x();
		double y = event.y();
		if (waitingForKey) {
			waitingForKey = false;
			return true;
		}
		for (int i = 0; i <= Category.values().length; i++) {
			if (isOver(x, y, left + 6, sidebarY(i), SIDEBAR - 12, 17)) {
				selected = category(i);
				search = "";
				opened = null;
				scroll = 0;
				return true;
			}
		}
		if (isOver(x, y, left + 6, editButtonY(), SIDEBAR - 12, 16)) {
			minecraft.setScreen(new HudEditScreen(this));
			return true;
		}
		if (opened == null) {
			clickList(x, y, event.button());
		} else {
			clickSettings(x, y, event.button());
		}
		return true;
	}

	private void clickList(double x, double y, int button) {
		if (y < listTop() || y >= listBottom()) {
			return;
		}
		List<Module> modules = visible();
		for (int i = 0; i < modules.size(); i++) {
			Module module = modules.get(i);
			int rowX = columnX(i);
			if (!isOver(x, y, rowX, rowY(i / 2), columnWidth(), ROW)) {
				continue;
			}
			if (x < rowX + 15) {
				module.setFavorite(!module.isFavorite());
			} else if (button == 1 || !module.toggleable() || x >= rowX + columnWidth() - 38 && x < rowX + columnWidth() - 25) {
				open(module);
				return;
			} else {
				module.toggle();
			}
			LiamClient.saveConfig();
			return;
		}
	}

	private void clickSettings(double x, double y, int button) {
		if (isOver(x, y, listX(), top + 8, BACK, 16)) {
			open(null);
			return;
		}
		if (y < settingsTop() || y >= listBottom()) {
			return;
		}
		for (int i = 0; i < settingRows(); i++) {
			if (!isOver(x, y, listX(), settingY(i), listWidth(), ROW)) {
				continue;
			}
			if (i >= opened.settings().size()) {
				waitingForKey = true;
				return;
			}
			switch (opened.settings().get(i)) {
				case BoolSetting bool -> bool.set(!bool.on());
				case ModeSetting mode -> mode.cycle(button == 1 ? -1 : 1);
				case NumberSetting number -> {
					dragged = number;
					number.setFraction((x - sliderX()) / sliderWidth());
				}
				default -> {
				}
			}
			LiamClient.saveConfig();
			return;
		}
	}

	private void open(Module module) {
		opened = module;
		scroll = 0;
		waitingForKey = false;
		dragged = null;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragged == null) {
			return false;
		}
		dragged.setFraction((event.x() - sliderX()) / sliderWidth());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragged != null) {
			dragged = null;
			LiamClient.saveConfig();
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		int contentHeight = opened == null ? (visible().size() + 1) / 2 * STEP : settingRows() * STEP;
		int viewHeight = listBottom() - (opened == null ? listTop() : settingsTop());
		scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - viewHeight), scroll - vertical * STEP));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (waitingForKey) {
			boolean clear = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
			opened.setKey(clear ? Module.NO_KEY : key);
			waitingForKey = false;
			LiamClient.saveConfig();
			return true;
		}
		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			onClose();
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && opened != null) {
			open(null);
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE && !search.isEmpty()) {
			search = "";
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
			search = search.substring(0, search.length() - 1);
			scroll = 0;
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (opened == null && !waitingForKey && event.isAllowedChatCharacter() && search.length() < 24) {
			search += event.codepointAsString();
			scroll = 0;
		}
		return true;
	}

	@Override
	public void onClose() {
		LiamClient.saveConfig();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// Layout

	/** Middle of a module entry in the current list, or null (used by the in-game test). */
	public int[] entryCenter(String moduleId) {
		List<Module> modules = visible();
		for (int i = 0; i < modules.size(); i++) {
			if (modules.get(i).id().equals(moduleId)) {
				return new int[] {columnX(i) + columnWidth() / 2 - 10, rowY(i / 2) + ROW / 2};
			}
		}
		return null;
	}

	/** Middle of the "move the HUD" button (used by the in-game test). */
	public int[] editButtonCenter() {
		return new int[] {left + SIDEBAR / 2, editButtonY() + 8};
	}

	/** Middle of a sidebar entry (used by the in-game test). */
	public int[] categoryCenter(Category category) {
		int index = category == null ? 0 : category.ordinal() + 1;
		return new int[] {left + SIDEBAR / 2, sidebarY(index) + 8};
	}

	private List<Module> visible() {
		if (!search.isEmpty()) {
			String needle = search.toLowerCase(Locale.ROOT);
			return Modules.all().stream().filter(module -> module.name().toLowerCase(Locale.ROOT).contains(needle)).toList();
		}
		List<Module> result = new ArrayList<>();
		for (Module module : Modules.all()) {
			if (selected == null ? module.isFavorite() : module.category() == selected) {
				result.add(module);
			}
		}
		return result;
	}

	private static Category category(int index) {
		return index == 0 ? null : Category.values()[index - 1];
	}

	private int sidebarY(int index) {
		return top + HEADER + 3 + index * Math.min(19, (windowHeight - HEADER - 26) / (Category.values().length + 1));
	}

	private int editButtonY() {
		return top + windowHeight - 21;
	}

	private int listX() {
		return left + SIDEBAR + 8;
	}

	private int listWidth() {
		return windowWidth - SIDEBAR - 16;
	}

	private int listTop() {
		return top + HEADER;
	}

	private int listBottom() {
		return top + windowHeight - 7;
	}

	private int columnWidth() {
		return (listWidth() - 4) / 2;
	}

	private int columnX(int index) {
		return listX() + (index % 2) * (columnWidth() + 4);
	}

	private int rowY(int row) {
		return listTop() + row * STEP - scroll;
	}

	private int settingsTop() {
		return listTop() + 13;
	}

	private int settingY(int row) {
		return settingsTop() + row * STEP - scroll;
	}

	private int settingRows() {
		return opened.settings().size() + (opened.toggleable() ? 1 : 0);
	}

	private int sliderX() {
		return listX() + listWidth() / 2 - 10;
	}

	private int sliderWidth() {
		return listWidth() / 2 - 30;
	}

	private static String keyName(int key) {
		return key == Module.NO_KEY ? "keine" : InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
	}

	private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
