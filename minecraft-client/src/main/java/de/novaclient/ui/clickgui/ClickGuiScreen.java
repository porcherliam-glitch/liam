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
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.setting.KeyRow;
import de.novaclient.ui.setting.SettingsGroup;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.ui.theme.ThemePreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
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
	private final HomePageComponent home = new HomePageComponent(this);
	private final StatusBarComponent status = new StatusBarComponent(this);
	private final Anim panelOpen = new Anim(0);
	private SettingsPanelComponent panel;
	private boolean panelFloats;
	private boolean pageShown;
	private boolean homeShown;
	/** While you look at your own figure only the settings stay, on the right edge of the screen. */
	private final Anim previewing = new Anim(0);
	private final Orbit orbit = new Orbit();
	private boolean keyboard;
	private final Screen parent;

	private float left;
	private float top;
	private float depthX;
	private float depthY;
	private float windowWidth;
	private float windowHeight;

	public ClickGuiScreen() {
		this(null);
	}

	/** @param parent where closing leads to, or null for the game */
	public ClickGuiScreen(Screen parent) {
		super("NOVA Client");
		this.parent = parent;
		header.search().onSubmit(text -> {
			ui.input().focus(null);
			keyboard = true;
			grid.selectFirst();
		});
	}

	@Override
	protected Screen parent() {
		return parent;
	}

	@Override
	protected boolean blursGame() {
		return super.blursGame() && !Preview.isOn();
	}

	/** Dragging beside the settings turns the figure. */
	private static final class Orbit extends Component {
		private double lastX;
		private double lastY;

		private void grab(UiContext ui, double mouseX, double mouseY) {
			lastX = mouseX;
			lastY = mouseY;
			ui.capture(this);
		}

		@Override
		public void render(UiContext ui) {
		}

		@Override
		public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
			Preview.turn((float) (mouseX - lastX), (float) (mouseY - lastY));
			lastX = mouseX;
			lastY = mouseY;
		}
	}

	boolean canPreview(Module module) {
		return minecraft.player != null && (module.category() == Category.COSMETICS || module.category() == Category.RENDER || module.category() == Category.WORLD || module.category() == Category.RAGE);
	}

	void togglePreview() {
		if (Preview.isOn()) {
			Preview.stop(minecraft);
		} else {
			Preview.start(minecraft);
		}
	}

	/** In the preview: the module before or after this one in its category. */
	void step(int direction) {
		List<Module> all = Modules.all().stream().filter(module -> module.category() == state.opened().category()).toList();
		Module next = all.get(Math.floorMod(all.indexOf(state.opened()) + direction, all.size()));
		openModule(next, false);
	}

	@Override
	public void removed() {
		Preview.stop(Minecraft.getInstance());
		super.removed();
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
		home.setBounds(mainX, contentY, mainWidth, contentHeight);
		if (Preview.isOn() && state.opened() == null) {
			Preview.stop(minecraft);
		}
		float away = Anim.easeOut(previewing.to(Preview.isOn(), Anim.NORMAL));
		if (panel != null) {
			float freeHeight = Math.min(620, screenHeight - 44);
			panel.setBounds(Mth.lerp(away, mainX + mainWidth - SettingsPanelComponent.WIDTH * progress, screenWidth - SettingsPanelComponent.WIDTH - 22), Mth.lerp(away, contentY, (screenHeight - freeHeight) / 2),
					SettingsPanelComponent.WIDTH, Mth.lerp(away, contentHeight, freeHeight));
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
		float away = previewing.get();
		canvas.rect(0, 0, screenWidth, screenHeight, 0, Colors.fade(0x6B05060A, 1 - away));
		canvas.save();
		canvas.opacity(1 - away);
		canvas.scale(0.955F + 0.045F * eased, left + windowWidth / 2, top + windowHeight / 2);
		canvas.translate(0, (1 - eased) * 10 + Modules.MENU_DEPTH.floating());
		boolean before = Preview.isOn() ? ui.hideMouse() : true;
		if (away < 0.99F) {
			renderContent(canvas);
		}
		if (Preview.isOn()) {
			ui.restoreMouse(before);
		}
		canvas.restore();
		if (away > 0 && panel != null && state.opened() != null) {
			renderPreview(canvas, screenWidth, screenHeight, away);
		}
		canvas.restore();
	}

	private void renderPreview(Canvas canvas, float screenWidth, float screenHeight, float away) {
		float radius = ThemeManager.radius();
		canvas.save();
		canvas.opacity(away);
		canvas.shadow(panel.x(), panel.y() + 10, panel.width(), panel.height(), radius, 40, 0xB0000000);
		canvas.rect(panel.x(), panel.y(), panel.width(), panel.height(), radius, Colors.fade(ThemeManager.background(), 0.93F));
		Glow.aurora(canvas, panel.x(), panel.y(), panel.width(), panel.height(), radius, 1);
		canvas.outlineGradient(panel.x(), panel.y(), panel.width(), panel.height(), radius, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.7F), 0x24FFFFFF);
		Glow.mouse(ui, panel.x(), panel.y(), panel.width(), panel.height(), radius);
		panel.render(ui);
		String hint = "Ziehen: drehen   ·   Mausrad: näher   ·   ← → anderes Modul   ·   Esc: zurück";
		float wide = UiFont.MEDIUM.width(hint, 10.5F) + 30;
		float left = (screenWidth - SettingsPanelComponent.WIDTH - 22 - wide) / 2;
		canvas.rect(left, screenHeight - 46, wide, 27, 13.5F, 0xC80A0B12);
		canvas.outline(left, screenHeight - 46, wide, 27, 13.5F, canvas.hairline(), 0x30FFFFFF);
		canvas.textMiddle(UiFont.MEDIUM, 10.5F, hint, left + wide / 2, screenHeight - 32.5F, 0xFFD6D7E3);
		canvas.restore();
	}

	private void renderContent(Canvas canvas) {
		renderWindow(canvas);

		if (state.showsHome()) {
			if (!homeShown) {
				home.appear();
			}
			homeShown = true;
			pageShown = false;
			home.render(ui);
			renderPanel(canvas);
		} else if (state.showsSettingsPage()) {
			homeShown = false;
			if (!pageShown) {
				page.appear();
			}
			pageShown = true;
			page.render(ui);
		} else {
			pageShown = false;
			homeShown = false;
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
	}

	private void renderPanel(Canvas canvas) {
		if (panel == null || previewing.get() > 0) {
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
		Glow.aurora(canvas, left, top, windowWidth, windowHeight, radius, 1);
		canvas.outlineGradient(left, top, windowWidth, windowHeight, radius, canvas.hairline(),
				Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F), 0.4F), 0x1CFFFFFF);
		Modules.MENU_DEPTH.runner(canvas, left, top, windowWidth, windowHeight, radius);
		canvas.spot(left, top, windowWidth, windowHeight, radius, 1.3F, (float) ui.mouseX(), (float) ui.mouseY(), 190, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.45F), 0.9F));
	}

	// Actions

	void moveWindow(float deltaX, float deltaY) {
		offsetX += deltaX;
		offsetY += deltaY;
	}

	void openHudEditor() {
		if (minecraft.level == null) {
			Toasts.info("HUD-Editor", "Öffne zuerst eine Welt oder einen Server");
			return;
		}
		minecraft.setScreen(new HudEditorScreen(this));
	}

	/** Shows the start page (used by the in-game test). */
	public void showHome() {
		header.search().clear();
		state.openHome();
	}

	/** Opens the preview of a module (used by the in-game test). */
	public void showPreview(Module module) {
		showModule(module);
		Preview.start(minecraft);
	}

	public void openSettingsPage() {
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
		if (Preview.isOn()) {
			if (!panel.mousePressed(ui, mouseX, mouseY, button)) {
				orbit.grab(ui, mouseX, mouseY);
			}
			return true;
		}
		if (header.mousePressed(ui, mouseX, mouseY, button) || sidebar.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (state.showsHome()) {
			return home.mousePressed(ui, mouseX, mouseY, button);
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
		if (Preview.isOn()) {
			if (!panel.mouseScrolled(mouseX, mouseY, amount)) {
				Preview.zoom(amount);
			}
			return true;
		}
		if (state.showsHome()) {
			return home.mouseScrolled(mouseX, mouseY, amount);
		}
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
		if (Preview.isOn() && !typing) {
			if (event.isEscape()) {
				Preview.stop(minecraft);
				return true;
			}
			if (event.isLeft() || event.isRight()) {
				step(event.isRight() ? 1 : -1);
				return true;
			}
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
		boolean used = state.showsHome() ? false : state.showsSettingsPage() ? page.keyPressed(ui, event)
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
