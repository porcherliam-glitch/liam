package de.novaclient.ui.clickgui;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.feature.cosmetic.LookPackModule;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.ToggleSwitch;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** The start page: greeting, looks with pictures, what is on, favorites and what was used last. */
final class HomePageComponent extends Component {
	private static final float PADDING = 18;
	private static final float GAP = 12;

	/** A look with its picture. */
	private static final class LookTile extends Component {
		private final int number;
		private final String title;
		private final Identifier picture;
		private final Anim hover = new Anim(0);
		private final Anim chosen = new Anim(0);

		private LookTile(int number, String title) {
			this.number = number;
			this.title = title;
			this.picture = LookPackModule.pictureOf(title);
		}

		@Override
		public void render(UiContext ui) {
			Canvas canvas = ui.canvas();
			boolean over = ui.isOver(this);
			if (over) {
				ui.hand();
			}
			float glow = hover.to(over, Anim.FAST);
			float strength = chosen.to(Modules.LOOK_PACK.shownLook() == number, Anim.NORMAL);
			if (glow + strength > 0) {
				canvas.shadow(x + 3, y + 6, width - 6, height - 6, 11, 14, Colors.fade(ThemeManager.primary(), Math.max(glow * 0.35F, strength * 0.5F)));
			}
			canvas.save();
			canvas.translate(0, -2 * glow);
			canvas.rect(x, y, width, height, 11, ThemeManager.panel());
			canvas.image(picture, x + 3, y + 3, width - 6, height - 24);
			canvas.outline(x, y, width, height, 11, strength > 0.5F ? 1.5F : canvas.hairline(), Colors.mix(Colors.mix(ThemeManager.LINE_STRONG, 0x60FFFFFF, glow), ThemeManager.primary(), strength));
			canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, UiFont.SEMIBOLD.fit(title, 10.5F, width - 8), x + width / 2, y + height - 10.5F, Colors.mix(0xFFCDCEDC, ThemeManager.TEXT, Math.max(glow, strength)));
			if (strength > 0) {
				canvas.circle(x + width - 11, y + 11, 7 * strength, ThemeManager.primary());
				canvas.icon(Icon.CHECK, x + width - 11, y + 11, 9 * strength, ThemeManager.onAccent());
			}
			canvas.restore();
		}

		@Override
		public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
			if (!contains(mouseX, mouseY)) {
				return false;
			}
			SoundFx.menu("on");
			Modules.LOOK_PACK.choose(number);
			NovaClient.config().changed();
			return true;
		}
	}

	/** A module in one line. */
	private final class Line extends Component {
		private final Module module;
		private final ToggleSwitch toggle;
		private final Anim hover = new Anim(0);

		private Line(Module module) {
			this.module = module;
			this.toggle = new ToggleSwitch(module::isEnabled, () -> {
				module.toggle();
				SoundFx.menu(module.isEnabled() ? "on" : "off");
				NovaClient.config().changed();
			});
		}

		@Override
		public void render(UiContext ui) {
			Canvas canvas = ui.canvas();
			boolean over = ui.isOver(this);
			if (over) {
				ui.hand();
			}
			float glow = hover.to(over, Anim.FAST);
			canvas.rect(x, y, width, height, 9, Colors.fade(ThemeManager.SURFACE_HOVER, glow));
			int own = ClientSettings.INSTANCE.colorful() ? module.category().color() : Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F);
			canvas.rect(x + 6, y + 5, 24, 24, 7, Colors.fade(own, 0.14F));
			canvas.icon(ModuleIcons.of(module), x + 18, y + 17, 13, own);
			canvas.textCentered(UiFont.SEMIBOLD, 11.5F, UiFont.SEMIBOLD.fit(module.name(), 11.5F, width - 90), x + 39, y + 11.5F, ThemeManager.TEXT);
			canvas.textCentered(UiFont.MEDIUM, 9, module.category().title(), x + 39, y + 24, ThemeManager.MUTED);
			toggle.place(x + width - 8, y + height / 2);
			toggle.render(ui);
		}

		@Override
		public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
			if (!contains(mouseX, mouseY)) {
				return false;
			}
			if (!toggle.mousePressed(ui, mouseX, mouseY, button)) {
				screen.showModule(module);
			}
			return true;
		}
	}

	private final ClickGuiScreen screen;
	private final List<LookTile> looks = new ArrayList<>();
	private final Button look;
	private final Button hud;
	private final Button quick;
	private final Scroller scroller = new Scroller();
	private final Anim appear = new Anim(0);
	private final Map<Module, Line> lines = new HashMap<>();
	private final List<Line> shownLines = new ArrayList<>();
	private final Map<Module, float[]> chips = new LinkedHashMap<>();
	private float contentHeight;

	HomePageComponent(ClickGuiScreen screen) {
		this.screen = screen;
		looks.add(new LookTile(-1, "Schlicht"));
		String[] packs = Modules.LOOK_PACK.names();
		for (int i = 0; i < packs.length; i++) {
			looks.add(new LookTile(i, packs[i]));
		}
		look = new Button(Icon.COSMETICS, "Look anpassen", Button.Style.PRIMARY, () -> screen.showModule(Modules.LOOK_PACK));
		hud = new Button(Icon.HUD, "HUD anordnen", Button.Style.NORMAL, screen::openHudEditor);
		quick = new Button(Icon.PLAY, "Schnellstart", Button.Style.NORMAL, () -> Minecraft.getInstance().setScreen(new WelcomeScreen()));
	}

	void appear() {
		appear.set(0);
	}

	private static String greeting() {
		int hour = LocalTime.now().getHour();
		return hour < 5 ? "Gute Nacht" : hour < 11 ? "Guten Morgen" : hour < 18 ? "Hallo" : "Guten Abend";
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		float visible = Anim.easeOut(appear.to(1, Anim.NORMAL));
		canvas.save();
		canvas.opacity(visible);
		canvas.translate(0, (1 - visible) * 12);
		scroller.setBounds(x, y, width - 5, height);
		float offset = scroller.update(contentHeight);
		canvas.pushClip(x, y, width, height);
		boolean mouse = ui.limitMouse(x, y, width, height);
		float line = y + 16 - offset;
		line = hero(ui, line);
		line = gallery(ui, line);
		line = columns(ui, line);
		contentHeight = line + offset - y + 10;
		ui.restoreMouse(mouse);
		canvas.popClip();
		scroller.render(ui);
		canvas.restore();
	}

	private float hero(UiContext ui, float top) {
		Canvas canvas = ui.canvas();
		float left = x + PADDING;
		float wide = width - 2 * PADDING;
		float high = 116;
		canvas.shadow(left + 10, top + 10, wide - 20, high - 10, 16, 22, Colors.fade(ThemeManager.accent(0), 0.25F));
		canvas.rect(left, top, wide, high, 16, ThemeManager.panel());
		canvas.gradientDiagonal(left, top, wide, high, 16, Colors.fade(ThemeManager.accent(0), 0.62F), Colors.fade(ThemeManager.accent(1), 0.16F));
		Glow.aurora(canvas, left, top, wide, high, 16, 1.6F);
		float drift = AnimationManager.enabled() ? (float) Math.sin(AnimationManager.time() * 0.8F) * 3 : 0;
		canvas.pushClip(left, top, wide, high);
		canvas.iconGradient(Icon.LOGO, left + wide - 92, top + high / 2 + drift, 176, 0x2EFFFFFF, 0x08FFFFFF);
		canvas.popClip();
		canvas.outlineGradient(left, top, wide, high, 16, canvas.hairline(), 0x66FFFFFF, 0x18FFFFFF);
		Glow.mouse(ui, left, top, wide, high, 16);

		canvas.shadow(left + 18, top + 20, 40, 40, 9, 10, 0x80000000);
		canvas.rect(left + 16, top + 16, 42, 42, 9, 0xD0FFFFFF);
		canvas.face(UserCard.skin(), left + 17.5F, top + 17.5F, 39);
		float textX = left + 72;
		canvas.textCentered(UiFont.SEMIBOLD, 19, greeting() + ", " + Minecraft.getInstance().getUser().getName(), textX, top + 28, 0xFFFFFFFF);
		long active = Modules.all().stream().filter(Module::isEnabled).count();
		canvas.textCentered(UiFont.MEDIUM, 11, active + " von " + Modules.all().size() + " Modulen sind an   ·   " + Minecraft.getInstance().getFps() + " FPS   ·   " + UserCard.place(), textX, top + 47, 0xFFD9DAE8);
		float buttonX = left + 16;
		for (Button button : List.of(look, hud, quick)) {
			button.setBounds(buttonX, top + high - 42, button.preferredWidth() + 6, 30);
			button.render(ui);
			buttonX += button.width() + 8;
		}
		return top + high + 16;
	}

	private void heading(Canvas canvas, String icon, String title, String text, float left, float top) {
		canvas.icon(icon, left + 7, top + 8, 14, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
		float wide = canvas.textCentered(UiFont.SEMIBOLD, 13, title, left + 21, top + 8, ThemeManager.TEXT);
		canvas.textCentered(UiFont.MEDIUM, 10, text, left + 29 + wide, top + 8.5F, ThemeManager.FAINT);
	}

	private float gallery(UiContext ui, float top) {
		heading(ui.canvas(), "sparkles", "Dein Look", "Ein Klick, und alles passt zusammen", x + PADDING, top);
		float wide = width - 2 * PADDING;
		int inRow = wide > 560 ? 7 : 5;
		float tile = (wide - (inRow - 1) * 8) / inRow;
		float high = Math.min(110, tile * 0.72F + 24);
		for (int i = 0; i < looks.size(); i++) {
			// A last row that is shorter stands in the middle
			int here = Math.min(inRow, looks.size() - i / inRow * inRow);
			float shift = (inRow - here) * (tile + 8) / 2;
			looks.get(i).setBounds(x + PADDING + shift + i % inRow * (tile + 8), top + 24 + i / inRow * (high + 8), tile, high);
			looks.get(i).render(ui);
		}
		int rows = (looks.size() + inRow - 1) / inRow;
		return top + 24 + rows * (high + 8) + 10;
	}

	private float columns(UiContext ui, float top) {
		Canvas canvas = ui.canvas();
		float wide = width - 2 * PADDING;
		boolean beside = wide > 560;
		float half = beside ? (wide - GAP) / 2 : wide;
		float left = x + PADDING;

		// What is on
		List<Module> active = Modules.all().stream().filter(module -> module.isEnabled() && module.category() != Category.SETTINGS).toList();
		heading(canvas, "circle-check", "Gerade an", "Klick: Einstellungen, Rechtsklick: aus", left, top);
		float chipX = left + 10;
		float chipY = top + 34;
		chips.clear();
		for (Module module : active) {
			float chip = UiFont.SEMIBOLD.width(module.name(), 10) + 30;
			if (chipX + chip > left + half - 10) {
				chipX = left + 10;
				chipY += 29;
			}
			chips.put(module, new float[] {chipX, chipY, chip});
			chipX += chip + 6;
		}
		float boxHeight = active.isEmpty() ? 54 : chipY + 24 - top - 24 + 10;
		canvas.rect(left, top + 24, half, boxHeight, 12, ThemeManager.SURFACE);
		canvas.outline(left, top + 24, half, boxHeight, 12, canvas.hairline(), ThemeManager.LINE);
		if (active.isEmpty()) {
			canvas.textMiddle(UiFont.MEDIUM, 10.5F, "Noch nichts eingeschaltet", left + half / 2, top + 51, ThemeManager.FAINT);
		}
		chips.forEach((module, at) -> {
			boolean over = ui.isOver(at[0], at[1], at[2], 23);
			if (over) {
				ui.hand();
			}
			int own = ClientSettings.INSTANCE.colorful() ? module.category().color() : ThemeManager.primary();
			canvas.rect(at[0], at[1], at[2], 23, 8, Colors.fade(own, over ? 0.26F : 0.13F));
			canvas.outline(at[0], at[1], at[2], 23, 8, canvas.hairline(), Colors.fade(own, over ? 0.7F : 0.32F));
			canvas.icon(ModuleIcons.of(module), at[0] + 13, at[1] + 11.5F, 12, own);
			canvas.textCentered(UiFont.SEMIBOLD, 10, module.name(), at[0] + 22, at[1] + 11.5F, ThemeManager.TEXT);
		});

		// Favorites, filled up with what was used last
		float second = beside ? left + half + GAP : left;
		float secondTop = beside ? top : top + 24 + boxHeight + 16;
		List<Module> wanted = new ArrayList<>(Modules.all().stream().filter(Module::isFavorite).limit(8).toList());
		RecentModules.list().stream().filter(module -> !wanted.contains(module)).limit(Math.max(0, 8 - wanted.size())).forEach(wanted::add);
		heading(canvas, "star", "Favoriten und zuletzt benutzt", "", second, secondTop);
		shownLines.clear();
		float lineY = secondTop + 30;
		for (Module module : wanted) {
			Line line = lines.computeIfAbsent(module, Line::new);
			line.setBounds(second + 6, lineY, half - 12, 34);
			shownLines.add(line);
			lineY += 36;
		}
		float listHeight = wanted.isEmpty() ? 54 : lineY + 4 - secondTop - 24;
		canvas.rect(second, secondTop + 24, half, listHeight, 12, ThemeManager.SURFACE);
		canvas.outline(second, secondTop + 24, half, listHeight, 12, canvas.hairline(), ThemeManager.LINE);
		if (wanted.isEmpty()) {
			canvas.textMiddle(UiFont.MEDIUM, 10.5F, "Der Stern auf einer Karte legt ein Modul hierher", second + half / 2, secondTop + 51, ThemeManager.FAINT);
		}
		shownLines.forEach(line -> line.render(ui));
		return Math.max(top + 24 + boxHeight, secondTop + 24 + listHeight) + 12;
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (scroller.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		for (Button one : List.of(look, hud, quick)) {
			if (one.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		for (LookTile tile : looks) {
			if (tile.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		for (Line line : List.copyOf(shownLines)) {
			if (line.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		for (Map.Entry<Module, float[]> chip : chips.entrySet()) {
			float[] at = chip.getValue();
			if (mouseX >= at[0] && mouseX < at[0] + at[2] && mouseY >= at[1] && mouseY < at[1] + 23) {
				if (button == 1) {
					chip.getKey().setEnabled(false);
					SoundFx.menu("off");
					NovaClient.config().changed();
				} else {
					screen.showModule(chip.getKey());
				}
				return true;
			}
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return scroller.mouseScrolled(mouseX, mouseY, amount);
	}
}
