package de.novaclient.feature.player;

import de.novaclient.feature.world.XRayModule;
import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.MultiPlayerGameModeAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import de.novaclient.util.Miner;
import de.novaclient.util.Rotations;
import de.novaclient.util.Tools;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Mines everything around you. */
public final class NukerModule extends Module implements WorldEffect {
	private final boolean beds;
	private final ModeSetting filter;
	private final NumberSetting range = number("range", "Umkreis", 4, 1, 5, 0.5);
	private final ModeSetting form = mode("form", "Form", "Kugel", "Würfel", "Zwei Blöcke hoch (Gang)", "Nur unter dir");
	private final BoolSetting count = bool("count", "Anzahl und Ring anzeigen", true);
	private int broke;
	private final BoolSetting keepFloor = bool("keep_floor", "Boden unter dir stehen lassen", true);
	private final ModeSetting order = mode("order", "Reihenfolge", "Nächste zuerst", "Von oben nach unten", "Am Fadenkreuz zuerst");
	private final BoolSetting tool = bool("tool", "Bestes Werkzeug nehmen", true);
	private final BoolSetting turn = bool("turn", "Für den Server hinschauen", true);
	private final BoolSetting instant = bool("instant", "Weiche Blöcke mehrere auf einmal", true);
	private final NumberSetting most = number("most", "Höchstens auf einmal", 4, 1, 12, 1);
	private final ThemedColor color = themedColor();
	private Block wanted;
	private BlockPos current;

	/** @param beds only beds, for Bedwars */
	public NukerModule(boolean beds) {
		super(beds ? "bed_breaker" : "nuker", beds ? "Bedwars Breaker" : "Nuker", Category.PLAYER,
				beds ? "Baut Betten in deiner Nähe durch Blöcke hindurch ab und zeigt den Fortschritt." : "Baut alle Blöcke um dich herum ab: Kugel, Würfel, Gang oder nur unter dir.");
		form.showIf(() -> !beds);
		this.beds = beds;
		most.showIf(instant::on);
		filter = beds ? null : mode("filter", "Was", "Nur die Sorte vor dir", "Alles", "Nur Erze");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		wanted = null;
		current = null;
		broke = 0;
	}

	private boolean fits(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (beds) {
			return state.getBlock() instanceof BedBlock;
		}
		if (state.isAir() || state.getDestroySpeed(client.level, pos) < 0 || !state.getFluidState().isEmpty() && state.canBeReplaced()
				|| keepFloor.on() && form.index() != 3 && pos.getY() < client.player.getBlockY()) {
			return false;
		}
		return switch (filter.index()) {
			case 0 -> state.is(wanted);
			case 1 -> true;
			default -> XRayModule.isOre(state);
		};
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (!beds && filter.index() == 0) {
			if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && client.options.keyAttack.isDown()) {
				wanted = client.level.getBlockState(hit.getBlockPos()).getBlock();
			}
			if (wanted == null) {
				return;
			}
		}
		if (current == null || !fits(client, current) || client.player.getEyePosition().distanceTo(Vec3.atCenterOf(current)) > range.get() + 0.5) {
			current = nearest(client);
		}
		if (current == null) {
			return;
		}
		BlockState state = client.level.getBlockState(current);
		if (tool.on()) {
			Tools.take(client, state);
		}
		if (turn.on()) {
			float[] rotation = Aim.angles(client.player.getEyePosition(), Vec3.atCenterOf(current));
			Rotations.look(rotation[0], rotation[1]);
		}
		// Grass, leaves and the like break at once: several in one tick
		int broken = 0;
		while (instant.on() && current != null && broken < most.asInt() && client.level.getBlockState(current).getDestroyProgress(client.player, client.level, current) >= 1) {
			client.gameMode.startDestroyBlock(current, Direction.UP);
			client.player.swing(InteractionHand.MAIN_HAND);
			broken++;
			broke++;
			current = nearest(client);
		}
		if (broken == 0) {
			Miner.dig(client, current);
		}
	}

	private BlockPos nearest(Minecraft client) {
		Vec3 eyes = client.player.getEyePosition();
		BlockPos center = BlockPos.containing(eyes);
		int radius = (int) Math.ceil(range.get());
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			double distance = eyes.distanceTo(Vec3.atCenterOf(pos));
			if (!beds && form.index() == 2 && (pos.getY() < client.player.getBlockY() || pos.getY() > client.player.getBlockY() + 1) || !beds && form.index() == 3 && pos.getY() >= client.player.getBlockY()) {
				continue;
			}
			double reach = form.index() == 1 && !beds ? Math.max(Math.max(Math.abs(pos.getX() + 0.5 - eyes.x), Math.abs(pos.getY() + 0.5 - eyes.y)), Math.abs(pos.getZ() + 0.5 - eyes.z)) : distance;
			if (reach > range.get() || distance > 5.4 || !fits(client, pos)) {
				continue;
			}
			double value = switch (order.index()) {
				case 1 -> distance * 0.1 - pos.getY() * 10;
				case 2 -> Aim.angleTo(client.player, Vec3.atCenterOf(pos));
				default -> distance;
			};
			if (value < bestDistance) {
				best = pos.immutable();
				bestDistance = value;
			}
		}
		return best;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (current != null) {
			AABB box = new AABB(current).inflate(0.01);
			float done = client.gameMode == null ? 0 : ((MultiPlayerGameModeAccessor) client.gameMode).nova$destroyProgress();
			canvas.throughWalls(true);
			canvas.box(box, color.argb(), 0.10F, 0);
			Marks.corners(canvas, box, color.argb(), 0.3F);
			// A second box inside that grows with the progress
			double left = 0.5 * (1 - Mth.clamp(done, 0, 1));
			canvas.box(box.deflate(left), Colors.mix(ThemeManager.ERROR, ThemeManager.SUCCESS, Mth.clamp(done, 0, 1)), 0.25F, 0.012F);
			if (beds) {
				canvas.label(box.getCenter().add(0, 0.65, 0), "Bett", Math.round(done * 100) + " %", color.argb());
			}
			canvas.throughWalls(false);
		}
		if (count.on() && !beds && broke > 0) {
			Vec3 feet = client.player.getPosition(partialTick);
			canvas.ground(Shape.ARC, feet.x, feet.y + 0.04, feet.z, range.asFloat(), AnimationManager.time(), Colors.fade(color.argb(), 0.7F), 1, 0.95F, 0.012F, 0.25F);
		}
	}
}
