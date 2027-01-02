package de.novaclient.feature.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ScaffoldModule extends Module implements WorldEffect, ScreenOverlay {
	private final NumberSetting ahead = number("ahead", "Voraus bauen (Blöcke)", 0, 0, 4, 1);
	private final NumberSetting perTick = number("per_tick", "Blöcke pro Tick", 1, 1, 4, 1);
	private final BoolSetting tower = bool("tower", "Turm beim Halten der Leertaste", true);
	private final BoolSetting height = bool("height", "Gleiche Höhe halten, auch beim Springen", false);
	private final BoolSetting down = bool("down", "Schleichen baut nach unten", false);
	private final BoolSetting edge = bool("edge", "An Kanten nicht herunterfallen", true);
	private final BoolSetting refill = bool("refill", "Blöcke aus dem Inventar nachfüllen", true);
	private final ModeSetting choose = mode("choose", "Welcher Block", "Der erste in der Leiste", "Von dem du am meisten hast");
	private final BoolSetting show = bool("show", "Nächsten Block zeigen", true);
	private final BoolSetting counter = bool("counter", "Anzahl der Blöcke am Fadenkreuz", true);
	private final ThemedColor color = themedColor();
	private record Glow(BlockPos pos, float start) {
	}

	private final Deque<Glow> glows = new ArrayDeque<>();
	private final List<BlockPos> last = new ArrayList<>();
	private int level;

	public ScaffoldModule() {
		super("scaffold", "Scaffold", Category.WORLD, "Setzt beim Laufen Blöcke unter deine Füße, zeigt die Anzahl und lässt jeden neuen Block kurz aufleuchten.");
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
		int slot = slot(client);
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

	private static boolean fits(Minecraft client, ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof FallingBlock) && item.getBlock().defaultBlockState().isCollisionShapeFullBlock(client.level, client.player.blockPosition());
	}

	private int slot(Minecraft client) {
		int first = Hotbar.blocks(client);
		if (choose.index() == 0 || first < 0) {
			return first;
		}
		int best = first;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = client.player.getInventory().getItem(i);
			if (fits(client, stack) && stack.getCount() > client.player.getInventory().getItem(best).getCount()) {
				best = i;
			}
		}
		return best;
	}

	private boolean place(Minecraft client, BlockPos pos, int slot) {
		if (Work.support(client, pos) == null) {
			// Over a corner: first the block that connects both
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos between = pos.relative(direction);
				if (client.level.getBlockState(between).canBeReplaced() && Work.support(client, between) != null) {
					last.add(between);
					return light(between, Hotbar.place(client, between, slot));
				}
			}
			return false;
		}
		last.add(pos.immutable());
		return light(pos, Hotbar.place(client, pos, slot));
	}

	private boolean light(BlockPos pos, boolean placed) {
		if (placed) {
			glows.add(new Glow(pos.immutable(), AnimationManager.time()));
			if (glows.size() > 30) {
				glows.removeFirst();
			}
		}
		return placed;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		if (!counter.on()) {
			return;
		}
		int count = 0;
		ItemStack shown = ItemStack.EMPTY;
		for (int i = 0; i < 36; i++) {
			ItemStack stack = client.player.getInventory().getItem(i);
			if (fits(client, stack)) {
				count += stack.getCount();
				shown = shown.isEmpty() ? stack : shown;
			}
		}
		String text = String.valueOf(count);
		float wide = UiFont.SEMIBOLD.width(text, 10) + 30;
		float x = width / 2 - wide / 2;
		float y = height / 2 + 16;
		int tint = count < 16 ? ThemeManager.ERROR : count < 64 ? ThemeManager.WARNING : color.argb();
		canvas.rect(x, y, wide, 18, 6, 0xC00B0C14);
		canvas.outline(x, y, wide, 18, 6, canvas.hairline(), Colors.fade(tint, 0.8F));
		if (!shown.isEmpty()) {
			canvas.item(shown, x + 4, y + 2, 14, false);
		}
		canvas.textCentered(UiFont.SEMIBOLD, 10, text, x + 22, y + 9, tint);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float now = AnimationManager.time();
		glows.removeIf(glow -> now - glow.start > 0.6F);
		for (Glow glow : glows) {
			float t = (now - glow.start) / 0.6F;
			canvas.box(new AABB(glow.pos).inflate(0.006 + 0.05 * t), Colors.fade(color.argb(), 1 - t), 0.30F * (1 - t), 0.02F);
		}
		if (show.on()) {
			for (BlockPos pos : last) {
				canvas.box(new AABB(pos).inflate(0.005), color.argb(), 0.14F, 0.018F);
			}
		}
	}
}
