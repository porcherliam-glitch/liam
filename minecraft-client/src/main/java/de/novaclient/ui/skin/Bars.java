package de.novaclient.ui.skin;

import java.util.Locale;

import de.novaclient.Modules;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Hotbar, hearts, food, armor, experience and the bars of bosses. */
public final class Bars {
	private static final Anim SELECTED = new Anim(-1);
	private static final Anim HEALTH = new Anim(-1);
	private static final Anim LOST = new Anim(-1);
	private static final Anim FOOD = new Anim(-1);
	/** A heart fills 17.6 of the 24 units of its icon. */
	private static final float ICON = 24 / 17.6F;

	private Bars() {
	}

	static boolean hud(GuiGraphics graphics, String name, int x, int y, int width, int height, int fullWidth, int fullHeight, float alpha) {
		if (name.startsWith("heart/")) {
			return Modules.GUI_THEME.hearts() && heart(graphics, name.substring(6), x, y);
		}
		if (name.startsWith("food_") || name.startsWith("armor_") || name.startsWith("air")) {
			return Modules.GUI_THEME.hearts() && symbol(graphics, name, x, y);
		}
		if (!Modules.GUI_THEME.hotbar()) {
			return false;
		}
		switch (name) {
			case "hotbar" -> hotbar(graphics, x, y, width, height);
			case "hotbar_selection" -> selection(graphics, x, y);
			case "hotbar_offhand_left", "hotbar_offhand_right" -> {
				Canvas canvas = Skin.begin(graphics);
				plate(canvas, name.endsWith("left") ? x : x + 7, y + 1, 22, 22);
				canvas.end();
			}
			case "hotbar_attack_indicator_background" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.arc(x + 9, y + 9, 7.5F, 2, 0, 1, 0x70000000, 0x70000000);
				canvas.end();
			}
			case "hotbar_attack_indicator_progress" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.arc(x + 9, y + height - 9, 7.5F, 2, 0, (float) height / fullHeight, Skin.accent(0), Skin.accent(1));
				canvas.end();
			}
			case "effect_background", "effect_background_ambient" -> {
				Canvas canvas = Skin.begin(graphics);
				plate(canvas, x + 1, y + 1, width - 2, height - 2);
				if (name.endsWith("ambient")) {
					canvas.outline(x + 1, y + 1, width - 2, height - 2, 5, canvas.hairline(), Colors.fade(Skin.accent(0), 0.8F));
				}
				canvas.end();
			}
			case "experience_bar_background", "jump_bar_background", "jump_bar_cooldown", "locator_bar_background" -> {
				Canvas canvas = Skin.begin(graphics);
				canvas.rect(x, y + 0.5F, width, 4, 2, 0xA0080910);
				canvas.outline(x, y + 0.5F, width, 4, 2, canvas.hairline(), 0x24FFFFFF);
				canvas.end();
			}
			case "experience_bar_progress" -> fill(graphics, x, y, width, fullWidth, 0xFF6BF178, 0xFFB6FF5C);
			case "jump_bar_progress" -> fill(graphics, x, y, width, fullWidth, 0xFF4FA8FF, 0xFF8FE0FF);
			default -> {
				return false;
			}
		}
		return true;
	}

	private static void fill(GuiGraphics graphics, int x, int y, int width, int fullWidth, int from, int to) {
		Canvas canvas = Skin.begin(graphics);
		int end = Colors.mix(from, to, (float) width / Math.max(1, fullWidth));
		canvas.shadow(x, y + 1, width, 3, 1.5F, 5, Colors.fade(from, 0.45F));
		canvas.gradientX(x, y + 0.5F, Math.max(4, width), 4, 2, from, end);
		canvas.rect(x + 1, y + 1, Math.max(2, width - 2), 1, 0.5F, 0x50FFFFFF);
		canvas.end();
	}

	private static void plate(Canvas canvas, float x, float y, float width, float height) {
		float radius = Modules.GUI_THEME.corners();
		canvas.shadow(x + 1, y + 2, width - 2, height - 2, radius, 7, 0x70000000);
		canvas.rect(x, y, width, height, radius, Colors.fade(ThemeManager.background(), Math.min(0.78F, Modules.GUI_THEME.opacity())));
		canvas.outlineGradient(x, y, width, height, radius, canvas.hairline(), 0x38FFFFFF, 0x14FFFFFF);
	}

	private static void hotbar(GuiGraphics graphics, int x, int y, int width, int height) {
		Canvas canvas = Skin.begin(graphics);
		plate(canvas, x, y, width, height);
		float radius = Modules.GUI_THEME.corners() * 0.6F;
		for (int slot = 0; slot < 9; slot++) {
			canvas.rect(x + 2 + slot * 20, y + 2, 18, 18, radius, 0x0FFFFFFF);
		}
		canvas.end();
	}

	/** The mark glides to the chosen place. */
	private static void selection(GuiGraphics graphics, int x, int y) {
		float middle = graphics.guiWidth() / 2F;
		float wanted = x - middle;
		if (SELECTED.get() == -1 || !AnimationManager.enabled()) {
			SELECTED.set(wanted);
		}
		SELECTED.glide(wanted, Anim.FAST);
		float left = middle + SELECTED.get() + 1.5F;
		float radius = Modules.GUI_THEME.corners() * 0.75F;
		Canvas canvas = Skin.begin(graphics);
		canvas.shadow(left + 1, y + 2.5F, 19, 19, radius, 8, Colors.fade(Skin.accent(0), 0.75F));
		canvas.gradientY(left, y + 1.5F, 21, 21, radius, Colors.fade(Skin.accent(0), 0.62F), Colors.fade(Skin.accent(1), 0.34F));
		canvas.outlineGradient(left, y + 1.5F, 21, 21, radius, Math.max(1, canvas.hairline()), Colors.mix(Skin.accent(0), 0xFFFFFFFF, 0.55F), Skin.accent(1));
		canvas.end();
	}

	private static boolean heart(GuiGraphics graphics, String name, int x, int y) {
		Canvas canvas = Skin.begin(graphics);
		float middleX = x + 4.5F;
		float middleY = y + 4.6F;
		if (name.contains("container")) {
			boolean blinks = name.endsWith("blinking");
			canvas.icon(Icon.HEART_FULL, middleX, middleY + 0.6F, 9.8F * ICON, 0x60000000);
			canvas.icon(Icon.HEART_FULL, middleX, middleY, 9.6F * ICON, blinks ? 0xF0FFFFFF : 0xD0101018);
			canvas.icon(Icon.HEART_FULL, middleX, middleY, 7.4F * ICON, blinks ? 0xFF3A3A48 : 0xC02C2C3A);
			canvas.end();
			return true;
		}
		int light = 0xFFFF6B7C;
		int dark = 0xFFE3183B;
		if (name.startsWith("poisoned")) {
			light = 0xFFC8E65A;
			dark = 0xFF6F9416;
		} else if (name.startsWith("withered")) {
			light = 0xFF6A6476;
			dark = 0xFF2A2633;
		} else if (name.startsWith("absorbing")) {
			light = 0xFFFFE98A;
			dark = 0xFFE89F1E;
		} else if (name.startsWith("frozen")) {
			light = 0xFFD9F7FF;
			dark = 0xFF67BFE6;
		} else if (name.startsWith("vehicle")) {
			light = 0xFFFFBE87;
			dark = 0xFFDB6B2A;
		}
		if (name.endsWith("blinking")) {
			light = Colors.mix(light, 0xFFFFFFFF, 0.55F);
			dark = Colors.mix(dark, 0xFFFFFFFF, 0.55F);
		}
		boolean half = name.contains("half");
		if (half) {
			canvas.pushClip(x - 2, y - 2, 6.5F, 14);
		}
		canvas.iconGradient(Icon.HEART_FULL, middleX, middleY, 8.2F * ICON, light, dark);
		canvas.circle(x + 2.9F, y + 2.9F, 0.9F, 0x90FFFFFF);
		if (half) {
			canvas.popClip();
		}
		if (name.contains("hardcore") && !half) {
			canvas.line(x + 3.2F, y + 4.4F, x + 3.3F, y + 4.5F, 1.1F, 0, 0xFF26060C);
			canvas.line(x + 5.8F, y + 4.4F, x + 5.9F, y + 4.5F, 1.1F, 0, 0xFF26060C);
		}
		canvas.end();
		return true;
	}

	private static boolean symbol(GuiGraphics graphics, String name, int x, int y) {
		Canvas canvas = Skin.begin(graphics);
		float middleX = x + 4.5F;
		float middleY = y + 4.5F;
		if (name.startsWith("air")) {
			if (name.equals("air_bursting")) {
				canvas.arc(middleX, middleY, 4.3F, 0.8F, 0, 1, 0xC0BEE9FF, 0xC070C8FF);
			} else {
				boolean full = name.equals("air");
				canvas.circle(middleX, middleY, 3.9F, full ? 0xFF4FB4F5 : 0x60101018);
				canvas.arc(middleX, middleY, 4.1F, 0.7F, 0, 1, full ? 0xFFD4F2FF : 0x38FFFFFF, full ? 0xFF8BD4FF : 0x18FFFFFF);
				if (full) {
					canvas.circle(x + 3.1F, y + 3.1F, 1, 0xE0FFFFFF);
				}
			}
			canvas.end();
			return true;
		}
		boolean food = name.startsWith("food");
		boolean sick = name.endsWith("hunger");
		Icon icon = food ? Icon.FOOD_FULL : Icon.SHIELD_FULL;
		float grow = food ? 24 / 18.4F : ICON * 0.98F;
		int light = food ? sick ? 0xFFC3D06A : 0xFFFFC98A : 0xFFF2F6FF;
		int dark = food ? sick ? 0xFF6E7C22 : 0xFFC4702B : 0xFF8FA3C7;
		// The game draws an empty one below food, but not below armor.
		if (!food || name.startsWith("food_empty")) {
			canvas.icon(icon, middleX, middleY + 0.6F, 9.6F * grow, 0x60000000);
			canvas.icon(icon, middleX, middleY, 9.4F * grow, 0xD0101018);
			canvas.icon(icon, middleX, middleY, 7.2F * grow, 0xC02C2C3A);
		}
		if (!name.contains("empty")) {
			boolean half = name.contains("half");
			if (half) {
				// Food goes away from the left, armor from the right.
				canvas.pushClip(food ? x + 4.5F : x - 2, y - 2, 6.5F, 14);
			}
			canvas.iconGradient(icon, middleX, middleY, 8 * grow, light, dark);
			if (half) {
				canvas.popClip();
			}
		}
		canvas.end();
		return true;
	}

	static boolean boss(GuiGraphics graphics, String name, int x, int y, int width, int height, int fullWidth) {
		if (name.startsWith("notched")) {
			if (name.endsWith("progress")) {
				return true;
			}
			int parts = Integer.parseInt(name.replaceAll("[^0-9]", ""));
			Canvas canvas = Skin.begin(graphics);
			for (int i = 1; i < parts; i++) {
				canvas.rect(x + (float) fullWidth * i / parts - 0.4F, y, 0.8F, 5, 0, 0xB0000000);
			}
			canvas.end();
			return true;
		}
		int color = switch (name.substring(0, name.indexOf('_'))) {
			case "pink" -> 0xFFFF6BD0;
			case "blue" -> 0xFF4FB6FF;
			case "red" -> 0xFFFF4D5E;
			case "green" -> 0xFF5BE584;
			case "yellow" -> 0xFFFFD84F;
			case "purple" -> 0xFFB06BFF;
			default -> 0xFFF2F3FA;
		};
		Canvas canvas = Skin.begin(graphics);
		if (name.endsWith("background")) {
			canvas.shadow(x - 1, y + 1, width + 2, 6, 3, 6, 0x80000000);
			canvas.rect(x - 1, y - 1, width + 2, 7, 3.5F, 0xC00A0B12);
			canvas.outline(x - 1, y - 1, width + 2, 7, 3.5F, canvas.hairline(), Colors.fade(color, 0.5F));
		} else {
			float wide = Math.max(5, width);
			canvas.shadow(x, y, wide, 5, 2.5F, 6, Colors.fade(color, 0.55F));
			canvas.gradientX(x, y, wide, 5, 2.5F, Colors.mix(color, 0xFF000000, 0.28F), color);
			canvas.rect(x + 1.5F, y + 0.8F, Math.max(2, wide - 3), 1.2F, 0.6F, 0x60FFFFFF);
		}
		canvas.end();
		return true;
	}

	/** Health, food, armor and air as smooth bars instead of rows of pictures. */
	public static boolean status(GuiGraphics graphics, Player player) {
		if (!Modules.GUI_THEME.bars()) {
			return false;
		}
		float left = graphics.guiWidth() / 2F - 91;
		float right = graphics.guiWidth() / 2F + 10;
		float top = graphics.guiHeight() - 39;
		float most = Math.max(1, player.getMaxHealth());
		float health = player.getHealth() / most;
		if (HEALTH.get() < 0) {
			HEALTH.set(health);
			LOST.set(health);
			FOOD.set(1);
		}
		HEALTH.glide(health, Anim.NORMAL);
		// What was just lost stays white for a moment.
		if (LOST.get() < HEALTH.get()) {
			LOST.set(HEALTH.get());
		} else {
			LOST.glide(HEALTH.get(), 0.9F);
		}
		int light = 0xFFFF6B7C;
		int dark = 0xFFE3183B;
		if (player.hasEffect(MobEffects.POISON)) {
			light = 0xFFC8E65A;
			dark = 0xFF6F9416;
		} else if (player.hasEffect(MobEffects.WITHER)) {
			light = 0xFF6A6476;
			dark = 0xFF2A2633;
		} else if (player.isFullyFrozen()) {
			light = 0xFFD9F7FF;
			dark = 0xFF67BFE6;
		}
		Canvas canvas = Skin.begin(graphics);
		float pulse = health < 0.3F && AnimationManager.enabled() ? 0.5F + 0.5F * (float) Math.sin(AnimationManager.time() * 9) : 0;
		bar(canvas, left, top, HEALTH.get(), LOST.get(), Colors.mix(light, 0xFFFFFFFF, pulse * 0.4F), dark);
		float extra = Math.min(1, player.getAbsorptionAmount() / most);
		if (extra > 0) {
			canvas.gradientX(left, top + 6, 81 * extra, 3, 1.5F, 0xFFFFE98A, 0xFFE89F1E);
		}
		String number = number(player.getHealth() + player.getAbsorptionAmount());
		canvas.icon(Icon.HEART_FULL, left + 6, top + 4.5F, 8, 0xFFFFFFFF);
		canvas.textCentered(UiFont.SEMIBOLD, 6.5F, number, left + 11.5F, top + 4.6F, 0xFFFFFFFF);

		FOOD.glide(player.getFoodData().getFoodLevel() / 20F, Anim.NORMAL);
		boolean sick = player.hasEffect(MobEffects.HUNGER);
		bar(canvas, right, top, FOOD.get(), FOOD.get(), sick ? 0xFFC3D06A : 0xFFFFC98A, sick ? 0xFF6E7C22 : 0xFFC4702B);
		float saturation = Math.min(1, player.getFoodData().getSaturationLevel() / 20F);
		if (saturation > 0) {
			canvas.rect(right, top + 7.4F, Math.max(3, 81 * saturation), 1.6F, 0.8F, 0xFFFFE9A8);
		}
		canvas.icon(Icon.FOOD_FULL, right + 6, top + 4.5F, 8, 0xFFFFFFFF);
		canvas.textCentered(UiFont.SEMIBOLD, 6.5F, String.valueOf(player.getFoodData().getFoodLevel()), right + 11.5F, top + 4.6F, 0xFFFFFFFF);

		int armor = player.getArmorValue();
		if (armor > 0) {
			small(canvas, left, top - 6, armor / 20F, 0xFFF2F6FF, 0xFF8FA3C7);
		}
		if (player.getAirSupply() < player.getMaxAirSupply()) {
			small(canvas, right, top - 6, Math.max(0, (float) player.getAirSupply() / player.getMaxAirSupply()), 0xFFD4F2FF, 0xFF4FB4F5);
		}
		canvas.end();
		return true;
	}

	private static String number(float value) {
		return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.GERMAN, "%.1f", value);
	}

	private static void bar(Canvas canvas, float x, float y, float part, float before, int light, int dark) {
		canvas.shadow(x, y + 1, 81, 9, 4.5F, 5, 0x80000000);
		canvas.rect(x, y, 81, 9, 4.5F, 0xC40A0B12);
		if (before > part) {
			canvas.rect(x, y, Math.max(9, 81 * before), 9, 4.5F, 0xD0FFFFFF);
		}
		if (part > 0) {
			canvas.gradientX(x, y, Math.max(9, 81 * part), 9, 4.5F, dark, light);
			canvas.rect(x + 3, y + 1.2F, Math.max(3, 81 * part - 6), 1.6F, 0.8F, 0x38FFFFFF);
		}
		canvas.outline(x, y, 81, 9, 4.5F, canvas.hairline(), 0x40FFFFFF);
	}

	private static void small(Canvas canvas, float x, float y, float part, int light, int dark) {
		canvas.rect(x, y, 81, 4, 2, 0xB00A0B12);
		if (part > 0) {
			canvas.gradientX(x, y, Math.max(4, 81 * Math.min(1, part)), 4, 2, dark, light);
		}
		canvas.outline(x, y, 81, 4, 2, canvas.hairline(), 0x30FFFFFF);
	}

	/** One half of the list of points at the right edge. */
	public static void scoreboard(GuiGraphics graphics, int left, int top, int right, int bottom, boolean title) {
		Canvas canvas = Skin.begin(graphics);
		float radius = Modules.GUI_THEME.corners() * 0.8F;
		canvas.corners(title ? Canvas.TOP_LEFT | Canvas.TOP_RIGHT : Canvas.BOTTOM_LEFT | Canvas.BOTTOM_RIGHT);
		canvas.rect(left, top, right - left, bottom - top, radius, Colors.fade(ThemeManager.background(), title ? 0.82F : 0.66F));
		if (title) {
			canvas.gradientX(left, top, right - left, bottom - top, radius, Colors.fade(Skin.accent(0), 0.5F), Colors.fade(Skin.accent(1), 0.22F));
		}
		canvas.corners(Canvas.ALL);
		if (title) {
			canvas.gradientX(left, bottom - canvas.hairline(), right - left, canvas.hairline(), 0, Skin.accent(0), Colors.fade(Skin.accent(1), 0.3F));
		}
		canvas.end();
	}
}
