package de.novaclient.feature.bot;

import de.novaclient.feature.combat.AimPoint;
import de.novaclient.feature.combat.AutoCrystalModule;
import de.novaclient.feature.movement.Circling;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Meal;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import de.novaclient.util.Work;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Fights by itself. Every style of fighting is a module of its own with the same brain and different weapons. */
public final class PvpBotModule extends BotModule {
	public enum Style {
		SWORD("sword_pvp", "Sword PvP", "Kämpft mit Schwert und Axt: umkreisen, kritische Treffer, Schild brechen, goldene Äpfel."),
		CRYSTAL("crystal_pvp", "Crystal PvP", "Setzt Obsidian und Endkristalle neben den Gegner und sprengt sie, schützt dich dabei."),
		MACE("mace_pvp", "Mace PvP", "Springt mit Windkugeln hoch und schlägt von oben mit dem Streitkolben zu."),
		UHC("uhc_pvp", "UHC PvP", "Schießt aus der Ferne mit dem Bogen, nutzt die Angel und kämpft nah mit Schwert und Axt."),
		SMP("smp_pvp", "SMP PvP", "Totem, Schild, Axt und Enderperlen: kämpft vorsichtig und jagt Gegner hinterher.");

		private final String id;
		private final String title;
		private final String description;

		Style(String id, String title, String description) {
			this.id = id;
			this.title = title;
			this.description = description;
		}
	}

	private static Style creating;

	private final Style style;
	private BoolSetting players;
	private BoolSetting monsters;
	private BoolSetting animals;
	private ModeSetting priority;
	private NumberSetting range;
	private ModeSetting point;
	private NumberSetting aimSpeed;
	private NumberSetting distance;
	private NumberSetting reach;
	private ModeSetting moving;
	private BoolSetting criticals;
	private NumberSetting reaction;
	private BoolSetting axe;
	private BoolSetting shield;
	private BoolSetting apples;
	private NumberSetting appleHealth;
	private BoolSetting totem;
	private BoolSetting pearls;
	private BoolSetting bow;
	private BoolSetting rod;
	private NumberSetting minDamage;
	private NumberSetting maxSelf;
	private NumberSetting crystalDelay;
	private BoolSetting obsidian;
	private NumberSetting windPause;
	private BoolSetting digs;
	private final Meal meal = new Meal();
	private LivingEntity target;
	private int direction = 1;
	private int changed;
	private int wait;
	private int windWait;
	private int noHit;
	private int charged;
	private boolean launched;
	private int pearlWait;
	private int rodWait;
	private int shieldTicks;
	private int drawing;
	private int aimed;
	private int kills;
	private BlockPos base;

	public PvpBotModule(Style style) {
		super(remember(style).id, style.title, style.description);
		this.style = style;
	}

	/** The settings are made before the fields of this class are filled. */
	private static Style remember(Style style) {
		creating = style;
		return style;
	}

	@Override
	protected void describe() {
		Style kind = creating;
		heading("Gegner");
		players = bool("players", "Spieler", true);
		monsters = bool("monsters", "Monster", true);
		animals = bool("animals", "Tiere", false);
		priority = mode("priority", "Wer zuerst", "Nächster", "Wenig Leben", "Am Fadenkreuz");
		range = number("range", "Gegner suchen bis", 32, 6, 64, 2);
		digs = bool("digs", "Auf dem Weg graben und bauen", false);
		heading("Kampf");
		aimSpeed = number("aim_speed", "Kamera-Tempo beim Zielen", 55, 10, 100, 5);
		point = mode("point", "Zielen auf", "Nächster Punkt", "Körper", "Kopf");
		reach = number("reach", "Zuschlagen ab Entfernung", 3, 2, 4, 0.1);
		distance = number("distance", "Abstand halten", kind == Style.CRYSTAL ? 4 : kind == Style.MACE ? 2 : 2.5, 1, 7, 0.1);
		moving = kind == Style.CRYSTAL || kind == Style.MACE ? mode("moving", "Bewegung", "Umkreisen", "Rein und raus", "Vor und zurück", "Stehen bleiben")
				: mode("moving", "Bewegung", "Rein und raus", "Umkreisen", "Vor und zurück", "Stehen bleiben");
		reaction = number("reaction", "Reaktionszeit (Ticks)", 1, 0, 10, 1);
		criticals = bool("criticals", "Kritische Treffer im Sprung", kind != Style.CRYSTAL);
		axe = bool("axe", "Schild mit der Axt brechen", true);
		if (kind != Style.CRYSTAL) {
			shield = bool("shield", "Eigenen Schild benutzen", kind != Style.SWORD);
		}
		if (kind == Style.CRYSTAL) {
			obsidian = bool("obsidian", "Obsidian selbst setzen", true);
			minDamage = number("min_damage", "Kristall: Mindest-Schaden", 5, 1, 20, 0.5);
			maxSelf = number("max_self", "Kristall: höchster Schaden an dir", 10, 1, 20, 0.5);
			crystalDelay = number("crystal_delay", "Kristall: Pause (Ticks)", 1, 0, 10, 1);
		}
		if (kind == Style.MACE) {
			windPause = number("wind_pause", "Pause zwischen Sprüngen (Ticks)", 25, 10, 100, 5);
		}
		if (kind == Style.UHC) {
			bow = bool("bow", "Bogen aus der Ferne", true);
			rod = bool("rod", "Angel zum Heranziehen", true);
		}
		if (kind == Style.SMP || kind == Style.CRYSTAL || kind == Style.MACE) {
			totem = bool("totem", "Totem in die zweite Hand", true);
			pearls = bool("pearls", "Gegner mit Enderperlen folgen", kind == Style.SMP);
		}
		heading("Heilen");
		apples = bool("apples", "Goldene Äpfel essen", true);
		appleHealth = number("apple_health", "Äpfel ab Leben", kind == Style.CRYSTAL ? 12 : 9, 2, 19, 1);
		appleHealth.showIf(apples::on);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		target = null;
		base = null;
		launched = false;
		kills = 0;
		drawing = 0;
		wait = 0;
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		meal.stop(client);
		if (client.options != null && (drawing > 0 || shieldTicks > 0)) {
			client.options.keyUse.setDown(false);
		}
		drawing = 0;
		shieldTicks = 0;
		target = null;
	}

	/** For the test. */
	public int kills() {
		return kills;
	}

	@Override
	protected boolean stopsWhenHurt() {
		// Running away in the middle of a fight would be worse.
		return target == null;
	}

	@Override
	protected boolean mayEat() {
		return target == null && !meal.isEating();
	}

	private boolean isEnemy(Entity entity) {
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}

	private LivingEntity choose(Minecraft client) {
		if (target != null && target.isAlive() && !target.isRemoved() && target.distanceTo(client.player) < range.get() + 6 && isEnemy(target)) {
			return target;
		}
		if (target != null && target.isDeadOrDying()) {
			kills++;
		}
		LivingEntity best = null;
		double bestValue = Double.MAX_VALUE;
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !isEnemy(entity) || entity.distanceTo(client.player) > range.get()) {
				continue;
			}
			double value = switch (priority.index()) {
				case 1 -> living.getHealth();
				case 2 -> Aim.angleTo(client.player, living.getBoundingBox().getCenter());
				default -> living.distanceTo(client.player);
			};
			// Somebody behind a wall is far away in truth.
			value += client.player.hasLineOfSight(living) ? 0 : 12;
			if (value < bestValue) {
				bestValue = value;
				best = living;
			}
		}
		navigator.stop();
		return best;
	}

	// ------------------------------------------------------------------ one tick

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		wait--;
		windWait--;
		pearlWait--;
		rodWait--;
		changed++;
		target = choose(client);
		if (totem != null && totem.on()) {
			holdTotem(client);
		}
		if (target == null) {
			releaseUse(client);
			aimed = 0;
			status(kills == 0 ? "Sucht einen Gegner" : "Sucht den nächsten Gegner (" + kills + " besiegt)");
			return;
		}
		Combat.fight(target);
		if (heal(client, player)) {
			return;
		}
		double away = Targets.trueReach(player, target);
		boolean visible = player.hasLineOfSight(target);
		String name = target.getName().getString();
		double close = Math.max(reach.get(), distance.get()) + (style == Style.CRYSTAL ? 2 : 1.6);
		if (style == Style.UHC && visible && away > 6 && away < 40 && shoot(client, player, away)) {
			status("Schießt auf " + name);
			return;
		}
		if (away > close || !visible && away > 1.8) {
			aimed = 0;
			if (pearls != null && pearls.on() && away > 16 && pearlWait <= 0 && visible && throwPearl(client, player)) {
				status("Wirft eine Enderperle zu " + name);
				return;
			}
			status("Läuft zu " + name + " (" + Math.round(away) + " m)");
			releaseUse(client);
			if (visible && away < 9) {
				aim(client);
			}
			navigator.rules(digs.on() ? PathFinder.Rules.WORK : PathFinder.Rules.WALK);
			if (navigator.go(client, Goal.near(target.blockPosition(), Math.max(1.5, distance.get()))) == Navigator.State.UNREACHABLE) {
				status("Kommt nicht zu " + name);
				target = null;
			}
			return;
		}
		aim(client);
		if (++noHit > 50 && !launched) {
			// Something is in the way: around it instead of in circles
			navigator.rules(digs.on() ? PathFinder.Rules.WORK : PathFinder.Rules.WALK);
			navigator.view(false, 20);
			navigator.go(client, Goal.near(target.blockPosition(), 1.5));
			noHit = noHit > 110 ? 0 : noHit;
		} else {
			navigator.stop();
			move(client, player, away);
		}
		status("Kämpft gegen " + name + " (" + Math.round(target.getHealth()) + " Leben)");
		boolean busy = switch (style) {
			case CRYSTAL -> crystals(client, player);
			case MACE -> smash(client, player, away);
			case UHC -> away > 4 && pull(client, player);
			default -> false;
		};
		if (!busy) {
			strike(client, player, away);
		}
	}

	private void aim(Minecraft client) {
		Aim.at(Aim.FIGHT, AimPoint.of(target, new int[] {2, 0, 1}[point.index()], 0), aimSpeed.asFloat());
	}

	private boolean isAimed(Minecraft client, float degrees) {
		return client.hitResult instanceof EntityHitResult hit && hit.getEntity() == target || Aim.angleTo(client.player, AimPoint.of(target, 2, 0).at(1)) < degrees;
	}

	private void move(Minecraft client, LocalPlayer player, double away) {
		if (moving.is("Stehen bleiben") && away <= distance.get() + 0.6) {
			return;
		}
		if (moving.is("Rein und raus")) {
			space(client, player, away);
			return;
		}
		if (player.horizontalCollision && changed > 6 || changed > 45 && player.getRandom().nextInt(25) == 0) {
			direction = -direction;
			changed = 0;
		}
		Vec3 way;
		if (moving.is("Vor und zurück") || moving.is("Stehen bleiben")) {
			Vec3 to = target.position().subtract(player.position()).multiply(1, 0, 1);
			double missing = away - distance.get();
			way = Math.abs(missing) < 0.25 || to.length() < 0.1 ? Vec3.ZERO : to.normalize().scale(Math.signum(missing));
		} else {
			way = Circling.way(player.position(), target.position(), distance.get() + target.getBbWidth() / 2, direction);
		}
		if (player.onGround() && !Circling.isSafe(client.level, player.position(), way)) {
			direction = -direction;
			changed = 0;
			way = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
			if (!Circling.isSafe(client.level, player.position(), way)) {
				return;
			}
		}
		boolean loaded = player.getAttackStrengthScale(0) > 0.55F;
		boolean hop = player.onGround() && (player.horizontalCollision || criticals.on() && loaded && away < reach.get() + 0.6 && !player.isInWater()) || player.isInWater();
		// Sprinting hits are never critical.
		Walker.move(way, hop, false, away > reach.get() + 0.8 && !criticals.on());
	}

	/** Ticks until the weapon is fully charged. */
	private static float charging(LocalPlayer player) {
		return Math.max(0, 1 - player.getAttackStrengthScale(0)) * player.getCurrentItemAttackStrengthDelay();
	}

	/** How good players fight: out of reach while the weapon charges, in with a sprint exactly when it is ready. */
	private void space(Minecraft client, LocalPlayer player, double away) {
		if (player.horizontalCollision && changed > 6 || changed > 14 && player.getRandom().nextInt(16) == 0) {
			direction = -direction;
			changed = 0;
		}
		Vec3 to = target.position().subtract(player.position()).multiply(1, 0, 1);
		to = to.length() < 0.1 ? new Vec3(1, 0, 0) : to.normalize();
		// Blocks per tick by which the opponent comes closer
		double coming = -((target.getX() - target.xo) * to.x + (target.getZ() - target.zo) * to.z);
		double gap = away - reach.get();
		double arrive = gap <= 0 ? 0 : gap / Math.max(0.12, 0.26 + coming);
		boolean in = charging(player) <= arrive + 1;
		Vec3 side = new Vec3(-to.z * direction, 0, to.x * direction);
		Vec3 way = (in ? to.add(side.scale(gap > 1.2 ? 0.15 : 0.45)) : side.scale(0.65).subtract(to)).normalize();
		if (player.onGround() && !Circling.isSafe(client.level, player.position(), way)) {
			direction = -direction;
			changed = 0;
			way = to;
			if (!Circling.isSafe(client.level, player.position(), way)) {
				return;
			}
		}
		Walker.move(way, player.onGround() && player.horizontalCollision || player.isInWater(), false, in);
	}

	/** A hit with sword or axe. */
	private void strike(Minecraft client, LocalPlayer player, double away) {
		boolean blocking = target instanceof Player other && other.isBlocking();
		takeWeapon(client, blocking && axe.on());
		if (shield != null && shield.on()) {
			defend(client, player, away);
		}
		// Aiming starts before the opponent is in reach, like the eyes of a player.
		aimed = away <= reach.get() + 2 && isAimed(client, 12) ? aimed + 1 : 0;
		if (aimed <= reaction.asInt() || away > reach.get() || wait > 0 || player.getAttackStrengthScale(0.5F) < (blocking ? 0.2F : 0.95F)) {
			charged = aimed == 0 ? charged : 0;
			return;
		}
		charged++;
		boolean inAir = !player.onGround() && !player.isInWater() && !player.onClimbable();
		if (target instanceof Player) {
			// Against players every tick counts: critical if you fall anyway, otherwise with a sprint for more knockback.
			boolean falling = inAir && player.getDeltaMovement().y < -0.03 && player.fallDistance > 0;
			if (criticals.on() && inAir && !falling && player.hurtTime == 0 && charged < 5) {
				return;
			}
			releaseUse(client);
			noHit = 0;
			charged = 0;
			sprint(player, !(criticals.on() && falling));
			Targets.attack(client, target);
			return;
		}
		// A critical hit is worth a short wait, but not a long one.
		if (criticals.on() && !blocking && charged < 14 && (inAir ? player.getDeltaMovement().y > -0.03 : !player.isInWater() && !player.horizontalCollision && hasRoomAbove(client, player))) {
			// Wait until you fall.
			return;
		}
		releaseUse(client);
		player.setSprinting(false);
		noHit = 0;
		charged = 0;
		Targets.attack(client, target);
	}

	/** The server must know it before the hit arrives. */
	private static void sprint(LocalPlayer player, boolean on) {
		player.connection.send(new ServerboundPlayerCommandPacket(player, on ? ServerboundPlayerCommandPacket.Action.START_SPRINTING : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
		player.setSprinting(on);
	}

	private static boolean hasRoomAbove(Minecraft client, LocalPlayer player) {
		return client.level.noCollision(player, player.getBoundingBox().expandTowards(0, 0.9, 0));
	}

	private static void takeWeapon(Minecraft client, boolean axeFirst) {
		int slot = axeFirst ? Hotbar.find(client, stack -> stack.is(ItemTags.AXES)) : -1;
		if (slot < 0) {
			slot = de.novaclient.util.Items.bestHotbarSlot(client, stack -> stack.is(ItemTags.SWORDS) ? 100 + damage(stack) : stack.is(ItemTags.AXES) ? 50 + damage(stack)
					: stack.is(Items.MACE) || stack.is(Items.TRIDENT) ? 20 : 0);
		}
		if (slot >= 0 && client.player.getInventory().getSelectedSlot() != slot) {
			Hotbar.select(client, slot);
		}
	}

	/** Better materials do more damage; counted over the durability, which grows with them. */
	private static double damage(ItemStack stack) {
		return Math.min(40, stack.getMaxDamage() / 60.0);
	}

	// ------------------------------------------------------------------ shield, healing, totem

	private void defend(Minecraft client, LocalPlayer player, double away) {
		boolean has = player.getOffhandItem().is(Items.SHIELD);
		// A shield makes slow. It only pays if the opponent is already here and the weapon still needs a while.
		boolean up = shieldTicks > 0;
		boolean danger = has && away < (up ? 4.5 : 3.7) && charging(player) > (up ? 1.5F : 6) && !player.getCooldowns().isOnCooldown(player.getOffhandItem());
		if (danger) {
			shieldTicks = 2;
		}
		if (shieldTicks > 0) {
			client.options.keyUse.setDown(--shieldTicks > 0);
		}
	}

	private void releaseUse(Minecraft client) {
		if (shieldTicks > 0 || drawing > 0) {
			client.options.keyUse.setDown(false);
			shieldTicks = 0;
			drawing = 0;
		}
	}

	private boolean heal(Minecraft client, LocalPlayer player) {
		boolean needed = apples.on() && player.getHealth() <= appleHealth.get() && !player.hasEffect(MobEffects.REGENERATION);
		// Eating next to the opponent only helps him: wait for the moment after a hit, unless it is urgent.
		if (needed && !meal.isEating() && target instanceof Player && Targets.reachDistance(player, target) < 4 && player.getHealth() > appleHealth.get() * 0.55) {
			needed = false;
		}
		if (!meal.isEating() && needed) {
			releaseUse(client);
		}
		if (!meal.eat(client, stack -> stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE), needed)) {
			return false;
		}
		status("Isst einen goldenen Apfel");
		aim(client);
		// Away from the opponent, but not into a hole
		Vec3 way = player.position().subtract(target.position()).multiply(1, 0, 1);
		way = way.length() < 0.1 ? Vec3.ZERO : way.normalize();
		if (player.distanceTo(target) < 8 && Circling.isSafe(client.level, player.position(), way)) {
			Walker.move(way, player.onGround() && player.horizontalCollision || player.isInWater(), false, false);
		}
		return true;
	}

	private static void holdTotem(Minecraft client) {
		if (client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || !Hotbar.canSort(client)) {
			return;
		}
		int from = Hotbar.findAnywhere(client, stack -> stack.is(Items.TOTEM_OF_UNDYING));
		if (from >= 0) {
			Hotbar.click(client, Hotbar.menuSlot(from), Inventory.SLOT_OFFHAND, ClickType.SWAP);
		}
	}

	// ------------------------------------------------------------------ pearls, bow and rod

	private boolean throwPearl(Minecraft client, LocalPlayer player) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.ENDER_PEARL));
		if (slot < 0 || player.getCooldowns().isOnCooldown(player.getInventory().getItem(slot))) {
			return false;
		}
		float[] rotation = Rotations.toThrow(player, target.position().add(target.getDeltaMovement().multiply(8, 0, 8)), 1.5, 0.03);
		if (rotation == null) {
			return false;
		}
		Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
		pearlWait = 60;
		return true;
	}

	private boolean shoot(Minecraft client, LocalPlayer player, double away) {
		int slot = bow.on() ? Hotbar.find(client, stack -> stack.getItem() instanceof BowItem) : -1;
		boolean arrows = Hotbar.findAnywhere(client, stack -> stack.is(ItemTags.ARROWS)) >= 0;
		if (slot < 0 || !arrows) {
			return false;
		}
		Hotbar.select(client, slot);
		LivingEntity enemy = target;
		Aim.at(Aim.FIGHT, partialTick -> {
			// Ahead of a moving opponent and higher for far shots
			Vec3 at = enemy.getPosition(partialTick);
			double flight = player.getEyePosition(partialTick).distanceTo(at) / 2.9;
			return at.add(enemy.getDeltaMovement().multiply(flight, 0, flight)).add(0, enemy.getBbHeight() * 0.65 + 0.025 * flight * flight, 0);
		}, aimSpeed.asFloat());
		client.options.keyUse.setDown(true);
		drawing++;
		if (!player.isUsingItem() && drawing < 3) {
			client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
		}
		if (player.getTicksUsingItem() >= 20 && Aim.error() < 2.5F) {
			client.options.keyUse.setDown(false);
			client.gameMode.releaseUsingItem(player);
			drawing = 0;
		}
		Vec3 way = Circling.way(player.position(), target.position(), Math.max(10, away), direction);
		if (Circling.isSafe(client.level, player.position(), way)) {
			Walker.move(way, player.onGround() && player.horizontalCollision, false, false);
		} else {
			direction = -direction;
		}
		return true;
	}

	private boolean pull(Minecraft client, LocalPlayer player) {
		int slot = rod.on() && rodWait <= 0 ? Hotbar.find(client, stack -> stack.is(Items.FISHING_ROD)) : -1;
		if (slot < 0 || !isAimed(client, 8)) {
			return false;
		}
		Hotbar.select(client, slot);
		client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
		player.swing(InteractionHand.MAIN_HAND);
		rodWait = 30;
		return true;
	}

	// ------------------------------------------------------------------ crystals

	private boolean crystals(Minecraft client, LocalPlayer player) {
		int crystal = Hotbar.find(client, stack -> stack.is(Items.END_CRYSTAL));
		boolean offhand = player.getOffhandItem().is(Items.END_CRYSTAL);
		if (crystal < 0 && !offhand) {
			return false;
		}
		// First blow up what already stands well.
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal && entity.isAlive() && Targets.reachDistance(player, entity) < 4.5 && isWorthIt(client, entity.position())) {
				if (wait > 0) {
					return true;
				}
				float[] rotation = Aim.angles(player.getEyePosition(), entity.getBoundingBox().getCenter());
				Rotations.send(player, rotation[0], rotation[1]);
				client.gameMode.attack(player, entity);
				player.swing(InteractionHand.MAIN_HAND);
				wait = crystalDelay.asInt();
				noHit = 0;
				status("Sprengt einen Kristall");
				return true;
			}
		}
		if (wait > 0) {
			return true;
		}
		BlockPos best = null;
		double bestDamage = minDamage.get();
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 2, 4))) {
			if (!AutoCrystalModule.canPlace(client, pos) || player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > 4.5) {
				continue;
			}
			Vec3 place = Vec3.atBottomCenterOf(pos.above());
			double damage = Explosions.damage(target, place, Explosions.CRYSTAL);
			if (damage > bestDamage && isWorthIt(client, place)) {
				bestDamage = damage;
				best = pos.immutable();
			}
		}
		if (best != null) {
			if (!offhand) {
				Hotbar.select(client, crystal);
			}
			Vec3 point = Vec3.atCenterOf(best).add(0, 0.5, 0);
			float[] rotation = Aim.angles(player.getEyePosition(), point);
			Rotations.send(player, rotation[0], rotation[1]);
			InteractionHand hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			client.gameMode.useItemOn(player, hand, new BlockHitResult(point, Direction.UP, best, false));
			player.swing(hand);
			wait = crystalDelay.asInt();
			base = best;
			status("Setzt einen Kristall");
			return true;
		}
		return obsidian.on() && placeObsidian(client, player);
	}

	/** Looks for the best free place for obsidian next to the opponent. */
	private boolean placeObsidian(Minecraft client, LocalPlayer player) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN));
		if (slot < 0) {
			return false;
		}
		BlockPos best = null;
		double bestDamage = minDamage.get();
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 0, 2))) {
			if (!client.level.getBlockState(pos).canBeReplaced() || !client.level.isEmptyBlock(pos.above()) || player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > 4.3
					|| !client.level.getEntities(null, new AABB(pos).expandTowards(0, 2, 0)).stream().noneMatch(Entity::isAlive) || Work.support(client, pos) == null) {
				continue;
			}
			Vec3 place = Vec3.atBottomCenterOf(pos.above());
			double damage = Explosions.damage(target, place, Explosions.CRYSTAL);
			if (damage > bestDamage && isWorthIt(client, place)) {
				bestDamage = damage;
				best = pos.immutable();
			}
		}
		if (best == null) {
			return false;
		}
		BlockHitResult hit = Work.support(client, best);
		float[] rotation = Aim.angles(player.getEyePosition(), hit.getLocation());
		Rotations.send(player, rotation[0], rotation[1]);
		Hotbar.select(client, slot);
		client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
		player.swing(InteractionHand.MAIN_HAND);
		wait = Math.max(1, crystalDelay.asInt());
		status("Setzt Obsidian");
		return true;
	}

	private boolean isWorthIt(Minecraft client, Vec3 center) {
		double self = Explosions.damage(client.player, center, Explosions.CRYSTAL);
		return Explosions.damage(target, center, Explosions.CRYSTAL) >= minDamage.get() && self <= maxSelf.get()
				&& self < client.player.getHealth() + client.player.getAbsorptionAmount() - 1;
	}

	// ------------------------------------------------------------------ mace

	private boolean smash(Minecraft client, LocalPlayer player, double away) {
		int mace = Hotbar.find(client, stack -> stack.is(Items.MACE));
		if (mace < 0) {
			return false;
		}
		if (player.onGround() || player.isInWater()) {
			launched = launched && windPause.asInt() - windWait < 4;
			if (launched) {
				return true;
			}
		}
		if (launched || !player.onGround() && player.fallDistance > 1.5) {
			Hotbar.select(client, mace);
			// Steer onto the opponent and hit as late as possible: the deeper the fall, the harder the hit.
			Vec3 way = target.position().add(target.getDeltaMovement().multiply(4, 0, 4)).subtract(player.position().add(player.getDeltaMovement().multiply(3, 0, 3))).multiply(1, 0, 1);
			Walker.move(way.length() < 0.1 ? Vec3.ZERO : way.normalize().scale(Math.min(1, way.length() * 2)), false, false, false);
			boolean falling = player.getDeltaMovement().y < 0 && player.fallDistance > 1.5;
			double above = player.getY() - target.getY();
			if (falling && away <= reach.get() && (above < 2.2 || above + player.getDeltaMovement().y * 2 < 0.6)) {
				float[] rotation = Aim.angles(player.getEyePosition(), target.getBoundingBox().getCenter());
				Rotations.send(player, rotation[0], rotation[1]);
				Targets.attack(client, target);
				noHit = 0;
				launched = false;
				status("Schlägt von oben zu");
			}
			return true;
		}
		int charge = windWait <= 0 && player.onGround() ? Hotbar.find(client, stack -> stack.is(Items.WIND_CHARGE)) : -1;
		if (charge >= 0 && away < 4.5 && client.level.noCollision(player, player.getBoundingBox().expandTowards(0, 4.5, 0))) {
			player.jumpFromGround();
			Hotbar.useLooking(client, charge, player.getYRot(), 90);
			// In the hand from the start, so that it is charged when you come down
			Hotbar.select(client, mace);
			windWait = windPause.asInt();
			launched = true;
			status("Springt mit einer Windkugel");
			return true;
		}
		return false;
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (target == null) {
			return;
		}
		Vec3 at = target.getPosition(partialTick);
		canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, target.getBbWidth() + 0.5F, 0, argb(), 1, 0.85F, 0.05F, 0);
		if (base != null && style == Style.CRYSTAL) {
			canvas.box(new AABB(base).inflate(0.005), Colors.fade(argb(), 0.8F), 0.12F, 0.016F);
		}
	}
}
