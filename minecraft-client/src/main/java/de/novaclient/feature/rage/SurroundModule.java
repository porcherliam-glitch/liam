package de.novaclient.feature.rage;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Walker;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Obsidian around your feet protects against crystals. */
public final class SurroundModule extends Module implements WorldEffect {
	private final ModeSetting mode = mode("mode", "Was", "Füße", "Füße und Kopf", "Ganz einmauern");
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 4, 1, 8, 1);
	private final BoolSetting center = bool("center", "Erst zur Mitte des Blocks", true);
	private final BoolSetting jump = bool("jump", "Aus, sobald du springst", true);
	private final BoolSetting once = bool("once", "Nach dem Bauen ausschalten", false);
	private final BoolSetting any = bool("any", "Ohne Obsidian andere Blöcke", false);
	private final BoolSetting crystals = bool("crystals", "Kristalle im Weg sprengen", true);
	private final ThemedColor color = themedColor();
	private final List<BlockPos> missing = new ArrayList<>();
	private double height;

	public SurroundModule() {
		super("surround", "Surround", Category.RAGE, "Baut sofort Obsidian um dich: Schutz vor Endkristallen.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		height = client.player == null ? 0 : client.player.getY();
	}

	private static List<BlockPos> places(BlockPos feet, int mode) {
		List<BlockPos> places = new ArrayList<>();
		places.add(feet.below());
		for (int up = 0; up <= (mode == 0 ? 0 : 1); up++) {
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				places.add(feet.relative(direction).above(up));
			}
		}
		if (mode == 2) {
			places.add(feet.above(2).north());
			places.add(feet.above(2));
		}
		return places;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		missing.clear();
		if (jump.on() && player.getY() > height + 0.6) {
			setEnabled(false);
			return;
		}
		if (!player.onGround()) {
			return;
		}
		height = player.getY();
		BlockPos feet = player.blockPosition();
		Vec3 middle = Vec3.atBottomCenterOf(feet);
		if (center.on() && Math.max(Math.abs(player.getX() - middle.x), Math.abs(player.getZ() - middle.z)) > 0.19) {
			// Otherwise you stand in the way of your own walls.
			Vec3 way = middle.subtract(player.position()).multiply(1, 0, 1);
			player.setDeltaMovement(way.scale(Math.min(1, 0.28 / Math.max(0.01, way.length()))));
			Walker.move(Vec3.ZERO, false, false, false);
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN) || stack.is(Items.NETHERITE_BLOCK) || stack.is(Items.ENDER_CHEST));
		slot = slot < 0 && any.on() ? Hotbar.blocks(client) : slot;
		if (slot < 0) {
			Toasts.error(name(), "Kein Obsidian in der Hotbar");
			setEnabled(false);
			return;
		}
		int placed = 0;
		for (BlockPos pos : places(feet, mode.index())) {
			if (!client.level.getBlockState(pos).canBeReplaced()) {
				continue;
			}
			missing.add(pos);
			if (placed >= perTick.asInt()) {
				continue;
			}
			if (crystals.on()) {
				for (Entity entity : client.level.getEntities(player, new AABB(pos), EndCrystal.class::isInstance)) {
					client.gameMode.attack(player, entity);
				}
			}
			if (Work.support(client, pos) == null) {
				// Nothing to hold on to: the block below first
				placed += Hotbar.place(client, pos.below(), slot) ? 1 : 0;
			}
			placed += Hotbar.place(client, pos, slot) ? 1 : 0;
		}
		if (missing.isEmpty() && once.on()) {
			setEnabled(false);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (BlockPos pos : missing) {
			canvas.box(new AABB(pos).inflate(0.002), color.argb(), 0.14F, 0.018F);
		}
	}
}
