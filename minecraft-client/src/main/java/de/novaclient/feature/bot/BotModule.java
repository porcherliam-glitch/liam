package de.novaclient.feature.bot;

import java.util.function.Predicate;

import de.novaclient.fx.Marks;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.MultiPlayerGameModeAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Meal;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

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
	private final BoolSetting spare;
	private final BoolSetting home;
	private String status = "";
	private float progress = -1;
	private long startedAt;
	private BlockPos homePlace;
	private String ending;
	private boolean endingGood;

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
		spare = bool("spare", "Anhalten, bevor das Werkzeug kaputtgeht", true);
		home = bool("home", "Am Ende zum Startpunkt zurücklaufen", false);
		home.showIf(this::mayReturn);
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
		progress = -1;
		ending = null;
		startedAt = System.currentTimeMillis();
		homePlace = client.player == null ? null : client.player.blockPosition();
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

	/** How much is done, 0 to 1, or less than 0 if nobody can say. */
	public final float progress() {
		return progress;
	}

	protected final void progress(double share) {
		progress = (float) Mth.clamp(share, 0, 1);
	}

	/** Minutes and seconds since the start. */
	protected final String duration() {
		long seconds = (System.currentTimeMillis() - startedAt) / 1000;
		return String.format("%d:%02d", seconds / 60, seconds % 60);
	}

	/** Jobs that walk away from the start can come back at the end. */
	protected boolean mayReturn() {
		return false;
	}

	/** Takes the running progress of the block that is being mined, 0 to 1. */
	protected static float digging(Minecraft client) {
		return client.gameMode == null ? 0 : Mth.clamp(((MultiPlayerGameModeAccessor) client.gameMode).nova$destroyProgress(), 0, 1);
	}

	/** The block that is being worked on: a frame around it, and a core that grows with the progress. */
	protected final void markWork(WorldCanvas canvas, Minecraft client, BlockPos pos, String text) {
		AABB box = new AABB(pos).inflate(0.01);
		float done = digging(client);
		canvas.throughWalls(true);
		canvas.box(box, argb(), 0.08F, 0);
		Marks.corners(canvas, box, argb(), 0.3F);
		if (done > 0.01F) {
			canvas.box(box.deflate(0.5 * (1 - done)), Colors.mix(argb(), ThemeManager.SUCCESS, done), 0.28F, 0.01F);
		}
		if (text != null) {
			canvas.label(box.getCenter().add(0, 0.72, 0), text, Math.round(canvas.distance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) + " m", argb());
		}
		canvas.throughWalls(false);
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

	/** Ends with a message, after the way home if that is wanted. */
	protected final void finish(String text, boolean good) {
		if (home.on() && mayReturn() && ending == null && homePlace != null && Minecraft.getInstance().player.blockPosition().distSqr(homePlace) > 9) {
			ending = text;
			endingGood = good;
			navigator.stop();
			return;
		}
		end(text, good);
	}

	private void end(String text, boolean good) {
		if (System.currentTimeMillis() - startedAt > 30_000) {
			text += " (nach " + duration() + " min)";
		}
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
			end("Zu wenig Leben, angehalten", false);
			return;
		}
		if (strangers.on()) {
			for (Player other : client.level.players()) {
				if (other != player && other.getId() >= 0 && !Targets.isFriend(other) && other.distanceTo(player) < strangerRange.get()) {
					end(other.getGameProfile().name() + " ist in der Nähe, angehalten", false);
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
		if (ending != null) {
			status = "Läuft zum Startpunkt zurück";
			navigator.rules(PathFinder.Rules.WALK);
			Navigator.State state = navigator.go(client, Goal.near(homePlace, 1.5));
			if (state == Navigator.State.ARRIVED || state == Navigator.State.UNREACHABLE) {
				end(ending, endingGood);
			}
			return;
		}
		ItemStack tool = player.getMainHandItem();
		if (spare.on() && tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() < 5 && client.gameMode.isDestroying()) {
			end(tool.getHoverName().getString() + " ist fast kaputt, angehalten", false);
			return;
		}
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
