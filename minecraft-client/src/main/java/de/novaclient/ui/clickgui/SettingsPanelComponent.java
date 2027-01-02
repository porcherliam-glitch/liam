package de.novaclient.ui.clickgui;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.Setting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.KeyNavigator;
import de.novaclient.ui.component.KeyTarget;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.ToggleSwitch;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.setting.KeyRow;
import de.novaclient.ui.setting.SettingsGroup;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;

/** Right side of the window: everything about the selected module. */
final class SettingsPanelComponent extends Component {
	static final float WIDTH = 292;
	private static final float PADDING = 16;
	private static final float FOOTER = 50;
	/** From this many settings on, a search field helps. */
	private static final int SEARCH_FROM = 5;

	private final Module module;
	private final SettingsGroup keyGroup = new SettingsGroup();
	private final SettingsGroup settings = new SettingsGroup();
	private final KeyRow keyRow;
	private final SearchComponent search;
	private final ToggleSwitch toggle;
	private final Button close;
	private final Button reset;
	private final Button move;
	private final Button preview;
	private final Scroller scroller = new Scroller();
	private final KeyNavigator navigator = new KeyNavigator();
	private final Anim content = new Anim(0);
	private final Anim on = new Anim(0);
	private float contentTop;

	SettingsPanelComponent(ClickGuiScreen screen, Module module) {
		this.module = module;
		this.keyRow = new KeyRow(module);
		keyGroup.add(keyRow);
		settings.add(module.settings().toArray(new Setting<?>[0]));
		this.search = module.settings().size() >= SEARCH_FROM ? new SearchComponent("Einstellung suchen", settings::filter) : null;
		this.toggle = new ToggleSwitch(module::isEnabled, this::toggle);
		this.close = Button.icon(Icon.CLOSE, "Einstellungen schließen", screen::closeModule);
		this.preview = screen.canPreview(module) ? Button.icon("scan-eye", "Live ansehen: deine Figur von außen", screen::togglePreview) : null;
		this.reset = new Button(Icon.RESET, "Zurücksetzen", Button.Style.NORMAL, () -> {
			module.resetSettings();
			NovaClient.config().changed();
		});
		this.move = module instanceof HudModule ? new Button(Icon.HUD, "Verschieben", Button.Style.PRIMARY, () -> {
			module.setEnabled(true);
			screen.openHudEditor();
		}) : null;
	}

	Module module() {
		return module;
	}

	KeyRow keyRow() {
		return keyRow;
	}

	SettingsGroup settings() {
		return settings;
	}

	SearchComponent search() {
		return search;
	}

	Button resetButton() {
		return reset;
	}

	ToggleSwitch toggleSwitch() {
		return toggle;
	}

	private void toggle() {
		module.toggle();
		SoundFx.menu(module.isEnabled() ? "on" : "off");
		NovaClient.config().changed();
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		if (!Preview.isOn()) {
			canvas.rect(x, y, 0.6F, height, 0, ThemeManager.LINE);
			canvas.rect(x, y, width, height, 0, Colors.fade(ThemeManager.raised(), 0.55F));
		}
		float appear = Anim.easeOut(content.to(1, Anim.NORMAL));
		canvas.save();
		canvas.opacity(appear);
		canvas.translate((1 - appear) * 14, 0);

		int own = ClientSettings.INSTANCE.colorful() ? module.category().color() : Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F);
		canvas.gradientY(x + (Preview.isOn() ? 1 : 0.6F), y + 1, width - 2, 84, Preview.isOn() ? ThemeManager.radius() : 0, Colors.fade(own, 0.16F), Colors.fade(own, 0));
		float lit = on.to(module.isEnabled(), Anim.NORMAL);
		canvas.shadow(x + PADDING + 5, y + 22, 24, 24, 9, 13, Colors.fade(lit > 0.5F ? ThemeManager.accent(0) : own, 0.25F + 0.35F * lit));
		canvas.rect(x + PADDING, y + 16, 34, 34, 11, Colors.fade(own, 0.16F * (1 - lit)));
		canvas.outline(x + PADDING, y + 16, 34, 34, 11, canvas.hairline(), Colors.fade(own, 0.45F * (1 - lit)));
		canvas.gradientDiagonal(x + PADDING, y + 16, 34, 34, 11, Colors.fade(ThemeManager.accent(0), lit), Colors.fade(ThemeManager.accent(1), lit));
		canvas.icon(ModuleIcons.of(module), x + PADDING + 17, y + 33, 18, Colors.mix(own, ThemeManager.onAccent(), lit));
		float textX = x + PADDING + 44;
		float space = width - 2 * PADDING - 44 - (preview == null ? 32 : 62);
		canvas.textCentered(UiFont.SEMIBOLD, 14, UiFont.SEMIBOLD.fit(module.name(), 14, space), textX, y + 26.5F, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10, module.category().title(), textX, y + 42, ThemeManager.MUTED);
		close.placeRight(x + width - 12, y + 20, 26);
		close.render(ui);
		if (preview != null) {
			preview.active(Preview.isOn()).placeRight(x + width - 42, y + 20, 26);
			preview.render(ui);
		}

		float line = y + 66;
		for (String text : UiFont.MEDIUM.wrap(module.description(), 10.5F, width - 2 * PADDING, 3)) {
			canvas.textCentered(UiFont.MEDIUM, 10.5F, text, x + PADDING, line, ThemeManager.MUTED);
			line += 14;
		}
		contentTop = line + 2;
		renderContent(ui);
		renderFooter(ui);
		canvas.restore();
	}

	private void renderContent(UiContext ui) {
		Canvas canvas = ui.canvas();
		float viewHeight = y + height - FOOTER - contentTop;
		float inner = width - 2 * PADDING;
		scroller.setBounds(x, contentTop, width - 4, viewHeight);
		float offset = scroller.update(contentHeight());
		canvas.pushClip(x + 0.6F, contentTop, width - 0.6F, viewHeight);
		boolean mouse = ui.limitMouse(x, contentTop, width, viewHeight);

		float line = contentTop + 2 - offset;
		boolean running = module.isEnabled();
		canvas.rect(x + PADDING, line, inner, 42, 11, ThemeManager.SURFACE);
		canvas.gradientX(x + PADDING, line, inner, 42, 11, Colors.fade(ThemeManager.accent(0), 0.24F * on.get()), Colors.fade(ThemeManager.accent(1), 0.08F * on.get()));
		canvas.outline(x + PADDING, line, inner, 42, 11, canvas.hairline(), Colors.mix(ThemeManager.LINE, Colors.fade(ThemeManager.primary(), 0.5F), on.get()));
		Glow.mouse(ui, x + PADDING, line, inner, 42, 11);
		if (running) {
			canvas.shadow(x + PADDING + 13, line + 18, 6, 6, 3, 6, Colors.fade(ThemeManager.SUCCESS, 0.8F));
		}
		canvas.circle(x + PADDING + 16, line + 21, 3, running ? ThemeManager.SUCCESS : ThemeManager.FAINT);
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, running ? "Eingeschaltet" : "Ausgeschaltet", x + PADDING + 27, line + 21, ThemeManager.TEXT);
		toggle.place(x + width - PADDING - 12, line + 21);
		toggle.render(ui);
		line += 52;

		line += keyGroup.layout(x + PADDING, line, inner) + 10;
		keyGroup.render(ui);
		if (!module.settings().isEmpty()) {
			canvas.textCentered(UiFont.SEMIBOLD, 10, "Einstellungen", x + PADDING + 2, line + 10, ThemeManager.MUTED);
			line += 24;
			if (search != null) {
				search.setBounds(x + PADDING, line, inner, 28);
				search.render(ui);
				line += 38;
			}
			settings.layout(x + PADDING, line, inner);
			settings.render(ui);
			settings.follow(scroller, contentTop - offset);
			if (settings.visibleRows().isEmpty()) {
				canvas.textMiddle(UiFont.MEDIUM, 10.5F, "Keine Einstellung mit diesem Namen", x + width / 2, line + 16, ThemeManager.FAINT);
			}
		}
		navigator.render(ui);
		ui.restoreMouse(mouse);
		canvas.popClip();
		scroller.render(ui);
	}

	private void renderFooter(UiContext ui) {
		Canvas canvas = ui.canvas();
		canvas.rect(x, y + height - FOOTER, width, 0.6F, 0, ThemeManager.LINE);
		reset.disabled(!module.isModified());
		reset.setBounds(x + PADDING, y + height - FOOTER + 11, move == null ? width - 2 * PADDING : (width - 2 * PADDING - 8) / 2, 28);
		reset.render(ui);
		if (move != null) {
			move.setBounds(x + width / 2 + 4, y + height - FOOTER + 11, (width - 2 * PADDING - 8) / 2, 28);
			move.render(ui);
		}
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		navigator.clear();
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (preview != null && preview.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (close.mousePressed(ui, mouseX, mouseY, button) || reset.mousePressed(ui, mouseX, mouseY, button)
				|| move != null && move.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (mouseY >= contentTop && mouseY < y + height - FOOTER && !scroller.mousePressed(ui, mouseX, mouseY, button)
				&& !toggle.mousePressed(ui, mouseX, mouseY, button) && !keyGroup.mousePressed(ui, mouseX, mouseY, button)
				&& (search == null || !search.mousePressed(ui, mouseX, mouseY, button))) {
			settings.mousePressed(ui, mouseX, mouseY, button);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		scroller.mouseScrolled(mouseX, mouseY, amount);
		return contains(mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(UiContext ui, KeyEvent event) {
		List<KeyTarget> targets = new ArrayList<>();
		targets.add(keyRow);
		targets.addAll(settings.visibleRows());
		return navigator.keyPressed(ui, event, targets, scroller, contentTop - scroller.offset());
	}

	private float contentHeight() {
		return 44 + 10 + keyGroup.preferredHeight() + 10 + settings.preferredHeight() + 10
				+ (module.settings().isEmpty() ? 0 : 24) + (search == null ? 0 : 38);
	}
}
