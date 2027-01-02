package de.novaclient.ui.games;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Two of each are hidden under the cards. */
final class MemoryGame extends Game {
	private static final int COLUMNS = 6;
	private static final int ROWS = 3;
	private static final Item[] ITEMS = {Items.DIAMOND, Items.EMERALD, Items.NETHERITE_INGOT, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.TOTEM_OF_UNDYING, Items.NETHER_STAR, Items.CREEPER_HEAD, Items.CAKE};

	private final int[] cards = new int[COLUMNS * ROWS];
	private final float[] turned = new float[COLUMNS * ROWS];
	private final boolean[] found = new boolean[COLUMNS * ROWS];
	private int first = -1;
	private int second = -1;
	private float look;
	private int tries;
	private float areaWidth;
	private float areaHeight;

	MemoryGame() {
		super("Memory", "layout-grid", "Finde alle neun Paare mit so wenig Versuchen wie möglich.");
		button("Neu mischen", this::mix);
		mix();
	}

	@Override
	String counts() {
		return "Paare";
	}

	private void mix() {
		List<Integer> all = new ArrayList<>();
		for (int i = 0; i < cards.length; i++) {
			all.add(i / 2);
		}
		Collections.shuffle(all, RANDOM);
		for (int i = 0; i < cards.length; i++) {
			cards[i] = all.get(i);
			found[i] = false;
		}
		first = second = -1;
		tries = 0;
		streak = 0;
		message = "";
	}

	private float cell() {
		return Math.min(areaWidth / COLUMNS, areaHeight / ROWS);
	}

	@Override
	void click(float x, float y) {
		float cell = cell();
		int column = (int) Math.floor((x - (areaWidth - cell * COLUMNS) / 2) / cell);
		int row = (int) Math.floor((y - (areaHeight - cell * ROWS) / 2) / cell);
		if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS || second >= 0) {
			return;
		}
		int card = row * COLUMNS + column;
		if (found[card] || card == first) {
			return;
		}
		SoundFx.menu("select");
		if (first < 0) {
			first = card;
			return;
		}
		second = card;
		tries++;
		look = cards[first] == cards[second] ? 0.35F : 0.9F;
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		areaWidth = width;
		areaHeight = height;
		if (second >= 0) {
			look -= AnimationManager.delta();
			if (look <= 0) {
				if (cards[first] == cards[second]) {
					found[first] = found[second] = true;
					streak++;
					SoundFx.menu("on");
					if (streak == cards.length / 2) {
						won("Alle gefunden in " + tries + " Versuchen!");
						streak = cards.length / 2;
					}
				}
				first = second = -1;
			}
		}
		Canvas canvas = ui.canvas();
		float cell = cell();
		float left = x + (width - cell * COLUMNS) / 2;
		float top = y + (height - cell * ROWS) / 2;
		for (int i = 0; i < cards.length; i++) {
			boolean open = found[i] || i == first || i == second;
			turned[i] += ((open ? 1 : 0) - turned[i]) * (1 - (float) Math.exp(-AnimationManager.delta() * 12));
			float cx = left + (i % COLUMNS + 0.5F) * cell;
			float cy = top + (i / COLUMNS + 0.5F) * cell;
			float size = cell - 9;
			boolean over = ui.isOver(cx - size / 2, cy - size / 2, size, size) && !open;
			if (over) {
				ui.hand();
			}
			float wide = Math.max(2, size * Math.abs(turned[i] * 2 - 1));
			float lift = over ? 2 : 0;
			canvas.shadow(cx - wide / 2, cy - size / 2 + 3 - lift, wide, size, 9, 10, 0x90000000);
			if (turned[i] < 0.5F) {
				canvas.gradientDiagonal(cx - wide / 2, cy - size / 2 - lift, wide, size, 9, Colors.mix(ThemeManager.accent(0), 0xFF12131D, over ? 0.35F : 0.55F), Colors.mix(ThemeManager.accent(1), 0xFF12131D, over ? 0.45F : 0.68F));
				canvas.outline(cx - wide / 2, cy - size / 2 - lift, wide, size, 9, canvas.hairline(), Colors.fade(0xFFFFFFFF, over ? 0.5F : 0.18F));
				if (wide > size * 0.6F) {
					canvas.icon("sparkle", cx, cy - lift, size * 0.34F, 0x70FFFFFF);
				}
			} else {
				canvas.rect(cx - wide / 2, cy - size / 2, wide, size, 9, found[i] ? 0xFF16301F : 0xFF1B1C29);
				canvas.outline(cx - wide / 2, cy - size / 2, wide, size, 9, 1.2F, found[i] ? ThemeManager.SUCCESS : ThemeManager.accent(0));
				if (wide > size * 0.6F) {
					canvas.item(new ItemStack(ITEMS[cards[i]]), cx - size * 0.31F, cy - size * 0.31F, size * 0.62F, false);
				}
			}
		}
	}
}
