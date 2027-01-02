package de.novaclient.ui.clickgui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.cosmetic.LookPackModule;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Three questions on the first start: which look, what for, and how much the computer can do. */
public final class WelcomeScreen extends NovaScreen {
	private static final float MAX_WIDTH = 980;
	private static final float MAX_HEIGHT = 600;
	private static final int IN_A_ROW = 7;
	private static final float GAP = 10;

	/** One answer. */
	private final class Tile extends Component {
		private final String title;
		private final String text;
		private final Identifier picture;
		private final Icon icon;
		private final int number;
		private final Consumer<Integer> choose;
		private final int[] chosen;
		private final Anim hover = new Anim(0);
		private final Anim on = new Anim(0);

		private Tile(String title, String text, String picture, Icon icon, int number, int[] chosen, Consumer<Integer> choose) {
			this.title = title;
			this.text = text;
			this.picture = picture == null ? null : NovaClient.id("textures/ui/look/" + picture.toLowerCase(java.util.Locale.ROOT).replace("ü", "ue") + ".png");
			this.icon = icon;
			this.number = number;
			this.chosen = chosen;
			this.choose = choose;
		}

		@Override
		public void render(UiContext context) {
			Canvas canvas = context.canvas();
			boolean over = context.isOver(this);
			if (over) {
				context.hand();
			}
			float glow = hover.to(over, Anim.FAST);
			float strength = on.to(chosen[0] == number, Anim.NORMAL);
			int line = Colors.mix(Colors.mix(ThemeManager.LINE_STRONG, 0x60FFFFFF, glow), ThemeManager.primary(), strength);
			canvas.rect(x, y, width, height, 10, Colors.mix(0xFF15151F, 0xFF1D1D2B, glow));
			if (picture != null) {
				canvas.image(picture, x + 3, y + 3, width - 6, height - 23);
				if (glow + strength > 0) {
					canvas.rect(x + 3, y + 3, width - 6, height - 23, 0, Colors.fade(0xFFFFFFFF, 0.06F * glow));
					canvas.shadow(x + 4, y + 6, width - 8, height - 10, 10, 12, Colors.fade(ThemeManager.primary(), 0.22F * strength));
				}
				canvas.textMiddle(UiFont.SEMIBOLD, 10.5F, title, x + width / 2, y + height - 10.5F, Colors.mix(0xFFCDCEDC, 0xFFFFFFFF, Math.max(glow, strength)));
			} else {
				canvas.rect(x, y, width, height, 10, Colors.fade(ThemeManager.primary(), 0.16F * strength));
				canvas.icon(icon, x + 22, y + height / 2, 18, Colors.mix(ThemeManager.MUTED, ThemeManager.primary(), Math.max(strength, glow * 0.5F)));
				List<String> lines = UiFont.MEDIUM.wrap(text, 9.5F, width - 62, 2);
				float row = y + height / 2 - lines.size() * 6;
				canvas.textCentered(UiFont.SEMIBOLD, 12, title, x + 40, row, ThemeManager.TEXT);
				for (String part : lines) {
					row += lines.size() > 1 ? 12.5F : 15;
					canvas.textCentered(UiFont.MEDIUM, 9.5F, part, x + 40, row, ThemeManager.MUTED);
				}
			}
			canvas.outline(x, y, width, height, 10, strength > 0.5F ? 1.6F : canvas.hairline(), line);
			if (strength > 0) {
				canvas.circle(x + width - 13, y + 13, 8 * strength, ThemeManager.primary());
				canvas.icon(Icon.CHECK, x + width - 13, y + 13, 10 * strength, 0xFFFFFFFF);
			}
		}

		@Override
		public boolean mousePressed(UiContext context, double mouseX, double mouseY, int button) {
			if (!contains(mouseX, mouseY)) {
				return false;
			}
			chosen[0] = number;
			choose.accept(number);
			return true;
		}
	}

	private final int[] look = {0};
	private final int[] play = {0};
	private final int[] power = {1};
	private final List<Tile> looks = new ArrayList<>();
	private final List<Tile> plays = new ArrayList<>();
	private final List<Tile> powers = new ArrayList<>();
	private final Button done = new Button(Icon.CHECK, "Los geht's", Button.Style.PRIMARY, this::finish);
	private final Button skip = new Button(null, "Überspringen", Button.Style.NORMAL, this::leave);
	private float left;
	private float top;
	private float wide;
	private float high;
	private float rowTop;
	private float pictureHeight;
	private float answerHeight;

	public WelcomeScreen() {
		super("NOVA Schnellstart");
		String[] packs = Modules.LOOK_PACK.names();
		looks.add(new Tile("Schlicht", "", "Schlicht", null, 0, look, this::show));
		for (int i = 0; i < LookPackModule.WITH_PICTURE; i++) {
			looks.add(new Tile(packs[i], "", packs[i], null, i + 1, look, this::show));
		}
		Consumer<Integer> nothing = number -> {
		};
		plays.add(new Tile("Nur schön", "Anzeigen und Optik, sonst nichts", null, Icon.COSMETICS, 0, play, nothing));
		plays.add(new Tile("Überleben", "Hell, Kisten sehen, essen, richtiges Werkzeug", null, Icon.WORLD, 1, play, nothing));
		plays.add(new Tile("PvP", "AutoTotem, Rüstung, ESP, Gegner-Anzeige", null, Icon.COMBAT, 2, play, nothing));
		plays.add(new Tile("HvH", "Taste R schaltet alles für den Kampf an", null, Icon.RAGE, 3, play, nothing));
		powers.add(new Tile("Viele FPS", "Für schwache Computer und große Kämpfe", null, Icon.GAUGE, 0, power, nothing));
		powers.add(new Tile("Ausgewogen", "Schön und trotzdem schnell", null, Icon.GAUGE, 1, power, nothing));
		powers.add(new Tile("Maximal", "Schatten, Sonnenstrahlen, Kino-Look", null, Icon.GAUGE, 2, power, nothing));
	}

	/** A small file says that the questions were asked, no matter which profile is loaded. */
	private static Path marker() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/started");
	}

	public static boolean isNeeded() {
		return !Files.exists(marker());
	}

	public static void remember() {
		try {
			Files.createDirectories(marker().getParent());
			Files.writeString(marker(), "");
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not remember the quick start", exception);
		}
	}

	/** Shows the look at once behind the window. */
	private void show(int number) {
		Modules.LOOK_PACK.choose(number - 1);
	}

	private static void on(Module... modules) {
		for (Module module : modules) {
			module.setEnabled(true);
		}
	}

	private static void set(Module module, String id, String option) {
		module.settings().stream().filter(setting -> setting.id().equals(id) && setting instanceof ModeSetting).forEach(setting -> ((ModeSetting) setting).set(option));
	}

	/** Middle of an answer: row 0 to 2 (for the test). */
	public float[] answerCenter(int row, int number) {
		return List.of(looks, plays, powers).get(row).get(number).center();
	}

	public float[] doneCenter() {
		return done.center();
	}

	private void finish() {
		switch (play[0]) {
			case 1 -> on(Modules.AUTO_SPRINT, Modules.FULLBRIGHT, Modules.AUTO_TOOL, Modules.AUTO_EAT, Modules.STORAGE_ESP, Modules.WAYPOINTS, Modules.DEATH_POINT, Modules.COORDINATES, Modules.ARMOR);
			case 2 -> on(Modules.AUTO_SPRINT, Modules.AUTO_TOTEM, Modules.AUTO_ARMOR, Modules.ESP, Modules.TARGET_HUD, Modules.ARMOR, Modules.POTIONS, Modules.KEYSTROKES, Modules.CPS);
			case 3 -> {
				on(Modules.AUTO_SPRINT, Modules.ESP, Modules.TARGET_HUD, Modules.ARMOR, Modules.POTIONS, Modules.KEYSTROKES);
				Modules.HVH_MODE.setKey(GLFW.GLFW_KEY_R);
			}
			default -> on(Modules.AUTO_SPRINT);
		}
		boolean most = power[0] == 2;
		set(Modules.SKY, "quality", new String[] {"Niedrig", "Mittel", "Hoch"}[power[0]]);
		Modules.PERFORMANCE.setEnabled(power[0] == 0);
		Modules.SHADER_LIGHT.setEnabled(most);
		Modules.PICTURE.setEnabled(most);
		Modules.REALISTIC_WATER.setEnabled(most);
		// The look is now the normal state, nothing to go back to.
		Modules.LOOK_PACK.keep();
		leave();
	}

	private void leave() {
		remember();
		NovaClient.config().changed();
		Minecraft.getInstance().setScreen(new ClickGuiScreen());
	}

	@Override
	protected void layout(float screenWidth, float screenHeight) {
		wide = Math.min(MAX_WIDTH, screenWidth - 24);
		high = Math.min(MAX_HEIGHT, screenHeight - 20);
		left = (screenWidth - wide) / 2;
		top = (screenHeight - high) / 2;
		// Title, three headings and the buttons need the same room in every window; the answers share the rest.
		float rest = high - 76 - 3 * 30 - 56;
		answerHeight = Math.min(58, rest * 0.19F);
		float each = (wide - 48 - GAP * (IN_A_ROW - 1)) / IN_A_ROW;
		float one = Math.min(each * 0.70F + 22, (rest - 2 * answerHeight - GAP) / 2);
		pictureHeight = 2 * one + GAP;
		// No empty room below the last row
		high -= Math.max(0, rest - pictureHeight - 2 * answerHeight);
		top = (screenHeight - high) / 2;
		rowTop = top + 76 + 24;
		for (int i = 0; i < looks.size(); i++) {
			// The second row is one tile shorter and stands in the middle
			float shift = i < IN_A_ROW ? 0 : (IN_A_ROW - (looks.size() - IN_A_ROW)) * (each + GAP) / 2;
			looks.get(i).setBounds(left + 24 + shift + i % IN_A_ROW * (each + GAP), rowTop + i / IN_A_ROW * (one + GAP), each, one);
		}
		row(plays, rowTop + pictureHeight + 32, answerHeight);
		row(powers, rowTop + pictureHeight + answerHeight + 64, answerHeight);
		done.setBounds(left + wide - 24 - 130, top + high - 44, 130, 30);
		skip.setBounds(left + 24, top + high - 44, 110, 30);
	}

	private void row(List<Tile> tiles, float y, float height) {
		float width = (wide - 48 - GAP * (tiles.size() - 1)) / tiles.size();
		for (int i = 0; i < tiles.size(); i++) {
			tiles.get(i).setBounds(left + 24 + i * (width + GAP), y, width, height);
		}
	}

	@Override
	protected void draw(float screenWidth, float screenHeight) {
		Canvas canvas = ui.canvas();
		canvas.save();
		float appear = Anim.easeOut(opening.get());
		canvas.opacity(appear);
		canvas.translate(0, (1 - appear) * 12);
		canvas.shadow(left, top + 10, wide, high, 18, 40, 0xB0000000);
		canvas.rect(left, top, wide, high, 18, ThemeManager.panel());
		canvas.gradientDiagonal(left, top, wide, high, 18, Colors.fade(ThemeManager.primary(), 0.12F), Colors.fade(ThemeManager.secondary(), 0.03F));
		Glow.aurora(canvas, left, top, wide, high, 18, 1);
		canvas.outlineGradient(left, top, wide, high, 18, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.6F), ThemeManager.LINE_STRONG);
		Modules.MENU_DEPTH.runner(canvas, left, top, wide, high, 18);
		canvas.textGradient(UiFont.SEMIBOLD, 20, "Willkommen bei NOVA", left + 24, top + 38, 0, ThemeManager.primary(), ThemeManager.secondary());
		canvas.textCentered(UiFont.MEDIUM, 10.5F, "Drei Klicks, und alles passt zu dir. Jeder Look ist sofort hinter dem Fenster zu sehen. Später änderst du alles im Menü (rechte Umschalttaste).", left + 24, top + 54, ThemeManager.MUTED);
		heading(canvas, "1", "Welcher Look?", rowTop - 12);
		heading(canvas, "2", "Was spielst du?", rowTop + pictureHeight + 20);
		heading(canvas, "3", "Wie stark ist dein Computer?", rowTop + pictureHeight + answerHeight + 52);
		looks.forEach(tile -> tile.render(ui));
		plays.forEach(tile -> tile.render(ui));
		powers.forEach(tile -> tile.render(ui));
		done.render(ui);
		skip.render(ui);
		canvas.restore();
	}

	private void heading(Canvas canvas, String number, String text, float y) {
		canvas.circle(left + 32, y, 7.5F, ThemeManager.primary());
		canvas.textMiddle(UiFont.SEMIBOLD, 9, number, left + 32, y, 0xFFFFFFFF);
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, text, left + 46, y, ThemeManager.TEXT);
	}

	@Override
	protected boolean pressed(double mouseX, double mouseY, int button, boolean doubleClick) {
		for (List<Tile> tiles : List.of(looks, plays, powers)) {
			for (Tile tile : tiles) {
				if (tile.mousePressed(ui, mouseX, mouseY, button)) {
					return true;
				}
			}
		}
		return done.mousePressed(ui, mouseX, mouseY, button) || skip.mousePressed(ui, mouseX, mouseY, button);
	}

	@Override
	protected boolean typedKey(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ENTER) {
			finish();
			return true;
		}
		if (event.isEscape()) {
			leave();
			return true;
		}
		return false;
	}
}
