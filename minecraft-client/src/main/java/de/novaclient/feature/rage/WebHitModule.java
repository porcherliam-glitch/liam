package de.novaclient.feature.rage;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cobwebs, grass and flowers no longer catch your hits. */
public final class WebHitModule extends Module implements WorldEffect {
	private final BoolSetting webs = bool("webs", "Spinnweben", true);
	private final BoolSetting plants = bool("plants", "Gras, Blumen und Felder", true);
	private final BoolSetting more = bool("more", "Fackeln, Schienen, Schilder und Knöpfe", false);
	private final BoolSetting solid = bool("solid", "Auch durch feste Blöcke", false);
	private final NumberSetting extra = number("extra", "Reichweite dabei (+)", 0, 0, 3, 0.1);
	private final BoolSetting weapon = bool("weapon", "Nur mit Waffe in der Hand", false);
	private final BoolSetting show = bool("show", "Gegner hinter dem Netz markieren", true);
	private final ThemedColor color = themedColor();
	private LivingEntity behind;
	private long behindAt;

	public WebHitModule() {
		super("web_hit", "Web Hit", Category.RAGE, "Schlägt durch Spinnweben, Gras und Blumen hindurch auf den Gegner.");
	}

	private boolean isIgnored(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.COBWEB)) {
			return webs.on();
		}
		if (state.getCollisionShape(level, pos).isEmpty()) {
			boolean plant = state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.CLIMBABLE);
			return plant ? plants.on() : more.on();
		}
		return solid.on();
	}

	/**
	 * Called after the game has found out what the crosshair is on.
	 *
	 * @return the opponent behind the web, or what the game found
	 */
	public HitResult change(LocalPlayer player, HitResult found, float partialTick) {
		if (!isEnabled() || !(found instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !isIgnored(player.level(), hit.getBlockPos())
				|| weapon.on() && !player.getMainHandItem().has(DataComponents.WEAPON)) {
			return found;
		}
		double range = player.entityInteractionRange() + extra.get();
		Vec3 eyes = player.getEyePosition(partialTick);
		Vec3 look = player.getViewVector(partialTick);
		Vec3 end = eyes.add(look.scale(range));
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eyes, end, player.getBoundingBox().expandTowards(look.scale(range)).inflate(1), EntitySelector.CAN_BE_PICKED, range * range);
		if (entity == null || !(entity.getEntity() instanceof LivingEntity)) {
			return found;
		}
		// Anything solid on the way still protects.
		double until = entity.getLocation().distanceTo(eyes);
		for (double way = hit.getLocation().distanceTo(eyes); way < until; way += 0.06) {
			Vec3 point = eyes.add(look.scale(way));
			BlockPos pos = BlockPos.containing(point);
			if (!isIgnored(player.level(), pos)) {
				Vec3 inside = point.subtract(pos.getX(), pos.getY(), pos.getZ());
				for (AABB box : player.level().getBlockState(pos).getShape(player.level(), pos).toAabbs()) {
					if (box.contains(inside)) {
						return found;
					}
				}
			}
		}
		behind = (LivingEntity) entity.getEntity();
		behindAt = System.currentTimeMillis();
		return entity;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && behind != null && behind.isAlive() && System.currentTimeMillis() - behindAt < 150) {
			canvas.throughWalls(true);
			Vec3 at = behind.getPosition(partialTick);
			Marks.corners(canvas, behind.getDimensions(behind.getPose()).makeBoundingBox(at).inflate(0.05), color.argb(), 0.28F);
			canvas.billboard(Shape.BRACKETS, at.x, at.y + behind.getBbHeight() * 0.55, at.z, 0.36F, 0, color.argb(), 0.3F, 0, 0, 0);
			canvas.throughWalls(false);
		}
	}
}
