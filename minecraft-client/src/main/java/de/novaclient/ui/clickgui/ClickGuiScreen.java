package de.novaclient.ui.clickgui;

import java.nio.file.Path;
import java.util.List;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.setting.KeyRow;
import de.novaclient.ui.setting.SettingsGroup;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.ui.theme.ThemePreset;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The NOVA menu. */
public final class ClickGuiScreen extends NovaScreen {
	private static final float MAX_WIDTH = 1000;
	private static final float MAX_HEIGHT = 630;

	/** Where the user dragged the window, kept while the game runs. */
	private static float offsetX;
	private static float offsetY;

	private final MenuState state = new MenuState();
	private final HeaderComponent header = new HeaderComponent(this, state);
	private final SidebarComponent sidebar = new SidebarComponent(this, state);
	private final ModuleGridComponent grid = new ModuleGridComponent(this, state);
	private final SettingsPageComponent page = new SettingsPageComponent(this);
	private final StatusBarComponent status = new StatusBarComponent(this);
	private final Anim panelOpen = new Anim(0);
	private SettingsPanelComponent panel;
	private boolean panelFloats;
	private boolean pageShown;
	private boolean keyboard;

	private float left;
	private float top;
	private float depthX;
	private float depthY;
	private float windowWidth;
	private float windowHeight;

	public ClickGuiScreen() {
		super("NOVA Client");
		header.search().onSubmit(text -> {
			ui.input().focus(null);
			keyboard = true;
			grid.selectFirst();
		});
	}

	// Layout

	@Override
	protected void layout(float screenWidth, float screenHeight) {
		windowWidth = Math.min(MAX_WIDTH, screenWidth - 24);
		windowHeight = Math.min(MAX_HEIGHT, screenHeight - 20);
		float freeX = (screenWidth - windowWidth) / 2;
		float freeY = (screenHeight - windowHeight) / 2;
		offsetX = Math.max(-freeX, Math.min(freeX, offsetX));
		offsetY = Math.max(-freeY, Math.min(freeY, offsetY));
		left = freeX + offsetX;
		top = freeY + offsetY;

		float sidebarWidth = windowWidth < 640 ? 58 : windowWidth < 860 ? 164 : 188;
		sidebar.setBounds(left, top, sidebarWidth, windowHeight);
		float mainX = left + sidebarWidth;
		float mainWidth = windowWidth - sidebarWidth;
		header.setBounds(mainX, top, mainWidth, HeaderComponent.HEIGHT);
		status.setBounds(mainX, top + windowHeight - StatusBarComponent.HEIGHT, mainWidth, StatusBarComponent.HEIGHT);

		float contentY = top + HeaderComponent.HEIGHT;
		float contentHeight = windowHeight - HeaderComponent.HEIGHT - StatusBarComponent.HEIGHT;
		boolean open = state.opened() != null && !state.showsSettingsPage();
		float progress = Anim.easeOut(panelOpen.to(open, Anim.NORMAL));
		// Without enough room next to the cards the panel lies on top of them.
		panelFloats = mainWidth - SettingsPanelComponent.WIDTH < 430;
		float gridWidth = panelFloats ? mainWidth : mainWidth - SettingsPanelComponent.WIDTH * progress;
		grid.setBounds(mainX, contentY, gridWidth, contentHeight);
		page.setBounds(mainX, contentY, mainWidth, contentHeight);
		if (panel != null) {
			panel.setBounds(mainX + mainWidth - SettingsPanelComponent.WIDTH * progress, contentY, SettingsPanelComponent.WIDTH, contentHeight);
			if (progress <= 0.002F && !open) {
				panel = null;
			}
		}
	}

	// Drawing

	@Override
	protected void draw(float screenWidth, float screenHeight) {
		Canvas canvas = ui.canvas();
		float progress = opening.get();
		float eased = Anim.easeOut(progress);
		canvas.save();
		canvas.opacity(progress);
		canvas.rect(0, 0, screenWidth, screenHeight, 0, 0x6B05060A);
		canvas.scale(0.955F + 0.045F * eased, left + windowWidth / 2, top + windowHeight / 2);
		canvas.translate(0, (1 - eased) * 10);
		renderWindow(canvas);

		if (state.showsSettingsPage()) {
			if (!pageShown) {
				page.appear();
			}
			pageShown = true;
			page.render(ui);
		} else {
			pageShown = false;
			if (panel != null && panelFloats && state.opened() != null) {
				boolean mouse = ui.hideMouse();
				grid.render(ui);
				ui.restoreMouse(mouse);
			} else {
				grid.render(ui);
			}
			renderPanel(canvas);
		}
		sidebar.render(ui);
		header.render(ui);
		status.render(ui);
		canvas.restore();
	}

	private void renderPanel(Canvas canvas) {
		if (panel == null) {
			return;
		}
		canvas.pushClip(grid.x(), panel.y(), header.x() + header.width() - grid.x(), panel.height());
		if (panelFloats) {
			float progress = panelOpen.get();
			canvas.rect(grid.x(), grid.y(), grid.width(), grid.height(), 0, Colors.fade(0xA005060A, progress));
			canvas.shadow(panel.x(), panel.y(), panel.width(), panel.height(), 0, 26, Colors.fade(0xB0000000, progress));
			canvas.rect(panel.x(), panel.y(), panel.width(), panel.height(), 0, ThemeManager.background());
		}
		panel.render(ui);
		canvas.popClip();
	}

	private void renderWindow(Canvas canvas) {
		// The plate lies deeper than what is on it, so it moves against the mouse.
		float shift = Modules.MENU_DEPTH.shift();
		float wantedX = shift == 0 ? 0 : (float) Mth.clamp((left + windowWidth / 2 - ui.mouseX()) / screenWidth() * 2, -1, 1) * shift;
		float wantedY = shift == 0 ? 0 : (float) Mth.clamp((top + windowHeight / 2 - ui.mouseY()) / screenHeight() * 2, -1, 1) * shift;
		float step = 1 - (float) Math.exp(-AnimationManager.delta() * 9);
		depthX += (wantedX - depthX) * step;
		depthY += (wantedY - depthY) * step;
		float radius = ThemeManager.radius();
		if (shift > 0) {
			canvas.shadow(left + depthX * 2.2F, top + 24 + depthY * 2.2F, windowWidth, windowHeight, radius, 70, 0xA0000000);
			canvas.rect(left + depthX, top + depthY, windowWidth, windowHeight, radius, Colors.fade(Colors.mix(ThemeManager.background(), ThemeManager.accent(0), 0.16F), 0.85F));
			canvas.outlineGradient(left + depthX, top + depthY, windowWidth, windowHeight, radius, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.55F),
					Colors.fade(ThemeManager.accent(1), 0.35F));
		}
		float opacity = ClientSettings.INSTANCE.opacity();
		canvas.shadow(left, top + 20, windowWidth, windowHeight, radius, 60, 0xB0000000);
		canvas.shadow(left + 40, top + 10, windowWidth - 80, windowHeight - 20, radius, 70, Colors.fade(ThemeManager.accent(0), 0.13F));
		canvas.rect(left, top, windowWidth, windowHeight, radius, Colors.fade(ThemeManager.background(), opacity));
		// Light from the upper left and lower right corner gives the surface some depth.
		canvas.gradientDiagonal(left, top, windowWidth, windowHeight, radius, Colors.fade(ThemeManager.accent(0), 0.1F), Colors.fade(ThemeManager.accent(0), 0));
		canvas.gradientDiagonal(left, top, windowWidth, windowHeight, radius, Colors.fade(ThemeManager.accent(1), 0), Colors.fade(ThemeManager.accent(1), 0.07F));
		canvas.outlineGradient(left, top, windowWidth, windowHeight, radius, canvas.hairline(),
				Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F), 0.4F), 0x1CFFFFFF);
	}

	// Actions

	void moveWindow(float deltaX, float deltaY) {
		offsetX += deltaX;
		offsetY += deltaY;
	}

	void openHudEditor() {
		minecraft.setScreen(new HudEditorScreen(this));
	}

	void openSettingsPage() {
		header.search().clear();
		state.select(Category.SETTINGS);
	}

	void openModule(Module module, boolean chooseKey) {
		if (state.opened() == module && !chooseKey) {
			closeModule();
			return;
		}
		if (panel == null || panel.module() != module) {
			panel = new SettingsPanelComponent(this, module);
		}
		state.open(module);
		if (chooseKey) {
			panel.keyRow().activate(ui);
		}
	}

	/** Opens the category of a module with its settings. */
	public void showModule(Module module) {
		header.search().clear();
		state.select(module.category());
		if (state.opened() != module) {
			openModule(module, false);
		}
	}

	void closeModule() {
		state.open(null);
	}

	/** True while the user moves around with the arrow keys. */
	boolean usesKeyboard() {
		return keyboard;
	}

	String keyboardHint() {
		if (state.opened() != null || state.showsSettingsPage()) {
			return "↑ ↓ Auswahl   ·   ← → Ändern   ·   Enter Öffnen   ·   Esc Zurück";
		}
		return "Pfeiltasten Auswahl   ·   Leertaste An/Aus   ·   Enter Einstellungen   ·   Tab Kategorie";
	}

	// Input

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		keyboard = false;
		if (header.mousePressed(ui, mouseX, mouseY, button) || sidebar.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (state.showsSettingsPage()) {
			return page.mousePressed(ui, mouseX, mouseY, button);
		}
		if (panel != null && state.opened() != null) {
			if (panel.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
			if (panelFloats && grid.contains(mouseX, mouseY)) {
				closeModule();
				return true;
			}
		}
		return grid.mousePressed(ui, mouseX, mouseY, button);
	}

	@Override
	protected boolean scrolled(double mouseX, double mouseY, double amount) {
		if (state.showsSettingsPage()) {
			return page.mouseScrolled(mouseX, mouseY, amount);
		}
		return panel != null && state.opened() != null && panel.mouseScrolled(mouseX, mouseY, amount) || grid.mouseScrolled(mouseX, mouseY, amount);
	}

	@Override
	protected boolean typedKey(KeyEvent event) {
		boolean typing = ui.input().focused() != null;
		// While typing, shift is only shift.
		if (!typing && NovaClient.menuKey().matches(event)) {
			onClose();
			return true;
		}
		if (event.hasControlDownWithQuirk() && event.key() == GLFW.GLFW_KEY_F) {
			header.search().focus(ui, true);
			return true;
		}
		if (event.hasControlDownWithQuirk() && event.key() == GLFW.GLFW_KEY_S) {
			page.actions().save();
			return true;
		}
		if (event.isCycleFocus()) {
			keyboard = true;
			header.search().clear();
			int count = Category.values().length;
			state.select(Category.values()[Math.floorMod(state.category().ordinal() + (event.hasShiftDown() ? -1 : 1), count)]);
			return true;
		}
		if (event.isEscape()) {
			if (state.opened() != null && !state.showsSettingsPage()) {
				closeModule();
				return true;
			}
			if (state.searching()) {
				header.search().clear();
				return true;
			}
			return false;
		}
		if (typing) {
			// From the search field the arrow keys lead to the cards.
			if (!event.isUp() && !event.isDown()) {
				return false;
			}
			ui.input().focus(null);
		}
		boolean used = state.showsSettingsPage() ? page.keyPressed(ui, event)
				: state.opened() != null && panel != null ? panel.keyPressed(ui, event) : grid.keyPressed(ui, event);
		keyboard |= used;
		if (!used && event.key() == GLFW.GLFW_KEY_BACKSPACE && state.searching()) {
			header.search().focus(ui, false);
			return header.search().receiveKey(event);
		}
		return used;
	}

	/** Typing anywhere starts the search. */
	@Override
	protected void typedText(String text) {
		if (!text.isBlank()) {
			header.search().focus(ui, false);
			header.search().receiveText(text);
		}
	}

	@Override
	public void onFilesDrop(List<Path> files) {
		openSettingsPage();
		page.actions().importFiles(files);
	}

	// Positions in menu units, used by the in-game test

	public float[] categoryCenter(Category category) {
		return sidebar.category(category).center();
	}

	public float[] cardCenter(Module module) {
		return grid.shown().contains(module) ? new float[] {grid.card(module).x() + 40, grid.card(module).y() + 40} : null;
	}

	public float[] toggleCenter(Module module) {
		return grid.card(module).toggleSwitch().center();
	}

	public float[] starCenter(Module module) {
		return grid.card(module).starCenter();
	}

	public float[] keyCenter(Module module) {
		return grid.card(module).keyCenter();
	}

	public float[] filterCenter(int index) {
		return grid.chipCenter(ModuleFilter.values()[index]);
	}

	public List<Module> shownModules() {
		return grid.shown();
	}

	public SearchComponent searchField() {
		return header.search();
	}

	public float[] hudEditorButtonCenter() {
		return sidebar.hudEditorButton().center();
	}

	public float[] headerPoint() {
		return new float[] {header.x() + header.width() / 2 + 60, header.y() + 10};
	}

	public float[] windowBounds() {
		return new float[] {left, top, windowWidth, windowHeight};
	}

	public SettingsGroup panelSettings() {
		return panel == null ? null : panel.settings();
	}

	public KeyRow panelKeyRow() {
		return panel.keyRow();
	}

	public SearchComponent panelSearch() {
		return panel.search();
	}

	public float[] panelReset() {
		return panel.resetButton().center();
	}

	public Module openedModule() {
		return state.opened();
	}

	public SettingsGroup lookSettings() {
		return page.look();
	}

	public float[] presetCenter(ThemePreset preset) {
		return page.preset(preset).center();
	}

	public float[] createProfileCenter() {
		return page.createButton().center();
	}

	/** Button index: load, rename, copy, export, delete. */
	public float[] profileButtonCenter(String profile, int button) {
		return page.profileRows().stream().filter(row -> row.name().equals(profile)).findFirst().orElseThrow().buttons().get(button).center();
	}

	public void scrollSettingsPage(float amount) {
		page.scroller().scrollBy(amount);
	}
}
