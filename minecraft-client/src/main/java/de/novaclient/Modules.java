package de.novaclient;

import java.util.List;

import de.novaclient.feature.combat.AimAssistModule;
import de.novaclient.feature.combat.AuraModule;
import de.novaclient.feature.combat.AutoArmorModule;
import de.novaclient.feature.combat.AutoClickerModule;
import de.novaclient.feature.combat.AutoTotemModule;
import de.novaclient.feature.combat.AutoWeaponModule;
import de.novaclient.feature.combat.ShieldBreakerModule;
import de.novaclient.feature.combat.TriggerBotModule;
import de.novaclient.feature.combat.WTapModule;
import de.novaclient.feature.cosmetic.CapeModule;
import de.novaclient.feature.cosmetic.ChinaHatModule;
import de.novaclient.feature.cosmetic.DamageNumbersModule;
import de.novaclient.feature.cosmetic.HandGlowModule;
import de.novaclient.feature.cosmetic.HitParticlesModule;
import de.novaclient.feature.cosmetic.HitSoundsModule;
import de.novaclient.feature.cosmetic.JumpCirclesModule;
import de.novaclient.feature.cosmetic.KillEffectModule;
import de.novaclient.feature.cosmetic.PetModule;
import de.novaclient.feature.cosmetic.TargetRingModule;
import de.novaclient.feature.cosmetic.TotemModule;
import de.novaclient.feature.cosmetic.TrailModule;
import de.novaclient.feature.cosmetic.ViewModelModule;
import de.novaclient.feature.cosmetic.WingsModule;
import de.novaclient.feature.exploit.FastUseModule;
import de.novaclient.feature.exploit.HitBoxesModule;
import de.novaclient.feature.exploit.NoBreakDelayModule;
import de.novaclient.feature.exploit.NoFallModule;
import de.novaclient.feature.exploit.NoJumpDelayModule;
import de.novaclient.feature.exploit.NoSlowModule;
import de.novaclient.feature.hud.ArmorModule;
import de.novaclient.feature.hud.ArrayListModule;
import de.novaclient.feature.hud.ClockModule;
import de.novaclient.feature.hud.CoordinatesModule;
import de.novaclient.feature.hud.CpsModule;
import de.novaclient.feature.hud.FpsModule;
import de.novaclient.feature.hud.InfoBarModule;
import de.novaclient.feature.hud.InventoryModule;
import de.novaclient.feature.hud.KeybindListModule;
import de.novaclient.feature.hud.KeystrokesModule;
import de.novaclient.feature.hud.PotionModule;
import de.novaclient.feature.hud.ServerInfoModule;
import de.novaclient.feature.hud.SpeedModule;
import de.novaclient.feature.hud.TargetHudModule;
import de.novaclient.feature.misc.AutoGgModule;
import de.novaclient.feature.misc.FriendsModule;
import de.novaclient.feature.movement.AutoSprintModule;
import de.novaclient.feature.movement.ElytraBoostModule;
import de.novaclient.feature.movement.FlyModule;
import de.novaclient.feature.movement.InventoryMoveModule;
import de.novaclient.feature.movement.ParkourModule;
import de.novaclient.feature.movement.SpeedBoostModule;
import de.novaclient.feature.movement.StepModule;
import de.novaclient.feature.player.AutoDisconnectModule;
import de.novaclient.feature.player.AutoEatModule;
import de.novaclient.feature.player.AutoReconnectModule;
import de.novaclient.feature.player.AutoRespawnModule;
import de.novaclient.feature.player.AutoToolModule;
import de.novaclient.feature.render.BlockOverlayModule;
import de.novaclient.feature.render.CrosshairModule;
import de.novaclient.feature.render.DeathPointModule;
import de.novaclient.feature.render.EspModule;
import de.novaclient.feature.render.FreecamModule;
import de.novaclient.feature.render.FreelookModule;
import de.novaclient.feature.render.FullbrightModule;
import de.novaclient.feature.render.ItemEspModule;
import de.novaclient.feature.render.MotionBlurModule;
import de.novaclient.feature.render.NametagsModule;
import de.novaclient.feature.render.PictureModule;
import de.novaclient.feature.render.RemovalsModule;
import de.novaclient.feature.render.TracersModule;
import de.novaclient.feature.render.TrajectoriesModule;
import de.novaclient.feature.render.ZoomModule;
import de.novaclient.feature.world.ChestStealerModule;
import de.novaclient.feature.world.FogModule;
import de.novaclient.feature.world.NoWeatherModule;
import de.novaclient.feature.world.ScaffoldModule;
import de.novaclient.feature.world.SkyModule;
import de.novaclient.feature.world.StorageEspModule;
import de.novaclient.feature.world.TimeChangerModule;
import de.novaclient.feature.world.WorldParticlesModule;
import de.novaclient.feature.world.XRayModule;
import de.novaclient.module.Category;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;

/** Every module of the client. A new module is added here once. */
public final class Modules {
	// Combat
	public static final AuraModule AURA = new AuraModule();
	public static final TriggerBotModule TRIGGER_BOT = new TriggerBotModule();
	public static final AimAssistModule AIM_ASSIST = new AimAssistModule();
	public static final AutoClickerModule AUTO_CLICKER = new AutoClickerModule();
	public static final AutoTotemModule AUTO_TOTEM = new AutoTotemModule();
	public static final AutoArmorModule AUTO_ARMOR = new AutoArmorModule();
	public static final AutoWeaponModule AUTO_WEAPON = new AutoWeaponModule();
	public static final ShieldBreakerModule SHIELD_BREAKER = new ShieldBreakerModule();
	public static final WTapModule W_TAP = new WTapModule();

	// Movement
	public static final AutoSprintModule AUTO_SPRINT = new AutoSprintModule();
	public static final FlyModule FLY = new FlyModule();
	public static final SpeedBoostModule SPEED = new SpeedBoostModule();
	public static final StepModule STEP = new StepModule();
	public static final InventoryMoveModule INVENTORY_MOVE = new InventoryMoveModule();
	public static final ElytraBoostModule ELYTRA_BOOST = new ElytraBoostModule();
	public static final ParkourModule PARKOUR = new ParkourModule();

	// Player
	public static final AutoEatModule AUTO_EAT = new AutoEatModule();
	public static final AutoToolModule AUTO_TOOL = new AutoToolModule();
	public static final AutoRespawnModule AUTO_RESPAWN = new AutoRespawnModule();
	public static final AutoReconnectModule AUTO_RECONNECT = new AutoReconnectModule();
	public static final AutoDisconnectModule AUTO_DISCONNECT = new AutoDisconnectModule();

	// Render
	public static final EspModule ESP = new EspModule();
	public static final ItemEspModule ITEM_ESP = new ItemEspModule();
	public static final TracersModule TRACERS = new TracersModule();
	public static final TrajectoriesModule TRAJECTORIES = new TrajectoriesModule();
	public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
	public static final ZoomModule ZOOM = new ZoomModule();
	public static final FreecamModule FREECAM = new FreecamModule();
	public static final FreelookModule FREELOOK = new FreelookModule();
	public static final RemovalsModule REMOVALS = new RemovalsModule();
	public static final CrosshairModule CROSSHAIR = new CrosshairModule();
	public static final BlockOverlayModule BLOCK_OVERLAY = new BlockOverlayModule();
	public static final DeathPointModule DEATH_POINT = new DeathPointModule();
	public static final NametagsModule NAMETAGS = new NametagsModule();
	public static final PictureModule PICTURE = new PictureModule();
	public static final MotionBlurModule MOTION_BLUR = new MotionBlurModule();

	// World
	public static final StorageEspModule STORAGE_ESP = new StorageEspModule();
	public static final XRayModule XRAY = new XRayModule();
	public static final ScaffoldModule SCAFFOLD = new ScaffoldModule();
	public static final ChestStealerModule CHEST_STEALER = new ChestStealerModule();
	public static final NoWeatherModule NO_WEATHER = new NoWeatherModule();
	public static final TimeChangerModule TIME_CHANGER = new TimeChangerModule();
	public static final SkyModule SKY = new SkyModule();
	public static final FogModule FOG = new FogModule();
	public static final WorldParticlesModule WORLD_PARTICLES = new WorldParticlesModule();

	// Exploits
	public static final NoFallModule NO_FALL = new NoFallModule();
	public static final NoSlowModule NO_SLOW = new NoSlowModule();
	public static final HitBoxesModule HIT_BOXES = new HitBoxesModule();
	public static final FastUseModule FAST_USE = new FastUseModule();
	public static final NoBreakDelayModule NO_BREAK_DELAY = new NoBreakDelayModule();
	public static final NoJumpDelayModule NO_JUMP_DELAY = new NoJumpDelayModule();

	// Misc
	public static final FriendsModule FRIENDS = new FriendsModule();
	public static final AutoGgModule AUTO_GG = new AutoGgModule();

	// HUD
	public static final InfoBarModule INFO_BAR = new InfoBarModule();
	public static final ArrayListModule ARRAY_LIST = new ArrayListModule();
	public static final KeystrokesModule KEYSTROKES = new KeystrokesModule();
	public static final CoordinatesModule COORDINATES = new CoordinatesModule();
	public static final FpsModule FPS = new FpsModule();
	public static final CpsModule CPS = new CpsModule();
	public static final ClockModule CLOCK = new ClockModule();
	public static final ServerInfoModule SERVER_INFO = new ServerInfoModule();
	public static final KeybindListModule KEYBIND_LIST = new KeybindListModule();
	public static final PotionModule POTIONS = new PotionModule();
	public static final ArmorModule ARMOR = new ArmorModule();
	public static final TargetHudModule TARGET_HUD = new TargetHudModule();
	public static final SpeedModule SPEED_DISPLAY = new SpeedModule();
	public static final InventoryModule INVENTORY = new InventoryModule();

	// Cosmetics
	public static final ChinaHatModule CHINA_HAT = new ChinaHatModule();
	public static final JumpCirclesModule JUMP_CIRCLES = new JumpCirclesModule();
	public static final TrailModule TRAIL = new TrailModule();
	public static final HitParticlesModule HIT_PARTICLES = new HitParticlesModule();
	public static final ViewModelModule VIEW_MODEL = new ViewModelModule();
	public static final WingsModule WINGS = new WingsModule();
	public static final CapeModule CAPE = new CapeModule();
	public static final PetModule PET = new PetModule();
	public static final HandGlowModule HAND_GLOW = new HandGlowModule();
	public static final HitSoundsModule HIT_SOUNDS = new HitSoundsModule();
	public static final DamageNumbersModule DAMAGE_NUMBERS = new DamageNumbersModule();
	public static final KillEffectModule KILL_EFFECT = new KillEffectModule();
	public static final TargetRingModule TARGET_RING = new TargetRingModule();
	public static final TotemModule TOTEM = new TotemModule();

	/** In the order the menu shows them. */
	private static final List<Module> ALL = List.of(
			AURA, TRIGGER_BOT, AIM_ASSIST, AUTO_CLICKER, AUTO_TOTEM, AUTO_ARMOR, AUTO_WEAPON, SHIELD_BREAKER, W_TAP,
			AUTO_SPRINT, FLY, SPEED, STEP, INVENTORY_MOVE, ELYTRA_BOOST, PARKOUR,
			AUTO_EAT, AUTO_TOOL, AUTO_RESPAWN, AUTO_RECONNECT, AUTO_DISCONNECT,
			ESP, ITEM_ESP, TRACERS, TRAJECTORIES, FULLBRIGHT, ZOOM, FREECAM, FREELOOK, REMOVALS, CROSSHAIR, BLOCK_OVERLAY, DEATH_POINT,
			NAMETAGS, PICTURE, MOTION_BLUR,
			SKY, WORLD_PARTICLES, FOG, STORAGE_ESP, XRAY, SCAFFOLD, CHEST_STEALER, NO_WEATHER, TIME_CHANGER,
			NO_FALL, NO_SLOW, HIT_BOXES, FAST_USE, NO_BREAK_DELAY, NO_JUMP_DELAY,
			FRIENDS, AUTO_GG,
			INFO_BAR, ARRAY_LIST, KEYSTROKES, COORDINATES, FPS, CPS, CLOCK, SERVER_INFO, KEYBIND_LIST, POTIONS, ARMOR, TARGET_HUD, SPEED_DISPLAY, INVENTORY,
			CHINA_HAT, WINGS, CAPE, PET, HIT_PARTICLES, HIT_SOUNDS, DAMAGE_NUMBERS, KILL_EFFECT, TARGET_RING, TOTEM, JUMP_CIRCLES, TRAIL, HAND_GLOW, VIEW_MODEL);

	private static final List<HudModule> HUD = ALL.stream()
			.filter(HudModule.class::isInstance)
			.map(HudModule.class::cast)
			.toList();

	private Modules() {
	}

	public static List<Module> all() {
		return ALL;
	}

	public static List<HudModule> hud() {
		return HUD;
	}

	/** Everything that is switched on and does something right now, without displays and helpers. */
	public static List<Module> active() {
		return ALL.stream()
				.filter(module -> module.isEnabled() && module.category() != Category.HUD && !module.worksWhileHeld() && module != FRIENDS)
				.toList();
	}
}
