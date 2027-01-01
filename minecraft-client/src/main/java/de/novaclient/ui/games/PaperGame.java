package de.novaclient.ui.games;

import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class PaperGame extends Game {
	private static final String[] NAMES = {"Schere", "Stein", "Papier"};
	private static final Item[] ITEMS = {Items.SHEARS, Items.COBBLESTONE, Items.PAPER};

	private int mine = -1;
	private int other = -1;

	PaperGame() {
		super("Schere, Stein, Papier", "Gegen den Computer. Er weiß vorher nicht, was du nimmst.");
		for (int i = 0; i < 3; i++) {
			int choice = i;
			button(NAMES[i], () -> play(choice));
		}
	}

	private void play(int choice) {
		mine = choice;
		other = RANDOM.nextInt(3);
		if (mine == other) {
			message = "Unentschieden";
			messageAge = 0;
		} else if ((mine - other + 3) % 3 == 1) {
			won("Gewonnen!");
		} else {
			lost("Verloren");
		}
	}

	@Override
	void draw(UiContext ui, float x, float y, float width, float height) {
		Canvas canvas = ui.canvas();
		for (int side = 0; side < 2; side++) {
			float left = x + width / 2 + (side == 0 ? -130 : 30);
			canvas.rect(left, y + height / 2 - 50, 100, 100, 18, ThemeManager.SURFACE);
			canvas.outline(left, y + height / 2 - 50, 100, 100, 18, canvas.hairline() * 2, side == 0 ? ThemeManager.accent(0) : ThemeManager.LINE_STRONG);
			canvas.textMiddle(UiFont.MEDIUM, 11, side == 0 ? "Du" : "Computer", left + 50, y + height / 2 + 64, ThemeManager.MUTED);
		}
		for (int side = 0; side < 2; side++) {
			int choice = side == 0 ? mine : other;
			if (choice >= 0) {
				canvas.item(new ItemStack(ITEMS[choice]), x + width / 2 + (side == 0 ? -130 : 30) + 22, y + height / 2 - 28, 56, false);
			}
		}
	}
}
