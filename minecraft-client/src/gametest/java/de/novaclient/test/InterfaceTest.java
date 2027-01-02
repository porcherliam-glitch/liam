package de.novaclient.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.config.ConfigManager;
import de.novaclient.module.Category;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.ui.clickgui.ClickGuiScreen;
import de.novaclient.ui.component.Dialog;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.setting.ColorRow;
import de.novaclient.ui.setting.DropdownList;
import de.novaclient.ui.setting.SettingRow;
import de.novaclient.ui.theme.ThemePreset;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Uses the menu and the HUD editor with real clicks and keys. */
@SuppressWarnings("UnstableApiUsage")
final class InterfaceTest {
	/** Long enough for every animation to end. */
	private static final int SETTLE = 12;

	private final ClientSmokeTest test;
	private final ClientGameTestContext context;
	private final TestInput input;

	InterfaceTest(ClientSmokeTest test, ClientGameTestContext context) {
		this.test = test;
		this.context = context;
		this.input = context.getInput();
	}

	/** The three questions of the first start. */
	void quickStart() {
		input.resizeWindow(1280, 720);
		context.waitTicks(5);
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		context.setScreen(de.novaclient.ui.clickgui.WelcomeScreen::new);
		context.waitTicks(20);
		shot("nova-00-start");
		clickPoint(start(screen -> screen.answerCenter(0, 1)));
		context.waitTicks(30);
		check(client(c -> Modules.SWORDS.isEnabled() && Modules.SKY.isEnabled()), "the quick start shows a look at once");
		shot("nova-00-start-anime");
		clickPoint(start(screen -> screen.answerCenter(0, 0)));
		context.waitTick();
		check(client(c -> !Modules.SWORDS.isEnabled() && !Modules.SKY.isEnabled()), "the plain look takes it away again");
		clickPoint(start(screen -> screen.answerCenter(0, 2)));
		clickPoint(start(screen -> screen.answerCenter(1, 3)));
		clickPoint(start(screen -> screen.answerCenter(2, 0)));
		context.waitTicks(5);
		clickPoint(start(de.novaclient.ui.clickgui.WelcomeScreen::doneCenter));
		context.waitTicks(5);
		check(client(c -> c.screen instanceof ClickGuiScreen && Modules.HVH_MODE.key() == GLFW.GLFW_KEY_R && Modules.PERFORMANCE.isEnabled() && Modules.SWORDS.isEnabled() && !Modules.LOOK_PACK.isEnabled()
				&& !Modules.RAGE_AURA.isEnabled()), "the answers are applied and the menu opens");
		context.setScreen(() -> null);
		input.resizeWindow(854, 480);
		context.waitTicks(5);
		context.setScreen(de.novaclient.ui.clickgui.WelcomeScreen::new);
		context.waitTicks(20);
		shot("nova-00-start-small");
		context.setScreen(() -> null);
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		input.resizeWindow(1280, 720);
		context.waitTicks(5);
	}

	private float[] start(java.util.function.Function<de.novaclient.ui.clickgui.WelcomeScreen, float[]> place) {
		return context.computeOnClient(c -> place.apply((de.novaclient.ui.clickgui.WelcomeScreen) c.screen));
	}

	void menu() {
		input.resizeWindow(1280, 720);
		context.waitTicks(5);
		for (int i = 0; i < 4; i++) {
			input.pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTick();
		}
		check(client(c -> Modules.CPS.leftCps() >= 4), "left clicks are counted");

		openMenu();
		shot("nova-01-combat");
		click(menu -> menu.categoryCenter(Category.RAGE));
		settle();
		shot("nova-02b-rage");
		click(menu -> menu.categoryCenter(Category.MOVEMENT));
		click(menu -> menu.toggleCenter(Modules.AUTO_SPRINT));
		check(client(c -> Modules.AUTO_SPRINT.isEnabled()), "the switch on a card turns the module on");
		check(menu(menu -> menu.openedModule() == null), "the switch does not open the settings");
		click(menu -> menu.toggleCenter(Modules.STEP));
		settle();
		shot("nova-02-movement");
		context.runOnClient(c -> Modules.STEP.setEnabled(false));

		settingsPanel();
		search();
		filters();
		keyboard();
		dragWindow();

		input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		context.waitFor(c -> c.screen == null);
		check(true, "the menu key closes the menu");
		shot("nova-09-closing");

		input.holdKey(options -> options.keyUp);
		context.waitTicks(10);
		check(client(c -> c.player.isSprinting()), "auto sprint sprints");
		input.releaseKey(options -> options.keyUp);
		context.runOnClient(c -> Modules.AUTO_SPRINT.setEnabled(false));

		context.runOnClient(c -> Modules.FULLBRIGHT.setKey(GLFW.GLFW_KEY_G));
		input.pressKey(GLFW.GLFW_KEY_G);
		context.waitTicks(6);
		check(client(c -> Modules.FULLBRIGHT.isEnabled()), "a module key switches the module");
		shot("nova-10-game");
		context.runOnClient(c -> Modules.FULLBRIGHT.restoreDefaults());
	}

	private void settingsPanel() {
		click(menu -> menu.categoryCenter(Category.COMBAT));
		click(menu -> menu.cardCenter(Modules.AURA));
		settle();
		check(menu(menu -> menu.openedModule() == Modules.AURA), "a click on a card opens its settings");
		shot("nova-03-settings");

		// Slider
		NumberSetting range = (NumberSetting) setting(Modules.AURA, "range");
		SettingRow rangeRow = context.computeOnClient(c -> screen(c).panelSettings().row(range.name()));
		scrollTo(rangeRow);
		settle();
		press(row(rangeRow, 0.1F, 40));
		moveTo(row(rangeRow, 0.9F, 40));
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		double afterDrag = context.computeOnClient(c -> range.get());
		check(afterDrag > range.min() + (range.max() - range.min()) * 0.75, "a slider can be dragged (" + afterDrag + ")");
		// Number field
		clickPoint(new float[] {rangeRow.x() + rangeRow.width() - 30, rangeRow.y() + 18});
		input.typeChars("3.5");
		input.pressKey(GLFW.GLFW_KEY_ENTER);
		context.waitTick();
		check(client(c -> range.get() == 3.5), "a number can be typed (" + context.computeOnClient(c -> range.get()) + ")");
		// Reset of a single value
		if (context.computeOnClient(c -> range.isModified())) {
			settle();
			clickPoint(context.computeOnClient(c -> rangeRow.resetCenter()));
			check(client(c -> !range.isModified()), "the small arrow resets one value");
		}
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTick();

		// Dropdown
		Module withMode = context.computeOnClient(c -> Modules.all().stream()
				.filter(module -> module.settings().stream().anyMatch(ModeSetting.class::isInstance) && module.category() == Category.WORLD)
				.findFirst().orElseThrow());
		ModeSetting mode = (ModeSetting) withMode.settings().stream().filter(ModeSetting.class::isInstance).findFirst().orElseThrow();
		show(withMode);
		SettingRow modeRow = context.computeOnClient(c -> screen(c).panelSettings().row(mode.name()));
		clickPoint(row(modeRow, 0.85F, 21));
		settle();
		check(client(c -> screen(c).topOverlay() instanceof DropdownList), "a dropdown opens");
		shot("nova-04-dropdown");
		clickPoint(context.computeOnClient(c -> ((DropdownList) screen(c).topOverlay()).optionCenter(1)));
		settle();
		check(client(c -> mode.index() == 1 && !screen(c).hasOverlay()), "a dropdown entry can be chosen");
		context.runOnClient(c -> mode.reset());

		// Color picker
		show(Modules.ESP);
		ColorSetting color = (ColorSetting) setting(Modules.ESP, "player_color");
		ColorRow colorRow = (ColorRow) context.computeOnClient(c -> screen(c).panelSettings().row(color.name()));
		scrollTo(colorRow);
		clickPoint(context.computeOnClient(c -> colorRow.swatchCenter()));
		settle();
		press(context.computeOnClient(c -> colorRow.areaPoint(0.5F, 0.5F)));
		moveTo(context.computeOnClient(c -> colorRow.areaPoint(0.98F, 0.02F)));
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		check(client(c -> color.isModified()), "the color picker changes the color (" + context.computeOnClient(c -> Integer.toHexString(color.argb())) + ")");
		shot("nova-05-color");
		clickPoint(new float[] {colorRow.x() + colorRow.width() - 80, colorRow.y() + 20});
		input.typeChars("00FF80");
		input.pressKey(GLFW.GLFW_KEY_ENTER);
		context.waitTick();
		check(client(c -> color.argb() == 0xFF00FF80), "a color code can be typed");
		ColorRow last = (ColorRow) context.computeOnClient(c -> screen(c).panelSettings().row(setting(Modules.ESP, "animal_color").name()));
		clickPoint(context.computeOnClient(c -> colorRow.swatchCenter()));
		settle();
		scrollTo(last);
		clickPoint(context.computeOnClient(c -> last.swatchCenter()));
		settle();
		float bottom = context.computeOnClient(c -> screen(c).windowBounds()[1] + screen(c).windowBounds()[3]);
		check(last.y() + last.height() < bottom - 70, "an opened color picker scrolls into view");
		shot("nova-05b-color-last");
		show(Modules.FULLBRIGHT);
		show(Modules.ESP);

		// Key
		clickPoint(context.computeOnClient(c -> screen(c).panelKeyRow().boxCenter()));
		input.pressKey(GLFW.GLFW_KEY_H);
		context.waitTick();
		check(client(c -> Modules.ESP.key() == GLFW.GLFW_KEY_H), "a key can be assigned");
		check(menu(menu -> menu.searchField().text().isEmpty()), "the assigned key does not type into the search");
		clickPoint(context.computeOnClient(c -> screen(c).panelKeyRow().boxCenter()));
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTick();
		check(client(c -> Modules.ESP.key() == Module.NO_KEY && c.screen instanceof ClickGuiScreen), "escape removes the key");

		// Search inside the settings
		clickPoint(context.computeOnClient(c -> screen(c).panelSearch().center()));
		input.typeChars("monster");
		context.waitTick();
		check(client(c -> screen(c).panelSettings().visibleRows().size() == 2), "the settings can be searched");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTick();
		check(client(c -> screen(c).panelSettings().visibleRows().size() == Modules.ESP.settings().stream().filter(de.novaclient.setting.Setting::isShown).count()), "escape clears the settings search");
		settle();
		clickPoint(context.computeOnClient(c -> screen(c).panelReset()));
		context.waitTick();
		check(client(c -> !Modules.ESP.isModified()), "the reset button restores all defaults");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		settle();
		check(menu(menu -> menu.openedModule() == null), "escape closes the settings");
	}

	private void search() {
		input.typeChars("esp");
		settle();
		check(menu(menu -> menu.shownModules().contains(Modules.STORAGE_ESP) && menu.shownModules().contains(Modules.ESP)), "typing searches by name");
		shot("nova-06-search");
		click(menu -> menu.categoryCenter(Category.WORLD));
		check(menu(menu -> menu.shownModules().stream().allMatch(module -> module.category() == Category.WORLD)
				&& menu.shownModules().contains(Modules.STORAGE_ESP)), "a category narrows down the search");
		click(menu -> menu.searchField().clearCenter());
		check(menu(menu -> menu.searchField().text().isEmpty() && menu.shownModules().stream().allMatch(module -> module.category() == Category.RENDER)),
				"the clear button ends the search");
		input.typeChars("totem");
		context.waitTick();
		check(menu(menu -> menu.shownModules().contains(Modules.AUTO_TOTEM)), "search looks into the description");
		input.typeChars("xyz");
		settle();
		check(menu(menu -> menu.shownModules().isEmpty()), "nonsense finds nothing");
		shot("nova-07-empty");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTick();
		check(client(c -> c.screen instanceof ClickGuiScreen && screen(c).searchField().text().isEmpty()), "escape clears the search");
	}

	private void filters() {
		click(menu -> menu.categoryCenter(Category.HUD));
		click(menu -> menu.filterCenter(1));
		check(menu(menu -> !menu.shownModules().isEmpty() && menu.shownModules().stream().allMatch(Module::isEnabled)), "the filter shows active modules");
		click(menu -> menu.filterCenter(0));
		click(menu -> menu.starCenter(Modules.FPS));
		click(menu -> menu.filterCenter(2));
		check(menu(menu -> menu.shownModules().size() == 1 && menu.shownModules().contains(Modules.FPS)), "favorites can be marked and filtered");
		click(menu -> menu.filterCenter(0));
		context.runOnClient(c -> Modules.FPS.setFavorite(false));
		settle();
		shot("nova-08-hud-category");
	}

	private void keyboard() {
		click(menu -> menu.categoryCenter(Category.COMBAT));
		input.pressKey(GLFW.GLFW_KEY_RIGHT);
		input.pressKey(GLFW.GLFW_KEY_RIGHT);
		input.pressKey(GLFW.GLFW_KEY_SPACE);
		context.waitTick();
		Module second = context.computeOnClient(c -> screen(c).shownModules().get(1));
		check(client(c -> second.isEnabled()), "arrow keys and space switch a module");
		shot("nova-08b-keyboard");
		input.pressKey(GLFW.GLFW_KEY_SPACE);
		input.pressKey(GLFW.GLFW_KEY_ENTER);
		settle();
		check(menu(menu -> menu.openedModule() == second), "enter opens the settings");
		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		input.pressKey(GLFW.GLFW_KEY_TAB);
		context.waitTick();
		check(menu(menu -> menu.shownModules().getFirst().category() == Category.RAGE), "tab goes to the next category");
	}

	private void dragWindow() {
		float before = context.computeOnClient(c -> screen(c).windowBounds()[0]);
		float[] handle = context.computeOnClient(c -> screen(c).headerPoint());
		press(handle);
		moveTo(new float[] {handle[0] - 40, handle[1]});
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		float after = context.computeOnClient(c -> screen(c).windowBounds()[0]);
		check(after < before - 20, "the window can be dragged (" + before + " -> " + after + ")");
		handle = context.computeOnClient(c -> screen(c).headerPoint());
		press(handle);
		moveTo(new float[] {handle[0] + before - after, handle[1]});
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	void hudEditor() {
		openMenu();
		click(menu -> menu.categoryCenter(Category.HUD));
		click(ClickGuiScreen::hudEditorButtonCenter);
		context.waitForScreen(HudEditorScreen.class);
		settle();
		shot("nova-20-editor");

		HudModule module = Modules.COORDINATES;
		float[] box = box(module);
		press(new float[] {box[0] + 10, box[1] + 10});
		moveTo(new float[] {box[0] + 60, box[1] + 90});
		// Close to the middle: must snap exactly into it.
		float center = context.computeOnClient(c -> editor(c).screenWidth() / 2);
		moveTo(new float[] {center - box[2] / 2 + 10 + 3, box[1] + 150});
		shot("nova-21-editor-guides");
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		float[] moved = box(module);
		check(moved[1] > box[1] + 100, "a display can be dragged");
		check(Math.abs(moved[0] + moved[2] / 2 - center) < 1, "it snaps to the middle (off by " + (moved[0] + moved[2] / 2 - center) + ")");

		settle();
		shot("nova-22-editor-selected");
		press(new float[] {moved[0] + moved[2] + 2, moved[1] + moved[3] + 2});
		moveTo(new float[] {moved[0] + moved[2] * 1.5F, moved[1] + moved[3] * 1.5F});
		input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		float[] large = box(module);
		check(large[2] > moved[2] * 1.4F && Math.abs(large[0] - moved[0]) < 1.5F, "a corner changes the size (" + moved[2] + " -> " + large[2] + ")");
		input.pressKey(GLFW.GLFW_KEY_RIGHT);
		context.waitTick();
		check(Math.abs(box(module)[0] - large[0] - 1) < 0.3F, "arrow keys move by one step");

		clickPoint(context.computeOnClient(c -> editor(c).listButtonCenter()));
		settle();
		clickPoint(context.computeOnClient(c -> editor(c).entryCenter(Modules.CLOCK)));
		check(client(c -> Modules.CLOCK.isEnabled()), "the list shows a hidden display");
		settle();
		shot("nova-23-editor-list");
		clickPoint(context.computeOnClient(c -> editor(c).entryCenter(Modules.CLOCK)));
		check(client(c -> !Modules.CLOCK.isEnabled()), "the list hides a display");

		clickPoint(context.computeOnClient(c -> editor(c).resetButtonCenter()));
		settle();
		check(client(c -> editor(c).topOverlay() instanceof Dialog), "resetting the layout asks first");
		shot("nova-24-editor-reset");
		clickPoint(context.computeOnClient(c -> ((Dialog) editor(c).topOverlay()).confirmButton().center()));
		settle();
		check(Math.abs(box(module)[1] - box[1]) < 1 && client(c -> !module.scale().isModified()), "the layout is back to default");

		input.pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitForScreen(ClickGuiScreen.class);
		check(true, "escape leads back to the menu");
		closeMenu();
	}

	void profiles() {
		ConfigManager config = NovaClient.config();
		openMenu();
		click(menu -> menu.categoryCenter(Category.SETTINGS));
		settle();
		shot("nova-30-settings-page");
		click(menu -> menu.presetCenter(ThemePreset.OCEAN));
		check(client(c -> ClientSettings.INSTANCE.primary() == ThemePreset.OCEAN.primary()), "a theme can be chosen");
		settle();
		shot("nova-31-theme-ocean");
		click(menu -> menu.presetCenter(ThemePreset.NOVA));
		context.runOnClient(c -> screen(c).scrollSettingsPage(2000));
		settle();
		shot("nova-32-profiles");

		context.runOnClient(c -> ((NumberSetting) setting(Modules.AURA, "range")).set(4.2));
		context.runOnClient(c -> config.changed());
		click(ClickGuiScreen::createProfileCenter);
		context.waitTicks(3);
		input.typeChars("Test PvP");
		shot("nova-33-new-profile");
		input.pressKey(GLFW.GLFW_KEY_ENTER);
		settle();
		check(client(c -> config.activeProfile().equals("Test PvP") && config.profiles().size() == 2), "a profile can be created");
		context.runOnClient(c -> screen(c).scrollSettingsPage(2000));
		settle();
		context.runOnClient(c -> {
			((NumberSetting) setting(Modules.AURA, "range")).set(3.1);
			config.changed();
		});
		profileButton("Standard", 0);
		check(client(c -> config.activeProfile().equals("Standard") && ((NumberSetting) setting(Modules.AURA, "range")).get() == 4.2),
				"loading a profile brings back its values");
		profileButton("Test PvP", 0);
		check(client(c -> ((NumberSetting) setting(Modules.AURA, "range")).get() == 3.1), "changes were saved before switching");

		profileButton("Test PvP", 1);
		settle();
		input.typeChars("Duell");
		input.pressKey(GLFW.GLFW_KEY_ENTER);
		settle();
		check(client(c -> config.activeProfile().equals("Duell") && config.profiles().contains("Duell") && !config.profiles().contains("Test PvP")),
				"a profile can be renamed");

		profileButton("Duell", 2);
		check(client(c -> c.keyboardHandler.getClipboard().contains("\"aura\"")), "a profile can be copied as JSON");
		String json = context.computeOnClient(c -> export(config, "Duell"));
		context.runOnClient(c -> importText(config, json));
		check(client(c -> config.activeProfile().equals("Freund")), "JSON can be imported as a new profile");
		check(client(c -> refuses(config, "kein json")) && client(c -> refuses(config, "{\"a\":1}")), "wrong files are refused");
		Path file = context.computeOnClient(c -> exportFile(config, "Duell"));
		check(file != null && Files.exists(file), "a profile can be exported as a file");
		context.runOnClient(c -> screen(c).onFilesDrop(java.util.List.of(file)));
		settle();
		check(client(c -> config.activeProfile().equals("Duell 2")), "a dropped file is imported");
		shot("nova-34-profiles");

		for (String name : new String[] {"Duell 2", "Freund", "Duell"}) {
			context.runOnClient(c -> screen(c).scrollSettingsPage(2000));
			settle();
			profileButton(name, 4);
			settle();
			clickPoint(context.computeOnClient(c -> ((Dialog) screen(c).topOverlay()).confirmButton().center()));
			settle();
		}
		check(client(c -> config.profiles().size() == 1 && config.activeProfile().equals("Standard")), "profiles can be deleted");
		check(!Files.exists(folder().resolve("profiles").resolve("Duell.json")), "the deleted file is gone");
		context.runOnClient(c -> config.restoreDefaults());
		check(client(c -> Modules.all().stream().noneMatch(Module::isModified)), "everything can be set back to default");
		context.waitTicks(30);
		check(client(c -> !config.hasUnsavedChanges()), "changes are saved on their own");
		closeMenu();
	}

	/** The menu must fit and stay usable in small and large windows. */
	void resolutions() {
		int[][] sizes = {{640, 480}, {854, 480}, {1024, 768}, {1920, 1080}, {2560, 1440}};
		for (int[] size : sizes) {
			input.resizeWindow(size[0], size[1]);
			context.waitTicks(5);
			openMenu();
			click(menu -> menu.categoryCenter(Category.RENDER));
			settle();
			shot("nova-40-" + size[0] + "x" + size[1]);
			click(menu -> menu.cardCenter(Modules.ESP));
			settle();
			shot("nova-41-" + size[0] + "x" + size[1] + "-panel");
			float[] bounds = context.computeOnClient(c -> screen(c).windowBounds());
			boolean fits = client(c -> bounds[0] >= 0 && bounds[1] >= 0 && bounds[0] + bounds[2] <= screen(c).screenWidth()
					&& bounds[1] + bounds[3] <= screen(c).screenHeight());
			check(fits && menu(menu -> menu.openedModule() == Modules.ESP), "the menu fits into " + size[0] + "x" + size[1]);
			closeMenu();
		}
		input.resizeWindow(1280, 720);
		context.waitTicks(5);
	}

	/** Processor time per frame; the drawing itself is a single draw call. */
	void speed() {
		openMenu();
		click(menu -> menu.categoryCenter(Category.RENDER));
		context.waitTicks(40);
		long[] sum = new long[2];
		for (int i = 0; i < 60; i++) {
			context.waitTick();
			sum[0] += context.computeOnClient(c -> screen(c).cpuNanos());
		}
		sum[1] = context.computeOnClient(c -> screen(c).quads());
		double millis = sum[0] / 60 / 1_000_000.0;
		check(millis < 1.5, String.format("the menu needs %.2f ms per frame (%d shapes)", millis, sum[1]));
		closeMenu();
	}

	// Helpers

	private static Setting<?> setting(Module module, String id) {
		return module.settings().stream().filter(setting -> setting.id().equals(id)).findFirst().orElseThrow();
	}

	private static Path folder() {
		return FabricLoader.getInstance().getConfigDir().resolve("novaclient");
	}

	private static String export(ConfigManager config, String name) {
		try {
			return config.exportJson(name);
		} catch (Exception exception) {
			return exception.getMessage();
		}
	}

	private static Path exportFile(ConfigManager config, String name) {
		try {
			return config.exportFile(name);
		} catch (Exception exception) {
			return null;
		}
	}

	private static void importText(ConfigManager config, String json) {
		try {
			config.importJson(json, "Freund");
		} catch (Exception exception) {
			NovaClient.LOGGER.error("Import failed", exception);
		}
	}

	private static boolean refuses(ConfigManager config, String json) {
		try {
			config.importJson(json, "Kaputt");
			return false;
		} catch (Exception exception) {
			return true;
		}
	}

	private void show(Module module) {
		context.runOnClient(c -> screen(c).showModule(module));
		settle();
	}

	/** Turns the mouse wheel over the settings until a row can be clicked. */
	private void scrollTo(SettingRow row) {
		moveTo(new float[] {row.x() + row.width() / 2, context.computeOnClient(c -> screen(c).windowBounds()[1] + screen(c).windowBounds()[3] / 2)});
		for (int i = 0; i < 30; i++) {
			if (client(c -> row.y() + 40 < screen(c).windowBounds()[1] + screen(c).windowBounds()[3] - 75)) {
				break;
			}
			input.scroll(-1);
			context.waitTicks(4);
		}
		settle();
	}

	private void profileButton(String profile, int button) {
		click(menu -> menu.profileButtonCenter(profile, button));
	}

	private static ClickGuiScreen screen(Minecraft client) {
		return (ClickGuiScreen) client.screen;
	}

	private static HudEditorScreen editor(Minecraft client) {
		return (HudEditorScreen) client.screen;
	}

	private float[] box(HudModule module) {
		return context.computeOnClient(c -> editor(c).boxOf(module));
	}

	private static float[] row(SettingRow row, float across, float down) {
		return new float[] {row.x() + row.width() * across, row.y() + down};
	}

	private void openMenu() {
		input.pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		context.waitForScreen(ClickGuiScreen.class);
		settle();
	}

	private void closeMenu() {
		context.runOnClient(c -> c.setScreen(null));
		context.waitTicks(3);
	}

	private void settle() {
		context.waitTicks(SETTLE);
	}

	private void shot(String name) {
		context.takeScreenshot(name);
	}

	private boolean menu(Predicate<ClickGuiScreen> condition) {
		return context.computeOnClient(c -> condition.test(screen(c)));
	}

	private boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	private void check(boolean condition, String what) {
		test.check(condition, what);
	}

	private void click(Function<ClickGuiScreen, float[]> position) {
		clickPoint(context.computeOnClient(c -> position.apply(screen(c))));
	}

	private void clickPoint(float[] point) {
		moveTo(point);
		input.pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private void press(float[] point) {
		moveTo(point);
		input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	/** Moves the mouse to a position in menu units. */
	private void moveTo(float[] point) {
		float unit = context.computeOnClient(c -> ((NovaScreen) c.screen).unit());
		input.setCursorPos(point[0] * unit, point[1] * unit);
		context.waitTicks(2);
	}
}
