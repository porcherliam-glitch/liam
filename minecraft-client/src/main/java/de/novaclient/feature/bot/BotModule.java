package de.novaclient.feature.bot;

import java.util.function.Predicate;

import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Meal;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What all bots have in common: walking, looking, eating, safety and a line of text that tells what they do. */
public abstract class BotModule extends Module implements WorldEffect {
	protected final Navigator navigator = new Navigator();
	private final Meal meal = new Meal();
	private final BoolSetting follow;
	private final NumberSetting turnSpeed;
	private final BoolSetting sprint;
	private final BoolSetting eat;
	private final NumberSetting hunger;
	private final NumberSetting health;
	private final BoolSetting strangers;
	private final NumberSetting strangerRange;
	private final BoolSetting showPath;
	private final ThemedColor color;
	private String status = "";

	protected BotModule(String id, String name, String description) {
		this(id, name, Category.BOTS, description);
	}

	protected BotModule(String id, String name, Category category, String description) {
		super(id, name, category, description);
		settings(this::describe);
		heading("Kamera und Laufen");
		follow = bool("follow", "Kamera schaut in Laufrichtung", true);
		turnSpeed = number("turn_speed", "Kamera-Tempo bei der Arbeit", 45, 10, 100, 5);
		sprint = bool("sprint", "Sprinten", true);
		heading("Sicherheit");
		eat = bool("eat", "Bei Hunger essen", true);
		hunger = number("hunger", "Essen ab Hunger", 14, 2, 19, 1);
		hunger.showIf(eat::on);
		health = number("stop_health", "Stoppen unter Leben (0 = nie)", 6, 0, 19, 1);
		strangers = bool("strangers", "Stoppen, wenn ein Fremder kommt", false);
		strangerRange = number("stranger_range", "Fremde bis (Blöcke)", 32, 8, 96, 4);
		strangerRange.showIf(strangers::on);
		heading("Anzeige");
		showPath = bool("show_path", "Weg und Ziel zeigen", true);
		color = themedColor();
	}

	private static void settings(Runnable describe) {
		describe.run();
	}

	/** The settings of this bot; they come before the common ones. Called while the module is created. */
	protected abstract void describe();

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		navigator.stop();
		status = "Startet";
	}

	@Override
	protected void onDisable(Minecraft client) {
		navigator.stop();
		meal.stop(client);
		status = "";
	}

	/** What the bot is doing, for the display. */
	public final String status() {
		return status;
	}

	/** How the walking goes, for the test. */
	public final String navigation() {
		return navigator.report();
	}

	protected final void status(String text) {
		status = text;
	}

	protected final float turnSpeed() {
		return turnSpeed.asFloat();
	}

	protected final int argb() {
		return color.argb();
	}

	/** Ends with a message. */
	protected final void finish(String text, boolean good) {
		if (good) {
			Toasts.success(name(), text);
		} else {
			Toasts.error(name(), text);
		}
		SoundFx.menu(good ? "on" : "off");
		setEnabled(false);
	}

	@Override
	public final void onTick(Minecraft client) {
		if (client.screen != null && !worksInMenus()) {
			status = "Pause, solange ein Menü offen ist";
			return;
		}
		LocalPlayer player = client.player;
		if (player.isDeadOrDying()) {
			setEnabled(false);
			return;
		}
		if (health.get() > 0 && player.getHealth() <= health.get() && stopsWhenHurt()) {
			finish("Zu wenig Leben, angehalten", false);
			return;
		}
		if (strangers.on()) {
			for (Player other : client.level.players()) {
				if (other != player && other.getId() >= 0 && !Targets.isFriend(other) && other.distanceTo(player) < strangerRange.get()) {
					finish(other.getGameProfile().name() + " ist in der Nähe, angehalten", false);
					return;
				}
			}
		}
		if (eat.on() && mayEat() && meal.tick(client, hunger.asInt())) {
			status = "Isst etwas";
			return;
		}
		navigator.view(follow.on(), Math.max(10, turnSpeed.asFloat() * 0.45F));
		navigator.sprint(sprint.on());
		work(client, player);
	}

	protected boolean worksInMenus() {
		return false;
	}

	protected boolean stopsWhenHurt() {
		return true;
	}

	protected boolean mayEat() {
		return true;
	}

	/** One tick of the real work. */
	protected abstract void work(Minecraft client, LocalPlayer player);

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (showPath.on()) {
			navigator.render(canvas, color.argb());
			mark(canvas, client, partialTick);
		}
	}

	/** Marks what the bot works on. */
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
	}

	/** Items lying around that are worth a few steps. Returns true while collecting. */
	protected final boolean collect(Minecraft client, double range, Predicate<ItemStack> wanted) {
		ItemEntity best = null;
		double distance = range;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ItemEntity item && item.tickCount > 10 && wanted.test(item.getItem()) && item.distanceTo(client.player) < distance) {
				best = item;
				distance = item.distanceTo(client.player);
			}
		}
		if (best == null || client.player.getInventory().getFreeSlot() < 0) {
			return false;
		}
		navigator.rules(PathFinder.Rules.WALK);
		Navigator.State state = navigator.go(client, Goal.near(best.blockPosition(), 1.1));
		if (state == Navigator.State.UNREACHABLE) {
			return false;
		}
		if (state == Navigator.State.ARRIVED) {
			Walker.towards(client, best.position(), 0.2, false);
		}
		status = "Sammelt " + best.getItem().getHoverName().getString() + " auf";
		return true;
	}
}
