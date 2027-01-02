package de.novaclient.ui.clickgui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.KeyNavigator;
import de.novaclient.ui.component.KeyTarget;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.setting.SettingsGroup;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.ui.theme.ThemePreset;
import net.minecraft.client.input.KeyEvent;

/** The "Settings" category: themes, behaviour and profiles. */
final class SettingsPageComponent extends Component {
	/** Themes, look, behaviour and profiles. */
	static final int SECTIONS = 4;

	private static final float PADDING = 18;
	private static final float GAP = 12;
	private static final float SECTION = 30;

	private final ProfileActions actions;
	private final List<PresetTile> presets = Arrays.stream(ThemePreset.values()).map(PresetTile::new).toList();
	private final SettingsGroup look = new SettingsGroup().add(ClientSettings.INSTANCE.lookSettings());
	private final SettingsGroup behaviour = new SettingsGroup().add(ClientSettings.INSTANCE.behaviourSettings());
	private final SettingsGroup saving = new SettingsGroup().add(ClientSettings.INSTANCE.autosaveSetting());
	private final Button create;
	private final Button save;
	private final Button importProfile;
	private final Button defaults;
	private final Button resetLook;
	private final Scroller scroller = new Scroller();
	private final KeyNavigator navigator = new KeyNavigator();
	private final Anim appear = new Anim(0);
	private List<ProfileRow> profiles = List.of();
	private List<String> profileNames = List.of();
	private float contentHeight;
	private float contentTop;

	SettingsPageComponent(ClickGuiScreen screen) {
		actions = new ProfileActions(screen);
		create = new Button(Icon.PLUS, "Neues Profil", Button.Style.PRIMARY, actions::create);
		save = new Button(Icon.SAVE, "Speichern", Button.Style.NORMAL, actions::save);
		importProfile = new Button(Icon.IMPORT, "Importieren", Button.Style.NORMAL, actions::importClipboard);
		defaults = new Button(Icon.RESET, "Standardwerte", Button.Style.DANGER, actions::restoreDefaults);
		resetLook = new Button(Icon.RESET, "Aussehen zurücksetzen", Button.Style.NORMAL, () -> {
			ClientSettings.INSTANCE.resetSettings();
			NovaClient.config().changed();
		});
	}

	ProfileActions actions() {
		return actions;
	}

	void appear() {
		appear.set(0);
		scroller.toTop();
		navigator.clear();
	}

	SettingsGroup look() {
		return look;
	}

	SettingsGroup behaviour() {
		return behaviour;
	}

	Button createButton() {
		return create;
	}

	PresetTile preset(ThemePreset preset) {
		return presets.get(preset.ordinal());
	}

	List<ProfileRow> profileRows() {
		return profiles;
	}

	Scroller scroller() {
		return scroller;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		if (!profileNames.equals(NovaClient.config().profiles())) {
			profileNames = NovaClient.config().profiles();
			profiles = profileNames.stream().map(name -> new ProfileRow(name, actions)).toList();
		}
		float visible = Anim.easeOut(appear.to(1, Anim.NORMAL));
		canvas.save();
		canvas.opacity(visible);
		canvas.translate(0, (1 - visible) * 12);
		canvas.textCentered(UiFont.SEMIBOLD, 17, "Einstellungen", x + PADDING, y + 24, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10.5F, "Aussehen, Bedienung und Profile", x + PADDING, y + 42, ThemeManager.MUTED);
		boolean modified = ClientSettings.INSTANCE.isModified();
		resetLook.disabled(!modified);
		resetLook.placeRight(x + width - PADDING, y + 16, 28);
		resetLook.render(ui);

		contentTop = y + 58;
		float viewHeight = height - 58;
		scroller.setBounds(x, contentTop, width - 5, viewHeight);
		float offset = scroller.update(contentHeight);
		canvas.pushClip(x, contentTop, width, viewHeight);
		boolean mouse = ui.limitMouse(x, contentTop, width, viewHeight);
		float line = contentTop - offset;
		line = renderPresets(ui, line);
		line = renderGroups(ui, line);
		line = renderProfiles(ui, line);
		contentHeight = line + offset - contentTop + 8;
		look.follow(scroller, contentTop - offset);
		navigator.render(ui);
		float edge = Math.min(1, offset / 20);
		if (edge > 0) {
			canvas.gradientY(x, contentTop, width, 16, 0, Colors.fade(ThemeManager.background(), 0.85F * edge), Colors.fade(ThemeManager.background(), 0));
		}
		ui.restoreMouse(mouse);
		canvas.popClip();
		scroller.render(ui);
		canvas.restore();
	}

	private void section(Canvas canvas, Icon icon, String title, float left, float top) {
		canvas.rect(left, top + 4, 20, 20, 7, Colors.fade(ThemeManager.accent(0), 0.18F));
		canvas.icon(icon, left + 10, top + 14, 13, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
		float end = left + 27 + canvas.textCentered(UiFont.SEMIBOLD, 12.5F, title, left + 27, top + 14, ThemeManager.TEXT);
		canvas.gradientX(end + 10, top + 14, 120, canvas.hairline(), 0, Colors.fade(ThemeManager.accent(0), 0.6F), Colors.fade(ThemeManager.accent(0), 0));
	}

	private float renderPresets(UiContext ui, float top) {
		section(ui.canvas(), Icon.PALETTE, "Themes", x + PADDING, top);
		float space = width - 2 * PADDING;
		int columns = space > 560 ? 6 : 3;
		float tile = (space - (columns - 1) * 8) / columns;
		for (int i = 0; i < presets.size(); i++) {
			PresetTile preset = presets.get(i);
			preset.setBounds(x + PADDING + i % columns * (tile + 8), top + SECTION + i / columns * (PresetTile.HEIGHT + 8), tile, PresetTile.HEIGHT);
			preset.render(ui);
		}
		int rows = (presets.size() + columns - 1) / columns;
		return top + SECTION + rows * (PresetTile.HEIGHT + 8) + 8;
	}

	private float renderGroups(UiContext ui, float top) {
		float space = width - 2 * PADDING;
		boolean sideBySide = space > 560;
		float groupWidth = sideBySide ? (space - GAP) / 2 : space;
		section(ui.canvas(), Icon.WINDOW, "Aussehen", x + PADDING, top);
		float lookHeight = look.layout(x + PADDING, top + SECTION, groupWidth);
		look.render(ui);
		float left = sideBySide ? x + PADDING + groupWidth + GAP : x + PADDING;
		float second = sideBySide ? top : top + SECTION + lookHeight + 12;
		section(ui.canvas(), Icon.SETTINGS, "Bedienung", left, second);
		float behaviourHeight = behaviour.layout(left, second + SECTION, groupWidth);
		behaviour.render(ui);
		float bottom = second + SECTION + behaviourHeight;
		return Math.max(bottom, top + SECTION + lookHeight) + 14;
	}

	private float renderProfiles(UiContext ui, float top) {
		Canvas canvas = ui.canvas();
		section(canvas, Icon.LAYERS, "Profile", x + PADDING, top);
		float line = top + SECTION;
		float buttonX = x + PADDING;
		for (Button button : List.of(create, save, importProfile, defaults)) {
			float buttonWidth = button.preferredWidth();
			if (buttonX + buttonWidth > x + width - PADDING) {
				buttonX = x + PADDING;
				line += 38;
			}
			button.setBounds(buttonX, line, buttonWidth, 30);
			button.render(ui);
			buttonX += buttonWidth + 8;
		}
		line += 42;
		for (ProfileRow profile : profiles) {
			profile.setBounds(x + PADDING, line, width - 2 * PADDING, ProfileRow.HEIGHT);
			profile.render(ui);
			line += ProfileRow.HEIGHT + 6;
		}
		line += 4;
		line += saving.layout(x + PADDING, line, width - 2 * PADDING);
		saving.render(ui);
		canvas.textCentered(UiFont.MEDIUM, 10, UiFont.MEDIUM.fit("Importieren liest die Zwischenablage. Du kannst auch eine JSON-Datei in dieses Fenster ziehen.",
				10, width - 2 * PADDING), x + PADDING + 2, line + 15, ThemeManager.FAINT);
		return line + 28;
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		navigator.clear();
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (resetLook.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (mouseY < contentTop) {
			return false;
		}
		if (scroller.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		for (Component component : clickable()) {
			if (component.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		return false;
	}

	private List<Component> clickable() {
		List<Component> result = new ArrayList<>(presets);
		result.addAll(List.of(look, behaviour, saving, create, save, importProfile, defaults));
		result.addAll(profiles);
		return result;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return scroller.mouseScrolled(mouseX, mouseY, amount);
	}

	@Override
	public boolean keyPressed(UiContext ui, KeyEvent event) {
		List<KeyTarget> targets = new ArrayList<>(presets);
		targets.addAll(look.visibleRows());
		targets.addAll(behaviour.visibleRows());
		targets.addAll(List.of(create, save, importProfile, defaults));
		profiles.forEach(profile -> targets.addAll(profile.buttons()));
		targets.addAll(saving.visibleRows());
		return navigator.keyPressed(ui, event, targets, scroller, contentTop - scroller.offset());
	}
}
