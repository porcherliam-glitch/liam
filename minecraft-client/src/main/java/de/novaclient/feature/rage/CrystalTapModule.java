package de.novaclient.feature.rage;

import de.novaclient.feature.combat.AutoCrystalModule;
import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Two or three crystals in the rhythm in which every one of them does full damage. */
public final class CrystalTapModule extends TargetingModule implements WorldEffect {
	private final int count;
	private final ModeSetting trigger = mode("trigger", "Auslösen", "Eigene Taste: einmal", "Von selbst, immer wieder", "Wenn du Rechtsklick hältst");
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3, 6, 0.1);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 5, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 12, 1, 20, 0.5);
	private final BoolSetting obsidian = bool("obsidian", "Obsidian selbst setzen", true);
	private final BoolSetting hit = bool("hit", "Vorher mit dem Schwert hochschlagen", false);
	private final BoolSetting rhythm = bool("rhythm", "Warten, bis er wieder verletzbar ist", true);
	private final NumberSetting pause = number("pause", "Pause nach der Serie (Ticks)", 10, 0, 60, 2);
	private final BoolSetting back = bool("back", "Danach altes Item in die Hand", true);
	private final BoolSetting forecast = bool("forecast", "Schaden voraussagen", true);
	private final ThemedColor color = themedColor();
	private double expected;
	private LivingEntity target;
	private BlockPos base;
	private int exploded;
	private int built;
	private int wait;
	private int before = -1;
	private int age;
	private int series;
	private boolean struck;

	/** @param count how many crystals one after the other */
	public CrystalTapModule(int count) {
		super(count == 2 ? "d_tap" : "triple_tap", count == 2 ? "Auto D-Tap" : "Auto Triple Tap", Category.RAGE,
				count == 2 ? "Zwei Kristalle direkt hintereinander, genau im Takt (Double Tap)." : "Drei Kristalle direkt hintereinander, genau im Takt.");
		this.count = count;
	}

	/** Finished series, for the test. */
	public int series() {
		return series;
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		series = 0;
		reset();
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		reset();
	}

	private void reset() {
		target = null;
		base = null;
		exploded = 0;
		expected = 0;
		built = 0;
		wait = 0;
		age = 0;
		struck = false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || --wait > 0) {
			return;
		}
		if (trigger.index() == 2 && !client.options.keyUse.isDown()) {
			reset();
			return;
		}
		if (target == null) {
			target = pick(client, range.get() + 3, true);
			if (target == null) {
				if (trigger.index() == 0) {
					end("Kein Gegner in Reichweite");
				}
				return;
			}
			before = client.player.getInventory().getSelectedSlot();
		}
		age++;
		if (!target.isAlive() || target.isRemoved() || age > 120) {
			finish(client);
			return;
		}
		Combat.fight(target);
		if (hit.on() && !struck) {
			struck = true;
			int sword = Hotbar.find(client, stack -> stack.is(ItemTags.SWORDS));
			if (sword >= 0 && Targets.reachDistance(client.player, target) < 3.5) {
				Hotbar.select(client, sword);
				look(client, target.getBoundingBox().getCenter());
				client.player.connection.send(new ServerboundPlayerCommandPacket(client.player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
				Targets.attack(client, target);
				return;
			}
		}
		if (blowUp(client)) {
			if (++exploded >= count) {
				series++;
				finish(client);
			}
			return;
		}
		place(client);
	}

	private void end(String why) {
		Toasts.error(name(), why);
		setEnabled(false);
	}

	private void finish(Minecraft client) {
		if (back.on() && before >= 0) {
			Hotbar.select(client, before);
		}
		reset();
		wait = pause.asInt();
		if (trigger.index() == 0) {
			setEnabled(false);
		}
	}

	private void look(Minecraft client, Vec3 place) {
		float[] rotation = Aim.angles(client.player.getEyePosition(), place);
		Rotations.send(client.player, rotation[0], rotation[1]);
	}

	private boolean isWorthIt(Minecraft client, Vec3 center) {
		double self = Explosions.damage(client.player, center, Explosions.CRYSTAL);
		return Explosions.damage(target, center, Explosions.CRYSTAL) >= minDamage.get() && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5;
	}

	/** Sets off a crystal, but only when the opponent can be hurt again. */
	private boolean blowUp(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal crystal && crystal.isAlive() && Targets.reachDistance(client.player, crystal) <= range.get() && isWorthIt(client, crystal.position())) {
				if (rhythm.on() && exploded > 0 && target.hurtTime > 0) {
					// Ready and waiting: this is what makes it a double tap.
					return false;
				}
				look(client, crystal.getBoundingBox().getCenter());
				client.gameMode.attack(client.player, crystal);
				client.player.swing(InteractionHand.MAIN_HAND);
				crystal.discard();
				return true;
			}
		}
		return false;
	}

	/** @param ready only places where a crystal can stand right now */
	private BlockPos find(Minecraft client, boolean ready, int block) {
		BlockPos best = null;
		double bestDamage = 0;
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(3, 1, 3))) {
			if (client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()) {
				continue;
			}
			boolean possible = ready ? AutoCrystalModule.canPlace(client, pos)
					: client.level.getBlockState(pos).canBeReplaced() && client.level.isEmptyBlock(pos.above()) && Work.support(client, pos) != null
							&& client.level.getEntities(null, new AABB(pos).expandTowards(0, 2, 0)).stream().noneMatch(Entity::isAlive);
			Vec3 place = Vec3.atBottomCenterOf(pos.above());
			if (!possible || !isWorthIt(client, place)) {
				continue;
			}
			double damage = Explosions.damage(target, place, Explosions.CRYSTAL);
			if (damage > bestDamage) {
				bestDamage = damage;
				best = pos.immutable();
			}
		}
		return best;
	}

	private void place(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal crystal && crystal.isAlive() && crystal.distanceTo(target) < 5 && isWorthIt(client, crystal.position())) {
				return; // One is already standing there.
			}
		}
		int crystals = Hotbar.find(client, stack -> stack.is(Items.END_CRYSTAL));
		if (crystals < 0) {
			end("Keine Endkristalle in der Hotbar");
			return;
		}
		// Obsidian that is already there comes first; every new one would only protect the opponent.
		BlockPos best = find(client, true, -1);
		int block = obsidian.on() ? Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN)) : -1;
		boolean needsObsidian = best == null && block >= 0 && built < 2;
		if (needsObsidian) {
			best = find(client, false, block);
		}
		if (best == null) {
			return;
		}
		base = best;
		if (needsObsidian) {
			look(client, Vec3.atCenterOf(best));
			if (Hotbar.place(client, best, block)) {
				built++;
				wait = 2;
			}
			return;
		}
		look(client, Vec3.atCenterOf(best).add(0, 0.5, 0));
		expected = Explosions.damage(target, Vec3.atBottomCenterOf(best.above()), Explosions.CRYSTAL);
		Hotbar.select(client, crystals);
		Hotbar.useOn(client, best, Direction.UP, crystals);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (base != null) {
			AABB box = new AABB(base).inflate(0.004);
			canvas.box(box, color.argb(), 0.14F, 0);
			Marks.corners(canvas, box, color.argb(), 0.3F);
			canvas.ground(Shape.ARC, base.getX() + 0.5, base.getY() + 1.03, base.getZ() + 0.5, 0.62F, AnimationManager.time() * 3, color.argb(), 1, 0.88F, 0.07F, 0.35F);
		}
		if (forecast.on() && target != null && target.isAlive() && expected > 0) {
			Vec3 at = target.getPosition(partialTick);
			double whole = expected * (count - exploded);
			boolean deadly = whole >= target.getHealth() + target.getAbsorptionAmount();
			canvas.throughWalls(true);
			canvas.label(at.add(0, target.getBbHeight() + 0.5, 0), (exploded + 1) + ". von " + count + " Kristallen", Math.round(whole) + " Schaden" + (deadly ? "  ·  tötet" : ""), deadly ? ThemeManager.SUCCESS : color.argb());
			canvas.throughWalls(false);
		}
	}
}
