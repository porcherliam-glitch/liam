package de.novaclient.feature.combat;

import java.util.Locale;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Explosions;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places end crystals next to an opponent and blows them up. */
public final class AutoCrystalModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 3, 6, 0.1);
	private final NumberSetting targetRange = number("target_range", "Gegner suchen bis", 9, 4, 12, 0.5);
	private final NumberSetting minDamage = number("min_damage", "Mindest-Schaden", 5, 1, 20, 0.5);
	private final NumberSetting maxSelf = number("max_self", "Höchster Schaden an dir", 12, 1, 20, 0.5);
	private final NumberSetting placeDelay = number("place_delay", "Pause beim Setzen (Ticks)", 1, 0, 10, 1);
	private final NumberSetting breakDelay = number("break_delay", "Pause beim Zerstören (Ticks)", 1, 0, 10, 1);
	private final NumberSetting finish = number("finish", "Gegner unter Leben: auch kleiner Schaden", 6, 0, 20, 1);
	private final NumberSetting perTick = number("per_tick", "Kristalle pro Tick", 1, 1, 6, 1);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 2, 0, 8, 0.5);
	private final BoolSetting rhythm = bool("rhythm", "Im Takt zünden: erst, wenn er wieder verwundbar ist", false);
	private final BoolSetting obsidian = bool("obsidian", "Obsidian selbst setzen", false);
	private final BoolSetting turn = bool("turn", "Für den Server hinschauen", true);
	private final BoolSetting eating = bool("eating", "Pause beim Essen", true);
	private final BoolSetting swap = bool("swap", "Kristall in der Hand behalten", false);
	private final BoolSetting numbers = bool("numbers", "Schaden am Kristall anzeigen", true);
	private final BoolSetting show = bool("show", "Nächsten Platz zeigen", true);
	private final ThemedColor color = themedColor();
	private BlockPos last;
	private int shown;
	private int placeWait;
	private int breakWait;
	private int obsidianWait;
	private int sinceBlow = 100;
	private double hurts;

	public AutoCrystalModule() {
		super("auto_crystal", "AutoCrystal", Category.COMBAT, "Setzt Endkristalle neben Gegner und sprengt sie.");
	}

	@Override
	public void onTick(Minecraft client) {
		placeWait--;
		shown--;
		breakWait--;
		obsidianWait--;
		sinceBlow++;
		if (client.screen != null || eating.on() && client.player.isUsingItem()) {
			return;
		}
		LivingEntity target = pick(client, targetRange.get(), true);
		if (target == null) {
			return;
		}
		if (breakWait <= 0 && blowUp(client, target)) {
			breakWait = breakDelay.asInt();
			if (perTick.asInt() == 1) {
				return;
			}
		}
		if (placeWait <= 0) {
			boolean placed = false;
			for (int i = 0; i < perTick.asInt() && place(client, target); i++) {
				placed = true;
			}
			if (placed) {
				placeWait = placeDelay.asInt();
			}
		}
	}

	/** Where the opponent will stand when the crystal goes off. */
	private double hurt(LivingEntity target, Vec3 center) {
		Vec3 way = Targets.movement(target).scale(predict.get());
		return Explosions.damage(target, target.getBoundingBox().move(way.x, 0, way.z), center, Explosions.CRYSTAL);
	}

	private boolean isWorthIt(Minecraft client, LivingEntity target, Vec3 center) {
		double self = Explosions.damage(client.player, center, Explosions.CRYSTAL);
		return hurt(target, center) >= (target.getHealth() + target.getAbsorptionAmount() <= finish.get() ? Math.min(1.5, minDamage.get()) : minDamage.get()) && self <= maxSelf.get() && self < client.player.getHealth() + client.player.getAbsorptionAmount() - 0.5;
	}

	private boolean blowUp(Minecraft client, LivingEntity target) {
		int blown = 0;
		if (rhythm.on() && sinceBlow < 10 && target.hurtTime > 1) {
			return false;
		}
		if (client.player.hasEffect(MobEffects.WEAKNESS) && !client.player.getMainHandItem().has(DataComponents.WEAPON)) {
			// A weak bare hand cannot break a crystal.
			int sword = Hotbar.find(client, stack -> stack.has(DataComponents.WEAPON));
			if (sword >= 0) {
				Hotbar.select(client, sword);
				return true;
			}
		}
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof EndCrystal crystal && crystal.isAlive() && Targets.reachDistance(client.player, crystal) <= range.get()
					&& isWorthIt(client, target, crystal.position())) {
				look(client, crystal.getBoundingBox().getCenter());
				client.gameMode.attack(client.player, crystal);
				client.player.swing(InteractionHand.MAIN_HAND);
				sinceBlow = 0;
				if (++blown >= perTick.asInt()) {
					return true;
				}
			}
		}
		return blown > 0;
	}

	private boolean place(Minecraft client, LivingEntity target) {
		boolean offhand = client.player.getOffhandItem().is(Items.END_CRYSTAL);
		int slot = Hotbar.find(client, stack -> stack.is(Items.END_CRYSTAL));
		if (!offhand && slot < 0) {
			return false;
		}
		BlockPos best = null;
		double bestDamage = 0;
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 2, 4))) {
			if (pos.equals(last) && shown == 12 || !canPlace(client, pos) || client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()) {
				continue;
			}
			Vec3 crystal = Vec3.atBottomCenterOf(pos.above());
			double damage = hurt(target, crystal);
			if (damage > bestDamage && isWorthIt(client, target, crystal)) {
				best = pos.immutable();
				bestDamage = damage;
			}
		}
		if (best == null) {
			if (!obsidian.on() || obsidianWait > 0 || !placeObsidian(client, target)) {
				return false;
			}
			obsidianWait = 12;
			return true;
		}
		last = best;
		hurts = bestDamage;
		shown = 12;
		look(client, Vec3.atCenterOf(best).add(0, 0.5, 0));
		if (swap.on() && !offhand) {
			Hotbar.select(client, slot);
		}
		if (offhand) {
			Vec3 point = Vec3.atCenterOf(best).add(0, 0.5, 0);
			client.gameMode.useItemOn(client.player, InteractionHand.OFF_HAND, new BlockHitResult(point, Direction.UP, best, false));
			client.player.swing(InteractionHand.OFF_HAND);
		} else {
			Hotbar.useOn(client, best, Direction.UP, slot);
		}
		return true;
	}

	private void look(Minecraft client, Vec3 place) {
		if (turn.on()) {
			float[] rotation = Aim.angles(client.player.getEyePosition(), place);
			Rotations.send(client.player, rotation[0], rotation[1]);
		}
	}

	/** The free place next to the opponent where a crystal would hurt most. */
	private boolean placeObsidian(Minecraft client, LivingEntity target) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN));
		if (slot < 0) {
			return false;
		}
		BlockPos best = null;
		double bestDamage = 0;
		BlockPos center = target.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 0, 2))) {
			if (!client.level.getBlockState(pos).canBeReplaced() || !client.level.isEmptyBlock(pos.above()) || client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()
					|| !client.level.getEntities(null, new AABB(pos).expandTowards(0, 2, 0)).stream().noneMatch(Entity::isAlive) || Work.support(client, pos) == null) {
				continue;
			}
			Vec3 crystal = Vec3.atBottomCenterOf(pos.above());
			double damage = Explosions.damage(target, crystal, Explosions.CRYSTAL);
			if (damage > bestDamage && isWorthIt(client, target, crystal)) {
				best = pos.immutable();
				bestDamage = damage;
			}
		}
		if (best == null) {
			return false;
		}
		look(client, Work.support(client, best).getLocation());
		return Hotbar.place(client, best, slot);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && last != null && shown > 0) {
			float fade = Math.min(1, (shown - partialTick) / 8);
			canvas.box(new AABB(last).inflate(0.004), Colors.fade(color.argb(), fade), 0.16F * fade, 0.02F);
			if (numbers.on() && shown > 3) {
				canvas.throughWalls(true);
				canvas.label(Vec3.atCenterOf(last).add(0, 1.15, 0), String.format(Locale.GERMAN, "%.1f", hurts), null, color.argb());
			}
		}
	}

	/** Crystals stand on obsidian or bedrock and need two free blocks. */
	public static boolean canPlace(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) {
			return false;
		}
		BlockPos above = pos.above();
		return client.level.isEmptyBlock(above) && client.level.getEntities(null, new AABB(above).expandTowards(0, 1, 0)).stream().noneMatch(Entity::isAlive);
	}
}
