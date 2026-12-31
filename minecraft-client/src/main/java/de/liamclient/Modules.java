package de.liamclient;

import java.util.List;

import de.liamclient.combat.AimAssistModule;
import de.liamclient.combat.AuraModule;
import de.liamclient.combat.AutoArmorModule;
import de.liamclient.combat.AutoClickerModule;
import de.liamclient.combat.AutoTotemModule;
import de.liamclient.combat.AutoWeaponModule;
import de.liamclient.combat.HitBoxesModule;
import de.liamclient.combat.ShieldBreakerModule;
import de.liamclient.combat.TriggerBotModule;
import de.liamclient.combat.WTapModule;
import de.liamclient.cosmetic.ChinaHatModule;
import de.liamclient.cosmetic.HitParticlesModule;
import de.liamclient.cosmetic.JumpCirclesModule;
import de.liamclient.cosmetic.TrailModule;
import de.liamclient.cosmetic.ViewModelModule;
import de.liamclient.hud.ArmorModule;
import de.liamclient.hud.ArrayListModule;
import de.liamclient.hud.CoordinatesModule;
import de.liamclient.hud.CpsModule;
import de.liamclient.hud.InfoBarModule;
import de.liamclient.hud.InventoryModule;
import de.liamclient.hud.KeybindListModule;
import de.liamclient.hud.KeystrokesModule;
import de.liamclient.hud.PotionModule;
import de.liamclient.hud.SpeedModule;
import de.liamclient.hud.TargetHudModule;
import de.liamclient.misc.ClientSettings;
import de.liamclient.misc.FriendsModule;
import de.liamclient.module.HudModule;
import de.liamclient.module.Module;
import de.liamclient.movement.AutoSprintModule;
import de.liamclient.movement.ElytraBoostModule;
import de.liamclient.movement.FlyModule;
import de.liamclient.movement.InventoryMoveModule;
import de.liamclient.movement.NoFallModule;
import de.liamclient.movement.NoJumpDelayModule;
import de.liamclient.movement.NoSlowModule;
import de.liamclient.movement.ParkourModule;
import de.liamclient.movement.ScaffoldModule;
import de.liamclient.movement.SpeedBoostModule;
import de.liamclient.movement.StepModule;
import de.liamclient.player.AutoDisconnectModule;
import de.liamclient.player.AutoEatModule;
import de.liamclient.player.AutoGgModule;
import de.liamclient.player.AutoReconnectModule;
import de.liamclient.player.AutoRespawnModule;
import de.liamclient.player.AutoToolModule;
import de.liamclient.player.ChestStealerModule;
import de.liamclient.player.FastUseModule;
import de.liamclient.player.NoBreakDelayModule;
import de.liamclient.visual.BlockOverlayModule;
import de.liamclient.visual.CrosshairModule;
import de.liamclient.visual.DeathPointModule;
import de.liamclient.visual.EspModule;
import de.liamclient.visual.FreecamModule;
import de.liamclient.visual.FreelookModule;
import de.liamclient.visual.FullbrightModule;
import de.liamclient.visual.ItemEspModule;
import de.liamclient.visual.NoWeatherModule;
import de.liamclient.visual.RemovalsModule;
import de.liamclient.visual.StorageEspModule;
import de.liamclient.visual.TimeChangerModule;
import de.liamclient.visual.TracersModule;
import de.liamclient.visual.TrajectoriesModule;
import de.liamclient.visual.XRayModule;
import de.liamclient.visual.ZoomModule;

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
	public static final HitBoxesModule HIT_BOXES = new HitBoxesModule();
	public static final WTapModule W_TAP = new WTapModule();

	// Movement
	public static final AutoSprintModule AUTO_SPRINT = new AutoSprintModule();
	public static final FlyModule FLY = new FlyModule();
	public static final SpeedBoostModule SPEED = new SpeedBoostModule();
	public static final NoFallModule NO_FALL = new NoFallModule();
	public static final StepModule STEP = new StepModule();
	public static final NoSlowModule NO_SLOW = new NoSlowModule();
	public static final InventoryMoveModule INVENTORY_MOVE = new InventoryMoveModule();
	public static final NoJumpDelayModule NO_JUMP_DELAY = new NoJumpDelayModule();
	public static final ElytraBoostModule ELYTRA_BOOST = new ElytraBoostModule();
	public static final ParkourModule PARKOUR = new ParkourModule();
	public static final ScaffoldModule SCAFFOLD = new ScaffoldModule();

	// Player
	public static final AutoEatModule AUTO_EAT = new AutoEatModule();
	public static final AutoToolModule AUTO_TOOL = new AutoToolModule();
	public static final AutoRespawnModule AUTO_RESPAWN = new AutoRespawnModule();
	public static final AutoReconnectModule AUTO_RECONNECT = new AutoReconnectModule();
	public static final ChestStealerModule CHEST_STEALER = new ChestStealerModule();
	public static final FastUseModule FAST_USE = new FastUseModule();
	public static final NoBreakDelayModule NO_BREAK_DELAY = new NoBreakDelayModule();
	public static final AutoDisconnectModule AUTO_DISCONNECT = new AutoDisconnectModule();
	public static final AutoGgModule AUTO_GG = new AutoGgModule();

	// Visuals
	public static final EspModule ESP = new EspModule();
	public static final ItemEspModule ITEM_ESP = new ItemEspModule();
	public static final StorageEspModule STORAGE_ESP = new StorageEspModule();
	public static final TracersModule TRACERS = new TracersModule();
	public static final TrajectoriesModule TRAJECTORIES = new TrajectoriesModule();
	public static final XRayModule XRAY = new XRayModule();
	public static final FullbrightModule FULLBRIGHT = new FullbrightModule();
	public static final ZoomModule ZOOM = new ZoomModule();
	public static final FreecamModule FREECAM = new FreecamModule();
	public static final FreelookModule FREELOOK = new FreelookModule();
	public static final NoWeatherModule NO_WEATHER = new NoWeatherModule();
	public static final TimeChangerModule TIME_CHANGER = new TimeChangerModule();
	public static final RemovalsModule REMOVALS = new RemovalsModule();
	public static final CrosshairModule CROSSHAIR = new CrosshairModule();
	public static final BlockOverlayModule BLOCK_OVERLAY = new BlockOverlayModule();
	public static final DeathPointModule DEATH_POINT = new DeathPointModule();

	// Cosmetics
	public static final ChinaHatModule CHINA_HAT = new ChinaHatModule();
	public static final JumpCirclesModule JUMP_CIRCLES = new JumpCirclesModule();
	public static final TrailModule TRAIL = new TrailModule();
	public static final HitParticlesModule HIT_PARTICLES = new HitParticlesModule();
	public static final ViewModelModule VIEW_MODEL = new ViewModelModule();

	// HUD
	public static final InfoBarModule INFO_BAR = new InfoBarModule();
	public static final CoordinatesModule COORDINATES = new CoordinatesModule();
	public static final KeystrokesModule KEYSTROKES = new KeystrokesModule();
	public static final CpsModule CPS = new CpsModule();
	public static final ArmorModule ARMOR = new ArmorModule();
	public static final KeybindListModule KEYBIND_LIST = new KeybindListModule();
	public static final ArrayListModule ARRAY_LIST = new ArrayListModule();
	public static final PotionModule POTIONS = new PotionModule();
	public static final TargetHudModule TARGET_HUD = new TargetHudModule();
	public static final SpeedModule SPEED_DISPLAY = new SpeedModule();
	public static final InventoryModule INVENTORY = new InventoryModule();

	// Misc
	public static final FriendsModule FRIENDS = new FriendsModule();
	public static final ClientSettings CLIENT = new ClientSettings();

	/** In the order the menu shows them. */
	private static final List<Module> ALL = List.of(
			AURA, TRIGGER_BOT, AIM_ASSIST, AUTO_CLICKER, AUTO_TOTEM, AUTO_ARMOR, AUTO_WEAPON, SHIELD_BREAKER, HIT_BOXES, W_TAP,
			AUTO_SPRINT, FLY, SPEED, NO_FALL, STEP, NO_SLOW, INVENTORY_MOVE, NO_JUMP_DELAY, ELYTRA_BOOST, PARKOUR, SCAFFOLD,
			AUTO_EAT, AUTO_TOOL, AUTO_RESPAWN, AUTO_RECONNECT, CHEST_STEALER, FAST_USE, NO_BREAK_DELAY, AUTO_DISCONNECT, AUTO_GG,
			ESP, ITEM_ESP, STORAGE_ESP, TRACERS, TRAJECTORIES, XRAY, FULLBRIGHT, ZOOM, FREECAM, FREELOOK, NO_WEATHER,
			TIME_CHANGER, REMOVALS, CROSSHAIR, BLOCK_OVERLAY, DEATH_POINT,
			CHINA_HAT, JUMP_CIRCLES, TRAIL, HIT_PARTICLES, VIEW_MODEL,
			INFO_BAR, COORDINATES, KEYSTROKES, CPS, ARMOR, KEYBIND_LIST, ARRAY_LIST, POTIONS, TARGET_HUD, SPEED_DISPLAY, INVENTORY,
			FRIENDS, CLIENT);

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

	/** What is on the very first time. */
	public static void applyDefaults() {
		for (Module module : List.of(INFO_BAR, COORDINATES, KEYSTROKES, ARMOR, KEYBIND_LIST, ARRAY_LIST, POTIONS, TARGET_HUD,
				ZOOM, FREELOOK, FRIENDS)) {
			module.setEnabled(true);
		}
	}
}
