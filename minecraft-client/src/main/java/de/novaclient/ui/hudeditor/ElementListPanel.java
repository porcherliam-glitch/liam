package de.novaclient.ui.hudeditor;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.HudModule;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** All displays with a switch, and a few ready-made selections. */
final class ElementListPanel extends Component {
	static final float WIDTH = 540;
	private static final int COLUMNS = 3;
	private static final float ROW = 33;
	private static final float HEAD = 42;

	/** A selection of displays that go well together. */
	private record Choice(String title, String icon, List<HudModule> modules) {
	}

	private final HudEditorScreen editor;
	private final Anim open = new Anim(0);
	private final List<Choice> choices = List.of(new Choice("Schlank", "feather", List.of(Modules.INFO_BAR, Modules.COORDINATES, Modules.ARMOR, Modules.ISLAND)),
			new Choice("PvP", "swords", List.of(Modules.INFO_BAR, Modules.KEYSTROKES, Modules.CPS, Modules.TARGET_HUD, Modules.ARMOR, Modules.POTIONS, Modules.SUPPLY, Modules.ARRAY_LIST, Modules.LAG_FINDER)),
			new Choice("Abenteuer", "map", List.of(Modules.INFO_BAR, Modules.COORDINATES, Modules.CLOCK, Modules.ARMOR, Modules.INVENTORY, Modules.NEARBY, Modules.SPEED_DISPLAY, Modules.BOT_STATUS, Modules.ISLAND)),
			new Choice("Alles", "layout-grid", Modules.hud()), new Choice("Nichts", "eye-off", List.of()));
	private final Map<HudModule, Anim> switches = new IdentityHashMap<>();

	ElementListPanel(HudEditorScreen editor) {
		this.editor = editor;
	}

	static float preferredHeight() {
		return 14 + HEAD + (Modules.hud().size() + COLUMNS - 1) / COLUMNS * ROW;
	}

	private float[] cell(int index) {
		float cellWidth = (width - 20) / COLUMNS;
		return new float[] {x + 10 + index % COLUMNS * cellWidth, y + HEAD + 4 + index / COLUMNS * ROW, cellWidth - 5, ROW - 5};
	}

	private float[] chip(int index) {
		float right = x + width - 10;
		for (int i = choices.size() - 1; i >= index; i--) {
			right -= UiFont.SEMIBOLD.width(choices.get(i).title, 10) + 36 + (i == index ? 0 : 5);
		}
		return new float[] {right, y + 10, UiFont.SEMIBOLD.width(choices.get(index).title, 10) + 31, 24};
	}

	/** Middle of an entry (used by the in-game test). */
	float[] entryCenter(HudModule module) {
		float[] cell = cell(Modules.hud().indexOf(module));
		return new float[] {cell[0] + cell[2] / 2, cell[1] + cell[3] / 2};
	}

	boolean animate(boolean shown) {
		return open.to(shown, Anim.NORMAL) > 0.01F;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		canvas.save();
		canvas.opacity(open.get());
		canvas.translate(0, (1 - Anim.easeOut(open.get())) * 10);
		canvas.shadow(x, y + 10, width, height, 14, 30, 0xA0000000);
		canvas.rect(x, y, width, height, 14, Colors.fade(ThemeManager.background(), 0.96F));
		Glow.aurora(canvas, x, y, width, height, 14, 0.9F);
		canvas.outline(x, y, width, height, 14, canvas.hairline(), ThemeManager.LINE_STRONG);
		List<HudModule> modules = Modules.hud();
		long on = modules.stream().filter(HudModule::isEnabled).count();
		canvas.textCentered(UiFont.SEMIBOLD, 12, on + " von " + modules.size(), x + 16, y + 22, ThemeManager.TEXT);
		for (int i = 0; i < choices.size(); i++) {
			float[] place = chip(i);
			boolean over = ui.isOver(place[0], place[1], place[2], place[3]);
			if (over) {
				ui.hand();
			}
			canvas.rect(place[0], place[1], place[2], place[3], 12, over ? Colors.fade(ThemeManager.primary(), 0.30F) : ThemeManager.SURFACE);
			canvas.outline(place[0], place[1], place[2], place[3], 12, canvas.hairline(), over ? Colors.fade(ThemeManager.primary(), 0.8F) : ThemeManager.LINE_STRONG);
			canvas.icon(choices.get(i).icon, place[0] + 14, place[1] + 12, 12, over ? 0xFFFFFFFF : Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F));
			canvas.textCentered(UiFont.SEMIBOLD, 10, choices.get(i).title, place[0] + 23, place[1] + 12, over ? 0xFFFFFFFF : ThemeManager.TEXT);
		}
		for (int i = 0; i < modules.size(); i++) {
			HudModule module = modules.get(i);
			float[] cell = cell(i);
			boolean over = ui.isOver(cell[0], cell[1], cell[2], cell[3]);
			if (over) {
				ui.hand();
				editor.highlight(module);
				ui.tooltip(module.description());
			}
			float strength = switches.computeIfAbsent(module, key -> new Anim(key.isEnabled() ? 1 : 0)).to(module.isEnabled(), Anim.FAST);
			float middle = cell[1] + cell[3] / 2;
			canvas.rect(cell[0], cell[1], cell[2], cell[3], 9, over ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
			canvas.gradientX(cell[0], cell[1], cell[2], cell[3], 9, Colors.fade(ThemeManager.accent(0), 0.24F * strength), Colors.fade(ThemeManager.accent(1), 0.06F * strength));
			canvas.outline(cell[0], cell[1], cell[2], cell[3], 9, canvas.hairline(), Colors.mix(ThemeManager.LINE, Colors.fade(ThemeManager.primary(), 0.55F), strength));
			canvas.icon(ModuleIcons.of(module), cell[0] + 16, middle, 13, Colors.mix(ThemeManager.FAINT, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.35F), strength));
			canvas.textCentered(UiFont.MEDIUM, 11, UiFont.MEDIUM.fit(module.name(), 11, cell[2] - 62), cell[0] + 30, middle, Colors.mix(over ? ThemeManager.TEXT : ThemeManager.MUTED, ThemeManager.TEXT, strength));
			float knobX = cell[0] + cell[2] - 26;
			canvas.rect(knobX, middle - 5, 18, 10, 5, Colors.mix(0xFF2A2C3C, ThemeManager.accent(0.3F), strength));
			canvas.circle(knobX + 5 + 8 * strength, middle, 3.6F, Colors.mix(0xFF8D90A6, 0xFFFFFFFF, strength));
		}
		canvas.restore();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		for (int i = 0; i < choices.size(); i++) {
			float[] place = chip(i);
			if (mouseX >= place[0] && mouseX < place[0] + place[2] && mouseY >= place[1] && mouseY < place[1] + place[3]) {
				editor.remember();
				List<HudModule> wanted = choices.get(i).modules;
				Modules.hud().forEach(module -> module.setEnabled(wanted.contains(module)));
				editor.select(null);
				NovaClient.config().changed();
				SoundFx.menu("select");
				return true;
			}
		}
		List<HudModule> modules = Modules.hud();
		for (int i = 0; i < modules.size(); i++) {
			float[] cell = cell(i);
			if (mouseX >= cell[0] && mouseX < cell[0] + cell[2] && mouseY >= cell[1] && mouseY < cell[1] + cell[3]) {
				editor.remember();
				modules.get(i).toggle();
				NovaClient.config().changed();
				editor.select(modules.get(i).isEnabled() ? modules.get(i) : null);
			}
		}
		return true;
	}
}
