package de.novaclient.feature.combat;

import java.util.Locale;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Places respawn anchors next to an opponent, charges them and sets them off. Not in the Nether. */
public final class AutoAnchorModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3, 5, 0.1);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 5, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 12, 1, 20, 0.5);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 3, 0, 10, 0.5);
	private final BoolSetting show = bool("show", "Platz und Schaden zeigen", true);
	private final ThemedColor color = themedColor();
	private BlockPos last;
	private double hurts;
	private int shown;
	private int wait;

	public AutoAnchorModule() {
		super("auto_anchor", "AutoAnchor", Category.COMBAT, "Setzt Seelenanker neben Gegner, lädt und zündet sie.");
	}

	@Override
	public void onTick(Minecraft client) {
		shown--;
		if (--wait > 0 || client.screen != null || client.player.isUsingItem() || client.level.dimension() == Level.NETHER) {
			return;
		}
		LivingEntity target = pick(client, range.get() + 3, true);
		int glowstone = Hotbar.find(client, stack -> stack.is(Items.GLOWSTONE));
		if (target == null || glowstone < 0) {
			return;
		}
		BlockPos center = target.blockPosition();
		BlockPos best = null;
		double bestDamage = minDamage.get();
		Vec3 way = Targets.movement(target).scale(predict.get());
		AABB soon = target.getBoundingBox().move(way.x, 0, way.z);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
			Vec3 middle = Vec3.atCenterOf(pos);
			BlockState state = client.level.getBlockState(pos);
			boolean anchor = state.is(Blocks.RESPAWN_ANCHOR);
			if (client.player.getEyePosition().distanceTo(middle) > range.get() || !anchor && (!state.canBeReplaced() || !isFree(client, pos))) {
				continue;
			}
			// An anchor that already stands there comes first.
			double real = Explosions.damage(target, soon, middle, Explosions.ANCHOR);
			double damage = real >= minDamage.get() && anchor ? real + 100 : real;
			double self = Explosions.damage(client.player, middle, Explosions.ANCHOR);
			if (damage > bestDamage && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5) {
				best = pos.immutable();
				bestDamage = damage;
				hurts = real;
			}
		}
		if (best == null) {
			return;
		}
		wait = delay.asInt() + 1;
		last = best;
		shown = 14;
		BlockState state = client.level.getBlockState(best);
		if (!state.is(Blocks.RESPAWN_ANCHOR)) {
			Hotbar.place(client, best, Hotbar.find(client, stack -> stack.is(Items.RESPAWN_ANCHOR)));
		} else if (state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
			Hotbar.useOn(client, best, Direction.UP, glowstone);
		} else {
			int other = Hotbar.find(client, stack -> !stack.is(Items.GLOWSTONE) && !(stack.getItem() instanceof BlockItem));
			Hotbar.useOn(client, best, Direction.UP, other >= 0 ? other : client.player.getInventory().getSelectedSlot());
		}
	}

	private static boolean isFree(Minecraft client, BlockPos pos) {
		return client.level.getEntities(null, new AABB(pos)).stream().noneMatch(Entity::isAlive);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!show.on() || last == null || shown <= 0) {
			return;
		}
		float fade = Math.min(1, (shown - partialTick) / 8);
		canvas.box(new AABB(last).inflate(0.006), Colors.fade(color.argb(), fade), 0.18F * fade, 0.02F);
		if (shown > 4) {
			canvas.throughWalls(true);
			canvas.label(Vec3.atCenterOf(last).add(0, 1, 0), String.format(Locale.GERMAN, "%.1f", hurts), null, color.argb());
		}
	}
}
