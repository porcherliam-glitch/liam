package de.novaclient.feature.rage;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.feature.render.HoleEspModule;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Closes safe holes next to opponents before they can jump in. */
public final class HoleFillerModule extends TargetingModule implements WorldEffect {
	private final NumberSetting range = number("range", "Reichweite", 4.5, 2, 5, 0.5);
	private final NumberSetting near = number("near", "Höchstens so weit vom Gegner", 4, 1, 10, 0.5);
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 2, 1, 6, 1);
	private final BoolSetting own = bool("own", "Löcher neben dir freilassen", true);
	private final BoolSetting hurry = bool("hurry", "Nur wenn er auf das Loch zuläuft", false);
	private final BoolSetting webs = bool("webs", "Mit Spinnweben statt Obsidian", false);
	private final ThemedColor color = themedColor();
	private final Map<BlockPos, Integer> filled = new HashMap<>();

	public HoleFillerModule() {
		super("hole_filler", "Hole Filler", Category.RAGE, "Füllt sichere Löcher neben Gegnern mit Obsidian.");
	}

	@Override
	public void onTick(Minecraft client) {
		filled.replaceAll((pos, age) -> age + 1);
		filled.values().removeIf(age -> age > 14);
		LivingEntity target = client.screen == null ? pick(client, 12, true) : null;
		int slot = Hotbar.find(client, stack -> webs.on() ? stack.is(Items.COBWEB) : stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN));
		if (target == null || slot < 0) {
			return;
		}
		int placed = 0;
		BlockPos center = target.blockPosition();
		int size = (int) Math.ceil(near.get());
		Vec3 running = Targets.movement(target).multiply(1, 0, 1);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-size, -3, -size), center.offset(size, 2, size))) {
			if (placed >= perTick.asInt()) {
				return;
			}
			if (client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get() || HoleEspModule.isHole(client.level, pos) == null
					|| own.on() && client.player.position().distanceTo(Vec3.atBottomCenterOf(pos)) < 1.6 || client.player.getBoundingBox().intersects(new AABB(pos))
					|| target.getBoundingBox().intersects(new AABB(pos))
					|| hurry.on() && (running.length() < 0.05 || running.normalize().dot(Vec3.atBottomCenterOf(pos).subtract(target.position()).multiply(1, 0, 1).normalize()) < 0.6)) {
				continue;
			}
			if (Hotbar.place(client, pos.immutable(), slot)) {
				filled.put(pos.immutable(), 0);
				placed++;
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		filled.forEach((pos, age) -> {
			float fade = 1 - (age + partialTick) / 15;
			AABB box = new AABB(pos).inflate(0.004 + 0.05 * (1 - fade));
			canvas.box(box, Colors.fade(color.argb(), fade), 0.3F * fade, 0);
			Marks.corners(canvas, box, Colors.fade(color.argb(), fade), 0.3F);
			canvas.ground(Shape.SHOCKWAVE, pos.getX() + 0.5, pos.getY() + 1.02, pos.getZ() + 0.5, 1.5F, 0, Colors.fade(color.argb(), fade), 1, 0.9F * (1 - fade), 0, 0);
		});
	}
}
