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

final class ArmorGame extends Game {
	private static final Item[] ITEMS = {Items.NETHERITE_HELMET, Items.DIAMOND_CHESTPLATE, Items.IRON_LEGGINGS, Items.GOLDEN_BOOTS, Items.SHIELD, Items.ELYTRA};

	private final List<Integer> cards = new ArrayList<>();
	private final boolean[] found = new boolean[12];
	private int first = -1;
	private int second = -1;
	private float wait;
	private int tries;
	private float areaWidth;
	private float areaHeight;

	ArmorGame() {
		super("Rüstungs-Memory", "shield", "Finde alle sechs Paare mit möglichst wenig Versuchen.");
		button("Neu mischen", this::shuffle);
		shuffle();
	}

	private void shuffle() {
		cards.clear();
		for (int i = 0; i < 12; i++) {
			cards.add(i / 2);
			found[i] = false;
		}
		Collections.shuffle(cards, RANDOM);
		first = second = -1;
		tries = 0;
		message = "";
	}

	@Override
	void click(float x, float y) {
		int index = (int) (x / (areaWidth / 6)) + 6 * (int) (y / (areaHeight / 2));
		if (index < 0 || index > 11 || found[index] || wait > 0 || index == first) {
			return;
		}
		SoundFx.menu("click");
		if (first < 0) {
			first = index;
			return;
		}
		second = index;
		tries++;
		wait = 0.7F;
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		areaWidth = width;
		areaHeight = height;
		if (wait > 0 && (wait -= AnimationManager.delta()) <= 0) {
			if (cards.get(first).equals(cards.get(second))) {
				found[first] = found[second] = true;
				boolean done = true;
				for (boolean card : found) {
					done &= card;
				}
				if (done) {
					won("Geschafft in " + tries + " Versuchen");
				}
			}
			first = second = -1;
		}
		Canvas canvas = ui.canvas();
		float cell = width / 6;
		float row = height / 2;
		for (int i = 0; i < 12; i++) {
			float left = x + i % 6 * cell + 4;
			float top = y + i / 6 * row + 4;
			boolean open = found[i] || i == first || i == second;
			if (open) {
				canvas.rect(left, top, cell - 8, row - 8, 12, found[i] ? Colors.fade(ThemeManager.SUCCESS, 0.22F) : ThemeManager.SURFACE_HOVER);
			} else {
				canvas.gradientDiagonal(left, top, cell - 8, row - 8, 12, Colors.fade(ThemeManager.accent(0), 0.75F), Colors.fade(ThemeManager.accent(1), 0.75F));
			}
		}
		for (int i = 0; i < 12; i++) {
			if (found[i] || i == first || i == second) {
				float size = Math.min(cell, row) * 0.56F;
				canvas.item(new ItemStack(ITEMS[cards.get(i)]), x + i % 6 * cell + (cell - size) / 2, y + i / 6 * row + (row - size) / 2, size, false);
			}
		}
	}
}
