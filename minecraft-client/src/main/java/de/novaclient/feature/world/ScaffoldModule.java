package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ScaffoldModule extends Module implements WorldEffect {
	private final NumberSetting ahead = number("ahead", "Voraus bauen (Blöcke)", 0, 0, 4, 1);
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 1, 1, 4, 1);
	private final BoolSetting tower = bool("tower", "Turm beim Halten der Leertaste", true);
	private final BoolSetting height = bool("height", "Gleiche Höhe halten, auch beim Springen", false);
	private final BoolSetting down = bool("down", "Schleichen baut nach unten", false);
	private final BoolSetting edge = bool("edge", "An Kanten nicht herunterfallen", true);
	private final BoolSetting refill = bool("refill", "Blöcke aus dem Inventar nachfüllen", true);
	private final BoolSetting show = bool("show", "Nächsten Block zeigen", true);
	private final ThemedColor color = themedColor();
	private final List<BlockPos> last = new ArrayList<>();
	private int level;

	public ScaffoldModule() {
		super("scaffold", "Scaffold", Category.WORLD, "Setzt beim Laufen Blöcke unter deine Füße.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		last.clear();
		level = client.player == null ? 0 : Mth.floor(client.player.getY() - 0.5);
	}

	/** Read by the player mixin: stay on the block although you do not sneak. */
	public boolean holdsEdge() {
		return isEnabled() && edge.on() && !(down.on() && Minecraft.getInstance().options.keyShift.isDown());
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		LocalPlayer player = client.player;
		last.clear();
		int y = Mth.floor(player.getY() - 0.5);
		if (!height.on() || player.onGround() || Math.abs(y - level) > 3) {
			level = y;
		}
		boolean climbing = tower.on() && client.options.keyJump.isDown() && player.input.getMoveVector().lengthSquared() == 0;
		int floor = (height.on() && !climbing ? level : y) - (down.on() && client.options.keyShift.isDown() && player.onGround() ? 1 : 0);
		int slot = Hotbar.blocks(client);
		if (slot < 0) {
			int from = refill.on() && Hotbar.canSort(client) ? Hotbar.findAnywhere(client, stack -> stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof FallingBlock)
					&& item.getBlock().defaultBlockState().isCollisionShapeFullBlock(client.level, player.blockPosition())) : -1;
			if (from >= 0) {
				Hotbar.swap(client, from, 8);
			}
			return;
		}
		Vec3 way = player.getDeltaMovement().multiply(1, 0, 1);
		way = way.length() < 0.03 ? Vec3.ZERO : way.normalize();
		int placed = 0;
		for (int step = 0; step <= ahead.asInt() && placed < perTick.asInt(); step++) {
			BlockPos pos = BlockPos.containing(player.getX() + way.x * step, floor + 0.5, player.getZ() + way.z * step);
			if (!client.level.getBlockState(pos).canBeReplaced()) {
				continue;
			}
			placed += place(client, pos, slot) ? 1 : 0;
		}
		if (climbing && placed > 0 && player.getDeltaMovement().y < 0.1) {
			player.jumpFromGround();
		}
	}

	private boolean place(Minecraft client, BlockPos pos, int slot) {
		if (Work.support(client, pos) == null) {
			// Over a corner: first the block that connects both
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos between = pos.relative(direction);
				if (client.level.getBlockState(between).canBeReplaced() && Work.support(client, between) != null) {
					last.add(between);
					return Hotbar.place(client, between, slot);
				}
			}
			return false;
		}
		last.add(pos.immutable());
		return Hotbar.place(client, pos, slot);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on()) {
			for (BlockPos pos : last) {
				canvas.box(new AABB(pos).inflate(0.005), color.argb(), 0.14F, 0.018F);
			}
		}
	}
}
