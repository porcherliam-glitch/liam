package de.novaclient.feature.rage;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Beds explode in the Nether and the End. */
public final class BedAuraModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 5, 3, 6, 0.1);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 6, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 10, 1, 20, 0.5);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 2, 0, 20, 1);
	private final NumberSetting health = number("health", "Nur ab so viel Leben", 6, 1, 20, 1);
	private final BoolSetting show = bool("show", "Bett und Schaden zeigen", true);
	private final ThemedColor color = themedColor();
	private AABB shownBed;
	private double shownDamage;
	private float shownAt = -100;
	private int wait;
	/** The bed in the way would make its own explosion look harmless, so remember that it was worth it. */
	private BlockPos placed;

	public BedAuraModule() {
		super("bed_aura", "Bed Aura", Category.RAGE, "Setzt Betten neben Gegner und zündet sie. Geht nur im Nether und im End.");
	}

	private boolean isWorthIt(Minecraft client, LivingEntity target, Vec3 center) {
		double self = Explosions.damage(client.player, center, Explosions.ANCHOR);
		return Explosions.damage(target, center, Explosions.ANCHOR) >= minDamage.get() && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (--wait > 0 || client.screen != null || client.level.dimension() == Level.OVERWORLD || player.getHealth() + player.getAbsorptionAmount() < health.get()) {
			return;
		}
		LivingEntity target = pick(client, range.get() + 2, true);
		if (target == null) {
			return;
		}
		BlockPos center = target.blockPosition();
		// A bed that already stands there
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 2, 3))) {
			if (client.level.getBlockState(pos).getBlock() instanceof BedBlock && player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= range.get() && (pos.equals(placed) || isWorthIt(client, target, Vec3.atCenterOf(pos)))) {
				placed = null;
				client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false));
				player.swing(InteractionHand.MAIN_HAND);
				wait = delay.asInt();
				return;
			}
		}
		int bed = Hotbar.find(client, stack -> stack.is(ItemTags.BEDS));
		if (bed < 0) {
			return;
		}
		BlockPos bestFoot = null;
		Direction bestWay = null;
		double bestDamage = 0;
		for (BlockPos foot : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
			if (!client.level.getBlockState(foot).canBeReplaced() || client.level.getBlockState(foot.below()).canBeReplaced() || player.getEyePosition().distanceTo(Vec3.atCenterOf(foot)) > range.get()) {
				continue;
			}
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos head = foot.relative(direction);
				if (!client.level.getBlockState(head).canBeReplaced() || !isWorthIt(client, target, Vec3.atCenterOf(head))) {
					continue;
				}
				double damage = Explosions.damage(target, Vec3.atCenterOf(head), Explosions.ANCHOR);
				if (damage > bestDamage) {
					bestDamage = damage;
					bestFoot = foot.immutable();
					bestWay = direction;
				}
			}
		}
		if (bestFoot == null) {
			return;
		}
		shownBed = new AABB(bestFoot).minmax(new AABB(bestFoot.relative(bestWay))).contract(0, 0.44, 0);
		shownDamage = bestDamage;
		shownAt = AnimationManager.time();
		// A bed points to where you look.
		Rotations.send(player, bestWay.toYRot(), 70);
		BlockPos foot = bestFoot;
		placed = foot.relative(bestWay);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(foot.below()).add(0, 0.5, 0), Direction.UP, foot.below(), false);
		float yaw = player.getYRot();
		player.setYRot(bestWay.toYRot());
		Hotbar.with(client, bed, () -> client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit));
		player.setYRot(yaw);
		player.swing(InteractionHand.MAIN_HAND);
		wait = 1;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float age = (AnimationManager.time() - shownAt) / 1.0F;
		if (!show.on() || shownBed == null || age >= 1) {
			return;
		}
		int tint = Colors.fade(color.argb(), 1 - age);
		canvas.box(shownBed.inflate(0.01 + 0.25 * age), tint, 0.25F * (1 - age), 0);
		Marks.corners(canvas, shownBed.inflate(0.01 + 0.25 * age), tint, 0.3F);
		Vec3 middle = shownBed.getCenter();
		canvas.throughWalls(true);
		canvas.label(middle.add(0, 0.8 + age * 0.4, 0), Math.round(shownDamage) + " Schaden", null, color.argb());
		canvas.throughWalls(false);
	}
}
