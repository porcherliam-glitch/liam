package de.novaclient.feature.player;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Canvas;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Meal;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class AutoEatModule extends Module implements ScreenOverlay {
	private final NumberSetting hunger = number("hunger", "Ab Hunger", 14, 1, 19, 1);
	private final NumberSetting health = number("health", "Früher essen unter Leben", 10, 0, 19, 1);
	private final ModeSetting choice = mode("choice", "Welches Essen", "Macht am meisten satt", "Ohne Verschwendung", "Reihenfolge der Hotbar");
	private final BoolSetting fight = bool("fight", "Nicht im Kampf", false);
	private final BoolSetting still = bool("still", "Nur im Stehen", false);
	private final BoolSetting gauge = bool("gauge", "Fortschritt am Fadenkreuz", true);
	private final BoolSetting empty = bool("empty", "Melden, wenn kein Essen mehr da ist", true);
	private boolean told;
	private final BoolSetting fill = bool("fill", "Essen aus dem Inventar holen", true);
	private int previousSlot = -1;

	public AutoEatModule() {
		super("auto_eat", "AutoEat", Category.PLAYER, "Isst von selbst, wenn du Hunger hast.");
	}

	private double value(Minecraft client, ItemStack stack) {
		double food = Meal.value(stack);
		if (food <= 0) {
			return 0;
		}
		int missing = 20 - client.player.getFoodData().getFoodLevel();
		return switch (choice.index()) {
			case 1 -> 100 - Math.abs(missing - food);
			case 2 -> 1;
			default -> food;
		};
	}

	@Override
	public void onTick(Minecraft client) {
		if (previousSlot >= 0) {
			boolean done = client.player.getFoodData().getFoodLevel() > Math.max(hunger.asInt(), 17) || Meal.value(client.player.getMainHandItem()) == 0;
			if (done || client.screen != null) {
				stop(client);
			} else {
				client.options.keyUse.setDown(true);
				if (!client.player.isUsingItem()) {
					client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
				}
			}
			return;
		}
		int food = client.player.getFoodData().getFoodLevel();
		boolean needed = food <= hunger.asInt() || client.player.getHealth() < health.get() && food < 20;
		if (client.screen != null || client.options.toggleUse().get() || client.player.isUsingItem() || !needed || fight.on() && Combat.target() != null
				|| still.on() && client.player.input.getMoveVector().lengthSquared() > 0) {
			return;
		}
		int slot = de.novaclient.util.Items.bestHotbarSlot(client, stack -> value(client, stack));
		if (slot < 0 && fill.on() && Hotbar.canSort(client)) {
			int from = Hotbar.findAnywhere(client, stack -> Meal.value(stack) > 0);
			if (from >= 0) {
				Hotbar.swap(client, from, 8);
				told = false;
			} else if (empty.on() && !told) {
				told = true;
				Toasts.error(name(), "Du hast kein Essen mehr");
			}
			return;
		}
		if (slot >= 0) {
			previousSlot = client.player.getInventory().getSelectedSlot();
			Hotbar.select(client, slot);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (previousSlot >= 0 && client.player != null) {
			stop(client);
		}
	}

	private void stop(Minecraft client) {
		client.options.keyUse.setDown(false);
		Hotbar.select(client, previousSlot);
		previousSlot = -1;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (gauge.on() && previousSlot >= 0 && client.player.isUsingItem()) {
			float whole = Math.max(1, client.player.getUseItem().getUseDuration(client.player));
			Marks.gauge(canvas, width, height, client.player.getTicksUsingItem() / whole, "utensils", client.player.getUseItem().getHoverName().getString(), 0xFFFFB35A);
		}
	}
}
