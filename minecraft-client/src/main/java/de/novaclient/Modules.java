package de.novaclient;

import java.util.List;

import de.novaclient.feature.bot.AreaMinerModule;
import de.novaclient.feature.bot.AutoMineModule;
import de.novaclient.feature.bot.AutoPromoModule;
import de.novaclient.feature.bot.AutoTpaModule;
import de.novaclient.feature.bot.BotModule;
import de.novaclient.feature.bot.ElytraPilotModule;
import de.novaclient.feature.bot.ItemBuyerModule;
import de.novaclient.feature.bot.OreMinerModule;
import de.novaclient.feature.bot.PvpBotModule;
import de.novaclient.feature.bot.SpawnerProtectModule;
import de.novaclient.feature.bot.TravelModule;
import de.novaclient.feature.bot.TreeFarmerModule;
import de.novaclient.feature.bot.VillagerTraderModule;
import de.novaclient.feature.combat.AggroPearlModule;
import de.novaclient.feature.combat.AimAssistModule;
import de.novaclient.feature.combat.AimLockModule;
import de.novaclient.feature.combat.AnchorMacroModule;
import de.novaclient.feature.combat.AntiKnockbackModule;
import de.novaclient.feature.combat.AntiTrapModule;
import de.novaclient.feature.combat.AuraModule;
import de.novaclient.feature.combat.AutoAnchorModule;
import de.novaclient.feature.combat.AutoArmorModule;
import de.novaclient.feature.combat.AutoBowModule;
import de.novaclient.feature.combat.AutoCartModule;
import de.novaclient.feature.combat.AutoClickerModule;
import de.novaclient.feature.combat.AutoCrystalModule;
import de.novaclient.feature.combat.AutoGapModule;
import de.novaclient.feature.combat.AutoHitCrystalModule;
import de.novaclient.feature.combat.AutoHotbarModule;
import de.novaclient.feature.combat.AutoPotModule;
import de.novaclient.feature.combat.AutoShieldModule;
import de.novaclient.feature.combat.AutoTotemModule;
import de.novaclient.feature.combat.AutoTrapModule;
import de.novaclient.feature.combat.AutoWeaponModule;
import de.novaclient.feature.combat.AutoXpModule;
import de.novaclient.feature.combat.BacktrackModule;
import de.novaclient.feature.combat.CartRefillModule;
import de.novaclient.feature.combat.CriticalsModule;
import de.novaclient.feature.combat.CrystalMacroModule;
import de.novaclient.feature.combat.CrystalOptimizerModule;
import de.novaclient.feature.combat.CustomRotationsModule;
import de.novaclient.feature.combat.ElytraMaceModule;
import de.novaclient.feature.combat.FakeLagModule;
import de.novaclient.feature.combat.HitSelectModule;
import de.novaclient.feature.combat.HoverTotemModule;
import de.novaclient.feature.combat.IgnoreNpcsModule;
import de.novaclient.feature.combat.InventoryTotemModule;
import de.novaclient.feature.combat.JumpResetModule;
import de.novaclient.feature.combat.KbDisplacementModule;
import de.novaclient.feature.combat.LungeSwapModule;
import de.novaclient.feature.combat.MaceSwapModule;
import de.novaclient.feature.combat.ObsidianOptimizerModule;
import de.novaclient.feature.combat.ReachModule;
import de.novaclient.feature.combat.RodSwapModule;
import de.novaclient.feature.combat.SafeAnchorModule;
import de.novaclient.feature.combat.ShieldBreakerModule;
import de.novaclient.feature.combat.SilentAimModule;
import de.novaclient.feature.combat.TotemHitModule;
import de.novaclient.feature.combat.TriggerBotModule;
import de.novaclient.feature.combat.WTapModule;
import de.novaclient.feature.cosmetic.CapeModule;
import de.novaclient.feature.cosmetic.CelestialWeatherModule;
import de.novaclient.feature.cosmetic.ChinaHatModule;
import de.novaclient.feature.cosmetic.CrystalModule;
import de.novaclient.feature.cosmetic.DamageNumbersModule;
import de.novaclient.feature.cosmetic.EchoHandModule;
import de.novaclient.feature.cosmetic.EmoteModule;
import de.novaclient.feature.cosmetic.FlameHandsModule;
import de.novaclient.feature.cosmetic.HandGlowModule;
import de.novaclient.feature.cosmetic.HitParticlesModule;
import de.novaclient.feature.cosmetic.HitSoundsModule;
import de.novaclient.feature.cosmetic.ItemPhysicsModule;
import de.novaclient.feature.cosmetic.JumpCirclesModule;
import de.novaclient.feature.cosmetic.KillEffectModule;
import de.novaclient.feature.cosmetic.LineGlyphsModule;
import de.novaclient.feature.cosmetic.LookPackModule;
import de.novaclient.feature.cosmetic.MapArtModule;
import de.novaclient.feature.cosmetic.OldHittingModule;
import de.novaclient.feature.cosmetic.PetModule;
import de.novaclient.feature.cosmetic.PlayerModelModule;
import de.novaclient.feature.cosmetic.PowerAuraModule;
import de.novaclient.feature.cosmetic.ProjectileTrailModule;
import de.novaclient.feature.cosmetic.SkinModule;
import de.novaclient.feature.cosmetic.SlashFxModule;
import de.novaclient.feature.cosmetic.SlowSwingModule;
import de.novaclient.feature.cosmetic.SwordInspectModule;
import de.novaclient.feature.cosmetic.SwordOrbitModule;
import de.novaclient.feature.cosmetic.SwordsModule;
import de.novaclient.feature.cosmetic.TargetRingModule;
import de.novaclient.feature.cosmetic.TotemModule;
import de.novaclient.feature.cosmetic.TrailModule;
import de.novaclient.feature.cosmetic.ViewModelModule;
import de.novaclient.feature.cosmetic.WalkStyleModule;
import de.novaclient.feature.cosmetic.WeaponTrailModule;
import de.novaclient.feature.cosmetic.WingsModule;
import de.novaclient.feature.exploit.FastUseModule;
import de.novaclient.feature.exploit.HitBoxesModule;
import de.novaclient.feature.exploit.NoBreakDelayModule;
import de.novaclient.feature.exploit.NoFallModule;
import de.novaclient.feature.exploit.NoJumpDelayModule;
import de.novaclient.feature.exploit.NoSlowModule;
import de.novaclient.feature.finder.EntityFinderModule;
import de.novaclient.feature.finder.MotionScannerModule;
import de.novaclient.feature.finder.PlayerScannerModule;
import de.novaclient.feature.finder.SusChunkModule;
import de.novaclient.feature.hud.ArmorModule;
import de.novaclient.feature.hud.ArrayListModule;
import de.novaclient.feature.hud.ArrowsModule;
import de.novaclient.feature.hud.BotStatusModule;
import de.novaclient.feature.hud.ClickPulseModule;
import de.novaclient.feature.hud.ClockModule;
import de.novaclient.feature.hud.CoordinatesModule;
import de.novaclient.feature.hud.CpsModule;
import de.novaclient.feature.hud.FpsModule;
import de.novaclient.feature.hud.InfoBarModule;
import de.novaclient.feature.hud.InventoryModule;
import de.novaclient.feature.hud.IslandModule;
import de.novaclient.feature.hud.KeybindListModule;
import de.novaclient.feature.hud.KeystrokesModule;
import de.novaclient.feature.hud.LagFinderModule;
import de.novaclient.feature.hud.NearbyModule;
import de.novaclient.feature.hud.PotionModule;
import de.novaclient.feature.hud.RegionMapModule;
import de.novaclient.feature.hud.ServerInfoModule;
import de.novaclient.feature.hud.SpeedModule;
import de.novaclient.feature.hud.StaffListModule;
import de.novaclient.feature.hud.SupplyModule;
import de.novaclient.feature.hud.TargetHudModule;
import de.novaclient.feature.misc.AutoGgModule;
import de.novaclient.feature.misc.BassBoosterModule;
import de.novaclient.feature.misc.DiscordModule;
import de.novaclient.feature.misc.FakeFpsModule;
import de.novaclient.feature.misc.FakeFriendsModule;
import de.novaclient.feature.misc.FakePlayerModule;
import de.novaclient.feature.misc.FriendsModule;
import de.novaclient.feature.misc.GuiThemeModule;
import de.novaclient.feature.misc.MenuBackgroundModule;
import de.novaclient.feature.misc.MenuDepthModule;
import de.novaclient.feature.misc.MiniGamesModule;
import de.novaclient.feature.misc.MusicModule;
import de.novaclient.feature.misc.NameProtectModule;
import de.novaclient.feature.misc.PerformanceModule;
import de.novaclient.feature.misc.QuickStartModule;
import de.novaclient.feature.misc.WorldLyricsModule;
import de.novaclient.feature.movement.AirStuckModule;
import de.novaclient.feature.movement.AutoMlgModule;
import de.novaclient.feature.movement.AutoSprintModule;
import de.novaclient.feature.movement.BoatFlyModule;
import de.novaclient.feature.movement.ClutchModule;
import de.novaclient.feature.movement.ElytraBoostModule;
import de.novaclient.feature.movement.ElytraHelperModule;
import de.novaclient.feature.movement.ElytraMotionModule;
import de.novaclient.feature.movement.ElytraSwapModule;
import de.novaclient.feature.movement.EntitySpeedModule;
import de.novaclient.feature.movement.FlyModule;
import de.novaclient.feature.movement.InventoryMoveModule;
import de.novaclient.feature.movement.JesusModule;
import de.novaclient.feature.movement.NullMoveModule;
import de.novaclient.feature.movement.ParkourModule;
import de.novaclient.feature.movement.PearlCatchModule;
import de.novaclient.feature.movement.PerfectWindModule;
import de.novaclient.feature.movement.SpeedBoostModule;
import de.novaclient.feature.movement.StepModule;
import de.novaclient.feature.movement.TargetStrafeModule;
import de.novaclient.feature.movement.TimerModule;
import de.novaclient.feature.movement.TridentBoostModule;
import de.novaclient.feature.movement.WindHopModule;
import de.novaclient.feature.player.AirPlaceModule;
import de.novaclient.feature.player.AntiGhostModule;
import de.novaclient.feature.player.AutoCraftingModule;
import de.novaclient.feature.player.AutoDisconnectModule;
import de.novaclient.feature.player.AutoDrainModule;
import de.novaclient.feature.player.AutoEatModule;
import de.novaclient.feature.player.AutoFarmModule;
import de.novaclient.feature.player.AutoFishModule;
import de.novaclient.feature.player.AutoReconnectModule;
import de.novaclient.feature.player.AutoRespawnModule;
import de.novaclient.feature.player.AutoSnatchModule;
import de.novaclient.feature.player.AutoToolModule;
import de.novaclient.feature.player.AutoTunnelModule;
import de.novaclient.feature.player.BuildRecorderModule;
import de.novaclient.feature.player.BuilderModule;
import de.novaclient.feature.player.ClickActionModule;
import de.novaclient.feature.player.CommandMacroModule;
import de.novaclient.feature.player.IgnoreEntityModule;
import de.novaclient.feature.player.InvCleanerModule;
import de.novaclient.feature.player.ItemMoverModule;
import de.novaclient.feature.player.NukerModule;
import de.novaclient.feature.player.RefillModule;
import de.novaclient.feature.player.RelogModule;
import de.novaclient.feature.player.SpeedMineModule;
import de.novaclient.feature.rage.AntiAimModule;
import de.novaclient.feature.rage.BedAuraModule;
import de.novaclient.feature.rage.BlinkModule;
import de.novaclient.feature.rage.BowRageModule;
import de.novaclient.feature.rage.ClickTpModule;
import de.novaclient.feature.rage.CrystalTapModule;
import de.novaclient.feature.rage.HoleFillerModule;
import de.novaclient.feature.rage.HvhModeModule;
import de.novaclient.feature.rage.LongJumpModule;
import de.novaclient.feature.rage.MaceAuraModule;
import de.novaclient.feature.rage.RageAuraModule;
import de.novaclient.feature.rage.RageStrafeModule;
import de.novaclient.feature.rage.SpiderModule;
import de.novaclient.feature.rage.StunSlamModule;
import de.novaclient.feature.rage.SurroundModule;
import de.novaclient.feature.rage.TickShiftModule;
import de.novaclient.feature.rage.TpAuraModule;
import de.novaclient.feature.rage.WebHitModule;
import de.novaclient.feature.render.BlockEspModule;
import de.novaclient.feature.render.BlockOverlayModule;
import de.novaclient.feature.render.CrosshairModule;
import de.novaclient.feature.render.CustomChatModule;
import de.novaclient.feature.render.CustomFlameModule;
import de.novaclient.feature.render.CustomFovModule;
import de.novaclient.feature.render.DeathPointModule;
import de.novaclient.feature.render.EspModule;
import de.novaclient.feature.render.FireworkSpotsModule;
import de.novaclient.feature.render.FreecamModule;
import de.novaclient.feature.render.FreelookModule;
import de.novaclient.feature.render.FullbrightModule;
import de.novaclient.feature.render.HeatColorModule;
import de.novaclient.feature.render.HideArmorModule;
import de.novaclient.feature.render.HitImpactModule;
import de.novaclient.feature.render.HoleEspModule;
import de.novaclient.feature.render.ItemEspModule;
import de.novaclient.feature.render.LightEspModule;
import de.novaclient.feature.render.LogoutSpotsModule;
import de.novaclient.feature.render.MotionBlurModule;
import de.novaclient.feature.render.NametagsModule;
import de.novaclient.feature.render.NoBlockRotationModule;
import de.novaclient.feature.render.NoExplosionsModule;
import de.novaclient.feature.render.PearlPredictionModule;
import de.novaclient.feature.render.PictureModule;
import de.novaclient.feature.render.RemovalsModule;
import de.novaclient.feature.render.ShaderLightModule;
import de.novaclient.feature.render.SmoothCameraModule;
import de.novaclient.feature.render.SoundEspModule;
import de.novaclient.feature.render.StretchedResModule;
import de.novaclient.feature.render.TntTimerModule;
import de.novaclient.feature.render.TracersModule;
import de.novaclient.feature.render.TrajectoriesModule;
import de.novaclient.feature.render.WaypointsModule;
import de.novaclient.feature.render.ZoomModule;
import de.novaclient.feature.world.BaseFinderModule;
import de.novaclient.feature.world.ChestStealerModule;
import de.novaclient.feature.world.FogModule;
import de.novaclient.feature.world.GroundModule;
import de.novaclient.feature.world.NoWeatherModule;
import de.novaclient.feature.world.RealisticWaterModule;
import de.novaclient.feature.world.ScaffoldModule;
import de.novaclient.feature.world.SkyModule;
import de.novaclient.feature.world.StorageEspModule;
import de.novaclient.feature.world.TimeChangerModule;
import de.novaclient.feature.world.WaterColorModule;
import de.novaclient.feature.world.WeatherChangerModule;
import de.novaclient.feature.world.WeatherNotifierModule;
import de.novaclient.feature.world.WorldParticlesModule;
import de.novaclient.feature.world.XRayModule;
import de.novaclient.fx.ScreenOverlay;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.module.SwitchModule;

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
	public static final AimLockModule AIM_LOCK = new AimLockModule();
	public static final AutoCrystalModule AUTO_CRYSTAL = new AutoCrystalModule();
	public static final AnchorMacroModule ANCHOR_MACRO = new AnchorMacroModule();
	public static final CrystalOptimizerModule CRYSTAL_OPTIMIZER = new CrystalOptimizerModule();
	public static final CriticalsModule CRITICALS = new CriticalsModule();
	public static final ReachModule REACH = new ReachModule();
	public static final AntiKnockbackModule ANTI_KNOCKBACK = new AntiKnockbackModule();
	public static final JumpResetModule JUMP_RESET = new JumpResetModule();
	public static final AutoBowModule AUTO_BOW = new AutoBowModule(false);
	public static final AutoShieldModule AUTO_SHIELD = new AutoShieldModule();
	public static final AutoGapModule AUTO_GAP = new AutoGapModule();
	public static final AutoPotModule AUTO_POT = new AutoPotModule();
	public static final AutoXpModule AUTO_XP = new AutoXpModule();
	public static final AutoTrapModule AUTO_TRAP = new AutoTrapModule(false);
	public static final MaceSwapModule MACE_SWAP = new MaceSwapModule();
	public static final HoverTotemModule HOVER_TOTEM = new HoverTotemModule();
	public static final SilentAimModule SILENT_AIM = new SilentAimModule();
	public static final AutoAnchorModule AUTO_ANCHOR = new AutoAnchorModule();
	public static final SafeAnchorModule SAFE_ANCHOR = new SafeAnchorModule();
	public static final CrystalMacroModule CRYSTAL_MACRO = new CrystalMacroModule();
	public static final AutoHitCrystalModule AUTO_HIT_CRYSTAL = new AutoHitCrystalModule();
	public static final ObsidianOptimizerModule OBSIDIAN_OPTIMIZER = new ObsidianOptimizerModule();
	public static final AutoCartModule AUTO_CART = new AutoCartModule();
	public static final CartRefillModule CART_REFILL = new CartRefillModule();
	public static final AutoTrapModule AUTO_WEB = new AutoTrapModule(true);
	public static final AntiTrapModule ANTI_TRAP = new AntiTrapModule(false);
	public static final AntiTrapModule ANTI_WEB = new AntiTrapModule(true);
	public static final BacktrackModule BACKTRACK = new BacktrackModule();
	public static final FakeLagModule FAKE_LAG = new FakeLagModule();
	public static final CustomRotationsModule CUSTOM_ROTATIONS = new CustomRotationsModule();
	public static final ElytraMaceModule ELYTRA_MACE = new ElytraMaceModule();
	public static final MaceAuraModule MACE_EXPLOIT = new MaceAuraModule();
	public static final LungeSwapModule LUNGE_SWAP = new LungeSwapModule();
	public static final RodSwapModule ROD_SWAP = new RodSwapModule();
	public static final KbDisplacementModule KB_DISPLACEMENT = new KbDisplacementModule();
	public static final HitSelectModule HIT_SELECT = new HitSelectModule();
	public static final IgnoreNpcsModule IGNORE_NPCS = new IgnoreNpcsModule();
	public static final AntiAimModule SPIN_BOT = new AntiAimModule();
	public static final TotemHitModule TOTEM_HIT = new TotemHitModule();
	public static final InventoryTotemModule INVENTORY_TOTEM = new InventoryTotemModule();
	public static final AutoBowModule TRIDENT_ASSIST = new AutoBowModule(true);
	public static final AutoHotbarModule AUTO_HOTBAR = new AutoHotbarModule();
	public static final AggroPearlModule AGGRO_PEARL = new AggroPearlModule();

	// Movement
	public static final AutoSprintModule AUTO_SPRINT = new AutoSprintModule();
	public static final HvhModeModule HVH_MODE = new HvhModeModule();
	public static final RageAuraModule RAGE_AURA = new RageAuraModule();
	public static final RageStrafeModule RAGE_STRAFE = new RageStrafeModule();
	public static final TpAuraModule TP_AURA = new TpAuraModule();
	public static final StunSlamModule STUN_SLAM = new StunSlamModule();
	public static final CrystalTapModule D_TAP = new CrystalTapModule(2);
	public static final CrystalTapModule TRIPLE_TAP = new CrystalTapModule(3);
	public static final WebHitModule WEB_HIT = new WebHitModule();
	public static final BowRageModule BOW_RAGE = new BowRageModule();
	public static final BedAuraModule BED_AURA = new BedAuraModule();
	public static final SurroundModule SURROUND = new SurroundModule();
	public static final HoleFillerModule HOLE_FILLER = new HoleFillerModule();
	public static final BlinkModule BLINK = new BlinkModule();
	public static final TickShiftModule TICK_SHIFT = new TickShiftModule();
	public static final LongJumpModule LONG_JUMP = new LongJumpModule();
	public static final SpiderModule SPIDER = new SpiderModule();
	public static final ClickTpModule CLICK_TP = new ClickTpModule();
	public static final FlyModule FLY = new FlyModule();
	public static final SpeedBoostModule SPEED = new SpeedBoostModule();
	public static final StepModule STEP = new StepModule();
	public static final InventoryMoveModule INVENTORY_MOVE = new InventoryMoveModule();
	public static final ElytraBoostModule ELYTRA_BOOST = new ElytraBoostModule();
	public static final ParkourModule PARKOUR = new ParkourModule();
	public static final JesusModule JESUS = new JesusModule();
	public static final BoatFlyModule BOAT_FLY = new BoatFlyModule();
	public static final EntitySpeedModule ENTITY_SPEED = new EntitySpeedModule();
	public static final TimerModule TIMER = new TimerModule();
	public static final AirStuckModule AIR_STUCK = new AirStuckModule();
	public static final NullMoveModule NULL_MOVE = new NullMoveModule();
	public static final AutoMlgModule AUTO_MLG = new AutoMlgModule();
	public static final TargetStrafeModule TARGET_STRAFE = new TargetStrafeModule();
	public static final ElytraHelperModule ELYTRA_HELPER = new ElytraHelperModule();
	public static final ElytraSwapModule ELYTRA_SWAP = new ElytraSwapModule();
	public static final WindHopModule WIND_HOP = new WindHopModule();
	public static final PearlCatchModule PEARL_CATCH = new PearlCatchModule();
	public static final ClutchModule CLUTCH = new ClutchModule();
	public static final ElytraMotionModule ELYTRA_MOTION = new ElytraMotionModule();
	public static final TridentBoostModule TRIDENT_BOOST = new TridentBoostModule();
	public static final PerfectWindModule PERFECT_WIND = new PerfectWindModule();

	// Player
	public static final AutoEatModule AUTO_EAT = new AutoEatModule();
	public static final AutoToolModule AUTO_TOOL = new AutoToolModule();
	public static final AutoRespawnModule AUTO_RESPAWN = new AutoRespawnModule();
	public static final AutoReconnectModule AUTO_RECONNECT = new AutoReconnectModule();
	public static final AutoDisconnectModule AUTO_DISCONNECT = new AutoDisconnectModule();
	public static final AutoFarmModule AUTO_FARM = new AutoFarmModule();
	public static final AutoFishModule AUTO_FISH = new AutoFishModule();
	public static final NukerModule NUKER = new NukerModule(false);
	public static final AutoTunnelModule AUTO_TUNNEL = new AutoTunnelModule();
	public static final InvCleanerModule INV_CLEANER = new InvCleanerModule();
	public static final RefillModule REFILL = new RefillModule();
	public static final AirPlaceModule AIR_PLACE = new AirPlaceModule();
	public static final CommandMacroModule COMMAND_MACRO = new CommandMacroModule();
	public static final SpeedMineModule SPEED_MINE = new SpeedMineModule();
	public static final NukerModule BED_BREAKER = new NukerModule(true);
	public static final IgnoreEntityModule IGNORE_ENTITY = new IgnoreEntityModule();
	public static final ClickActionModule CLICK_ACTION = new ClickActionModule();
	public static final AutoCraftingModule AUTO_CRAFTING = new AutoCraftingModule();
	public static final AutoDrainModule AUTO_DRAIN = new AutoDrainModule();
	public static final AutoSnatchModule AUTO_SNATCH = new AutoSnatchModule();
	public static final BuildRecorderModule BUILD_RECORDER = new BuildRecorderModule();
	public static final BuilderModule PRINTER = new BuilderModule(true);
	public static final AntiGhostModule ANTI_GHOST = new AntiGhostModule();
	public static final RelogModule RELOG = new RelogModule();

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
	public static final ShaderLightModule SHADER_LIGHT = new ShaderLightModule();
	public static final BlockEspModule BLOCK_ESP = new BlockEspModule(BlockEspModule.Kind.CHOICE);
	public static final WaypointsModule WAYPOINTS = new WaypointsModule();
	public static final LogoutSpotsModule LOGOUT_SPOTS = new LogoutSpotsModule();
	public static final SoundEspModule SOUND_ESP = new SoundEspModule();
	public static final TntTimerModule TNT_TIMER = new TntTimerModule();
	public static final LightEspModule LIGHT_ESP = new LightEspModule();
	public static final HoleEspModule HOLE_ESP = new HoleEspModule();
	public static final CustomFovModule CUSTOM_FOV = new CustomFovModule();
	public static final StretchedResModule STRETCHED_RES = new StretchedResModule();
	public static final SmoothCameraModule SMOOTH_CAMERA = new SmoothCameraModule();
	public static final CustomChatModule CUSTOM_CHAT = new CustomChatModule();
	public static final HideArmorModule HIDE_ARMOR = new HideArmorModule();
	public static final PearlPredictionModule PEARL_PREDICTION = new PearlPredictionModule();
	public static final FireworkSpotsModule FIREWORK_SPOTS = new FireworkSpotsModule();
	public static final CustomFlameModule CUSTOM_FLAME = new CustomFlameModule(false);
	public static final CustomFlameModule NO_FLAME = new CustomFlameModule(true);
	public static final HeatColorModule HEAT_COLOR = new HeatColorModule();
	public static final SkinModule SKIN_PROTECT = new SkinModule(true);
	public static final NoExplosionsModule NO_EXPLOSIONS = new NoExplosionsModule();
	public static final NoBlockRotationModule NO_BLOCK_ROTATION = new NoBlockRotationModule();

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
	public static final GroundModule WET_GROUND = new GroundModule(GroundModule.Kind.WET);
	public static final GroundModule SNOW_GROUND = new GroundModule(GroundModule.Kind.SNOW);
	public static final GroundModule DARK_GROUND = new GroundModule(GroundModule.Kind.DARK);
	public static final GroundModule WORLD_COLOR = new GroundModule(GroundModule.Kind.COLOR);
	public static final WaterColorModule WATER_COLOR = new WaterColorModule();
	public static final RealisticWaterModule REALISTIC_WATER = new RealisticWaterModule();
	public static final WeatherChangerModule WEATHER_CHANGER = new WeatherChangerModule();
	public static final WeatherNotifierModule WEATHER_NOTIFIER = new WeatherNotifierModule();

	// Finder
	public static final BaseFinderModule BASE_FINDER = new BaseFinderModule();
	public static final BlockEspModule NETHERITE_FINDER = new BlockEspModule(BlockEspModule.Kind.NETHERITE);
	public static final BlockEspModule SPAWNER_FINDER = new BlockEspModule(BlockEspModule.Kind.SPAWNER);
	public static final BlockEspModule AMETHYST_FINDER = new BlockEspModule(BlockEspModule.Kind.AMETHYST);
	public static final BlockEspModule ANCHOR_HUNTER = new BlockEspModule(BlockEspModule.Kind.ANCHOR);
	public static final SusChunkModule SUS_CHUNKS = new SusChunkModule();
	public static final MotionScannerModule MOTION_SCANNER = new MotionScannerModule();
	public static final PlayerScannerModule PLAYER_SCANNER = new PlayerScannerModule(PlayerScannerModule.Kind.SCANNER);
	public static final PlayerScannerModule DEEP_PLAYERS = new PlayerScannerModule(PlayerScannerModule.Kind.DEEP);
	public static final EntityFinderModule TRADER_FINDER = new EntityFinderModule(EntityFinderModule.Kind.TRADER);
	public static final EntityFinderModule ELYTRA_FINDER = new EntityFinderModule(EntityFinderModule.Kind.ELYTRA);
	public static final EntityFinderModule LOOT_ESP = new EntityFinderModule(EntityFinderModule.Kind.LOOT);

	// Bots
	public static final PvpBotModule SWORD_PVP = new PvpBotModule(PvpBotModule.Style.SWORD);
	public static final PvpBotModule CRYSTAL_PVP = new PvpBotModule(PvpBotModule.Style.CRYSTAL);
	public static final PvpBotModule MACE_PVP = new PvpBotModule(PvpBotModule.Style.MACE);
	public static final PvpBotModule UHC_PVP = new PvpBotModule(PvpBotModule.Style.UHC);
	public static final PvpBotModule SMP_PVP = new PvpBotModule(PvpBotModule.Style.SMP);
	public static final AutoMineModule AUTO_MINE = new AutoMineModule();
	public static final AreaMinerModule AREA_MINER = new AreaMinerModule();
	public static final OreMinerModule ORE_MINER = new OreMinerModule();
	public static final TravelModule TRAVEL = new TravelModule();
	public static final TreeFarmerModule TREE_FARMER = new TreeFarmerModule();
	public static final BuilderModule AUTO_BUILDER = new BuilderModule(false);
	public static final ElytraPilotModule ELYTRA_PILOT = new ElytraPilotModule();
	public static final VillagerTraderModule VILLAGER_TRADER = new VillagerTraderModule();
	public static final ItemBuyerModule ITEM_BUYER = new ItemBuyerModule(false);
	public static final ItemBuyerModule AUCTION_FLIPPER = new ItemBuyerModule(true);
	public static final ItemMoverModule AUTO_SELL = new ItemMoverModule(ItemMoverModule.Kind.SELL);
	public static final ItemMoverModule ORDER_DROPPER = new ItemMoverModule(ItemMoverModule.Kind.ORDER);
	public static final ItemMoverModule BONE_DROPPER = new ItemMoverModule(ItemMoverModule.Kind.DROP);
	public static final SpawnerProtectModule SPAWNER_PROTECT = new SpawnerProtectModule();
	public static final PlayerScannerModule BASE_ALERT = new PlayerScannerModule(PlayerScannerModule.Kind.ALERT);
	public static final AutoTpaModule AUTO_TPA = new AutoTpaModule();
	public static final AutoPromoModule AUTO_PROMO = new AutoPromoModule();

	// Exploits
	public static final NoFallModule NO_FALL = new NoFallModule();
	public static final NoSlowModule NO_SLOW = new NoSlowModule();
	public static final HitBoxesModule HIT_BOXES = new HitBoxesModule();
	public static final FastUseModule FAST_USE = new FastUseModule();
	public static final NoBreakDelayModule NO_BREAK_DELAY = new NoBreakDelayModule();
	public static final NoJumpDelayModule NO_JUMP_DELAY = new NoJumpDelayModule();

	// Misc
	public static final QuickStartModule QUICK_START = new QuickStartModule();
	public static final FriendsModule FRIENDS = new FriendsModule();
	public static final AutoGgModule AUTO_GG = new AutoGgModule();
	public static final FakePlayerModule FAKE_PLAYER = new FakePlayerModule();
	public static final PerformanceModule PERFORMANCE = new PerformanceModule();
	public static final NameProtectModule NAME_PROTECT = new NameProtectModule(false);
	public static final FakeFriendsModule FAKE_FRIENDS = new FakeFriendsModule();
	public static final FakeFpsModule FAKE_FPS = new FakeFpsModule();
	public static final NameProtectModule NAME_CHANGER = new NameProtectModule(true);
	public static final MenuBackgroundModule MENU_BACKGROUND = new MenuBackgroundModule();
	public static final GuiThemeModule GUI_THEME = new GuiThemeModule();
	public static final MusicModule MUSIC = new MusicModule();
	public static final WorldLyricsModule WORLD_LYRICS = new WorldLyricsModule();
	public static final BassBoosterModule BASS_BOOSTER = new BassBoosterModule();
	public static final MenuDepthModule MENU_DEPTH = new MenuDepthModule();
	public static final MiniGamesModule MINI_GAMES = new MiniGamesModule();
	public static final DiscordModule DISCORD = new DiscordModule();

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
	public static final SupplyModule SUPPLY = new SupplyModule();
	public static final NearbyModule NEARBY = new NearbyModule();
	public static final ArrowsModule ARROWS = new ArrowsModule();
	public static final RegionMapModule REGION_MAP = new RegionMapModule();
	public static final StaffListModule STAFF_LIST = new StaffListModule();
	public static final BotStatusModule BOT_STATUS = new BotStatusModule();
	public static final LagFinderModule LAG_FINDER = new LagFinderModule();
	public static final ClickPulseModule CLICK_PULSE = new ClickPulseModule();
	public static final IslandModule ISLAND = new IslandModule();

	// Cosmetics
	public static final ChinaHatModule CHINA_HAT = new ChinaHatModule();
	public static final JumpCirclesModule JUMP_CIRCLES = new JumpCirclesModule();
	public static final TrailModule TRAIL = new TrailModule();
	public static final HitParticlesModule HIT_PARTICLES = new HitParticlesModule();
	public static final LookPackModule LOOK_PACK = new LookPackModule();
	public static final SlashFxModule SLASH_FX = new SlashFxModule();
	public static final PowerAuraModule POWER_AURA = new PowerAuraModule();
	public static final SwordOrbitModule SWORD_ORBIT = new SwordOrbitModule();
	public static final HitImpactModule HIT_IMPACT = new HitImpactModule();
	public static final SlowSwingModule SLOW_SWING = new SlowSwingModule();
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
	public static final SwordsModule SWORDS = new SwordsModule();
	public static final WeaponTrailModule WEAPON_TRAIL = new WeaponTrailModule();
	public static final CrystalModule CRYSTAL_LOOK = new CrystalModule();
	public static final ProjectileTrailModule PROJECTILE_TRAIL = new ProjectileTrailModule();
	public static final ItemPhysicsModule ITEM_PHYSICS = new ItemPhysicsModule();
	public static final EmoteModule EMOTES = new EmoteModule(false);
	public static final EmoteModule IDLE_EMOTE = new EmoteModule(true);
	public static final WalkStyleModule WALK_STYLE = new WalkStyleModule();
	public static final PlayerModelModule PLAYER_MODEL = new PlayerModelModule(false);
	public static final PlayerModelModule KORBLOX = new PlayerModelModule(true);
	public static final SkinModule SKIN_CHANGER = new SkinModule(false);
	public static final FlameHandsModule FLAME_HANDS = new FlameHandsModule();
	public static final EchoHandModule ECHO_HAND = new EchoHandModule();
	public static final OldHittingModule OLD_HITTING = new OldHittingModule();
	public static final SwordInspectModule SWORD_INSPECT = new SwordInspectModule();
	public static final LineGlyphsModule LINE_GLYPHS = new LineGlyphsModule();
	public static final CelestialWeatherModule CELESTIAL_WEATHER = new CelestialWeatherModule();
	public static final MapArtModule MAP_ART = new MapArtModule();
	public static final SwitchModule WAVING_FOLIAGE = new SwitchModule("waving_foliage", "Waving Foliage", Category.COSMETICS, "Blätter, Gras und Blumen bewegen sich im Wind.", true);
	public static final SwitchModule SELF_VISUALS = new SwitchModule("self_visuals", "SelfVisuals", Category.COSMETICS, "Deine eigene Figur leuchtet, wenn du sie von außen siehst.", false);

	/** In the order the menu shows them. */
	private static final List<Module> ALL = List.of(
			// Combat
			AURA, TRIGGER_BOT, AIM_ASSIST, AUTO_CLICKER, AUTO_TOTEM, AUTO_ARMOR, AUTO_WEAPON, SHIELD_BREAKER, W_TAP, AIM_LOCK, AUTO_CRYSTAL, ANCHOR_MACRO,
			CRYSTAL_OPTIMIZER, CRITICALS, REACH, ANTI_KNOCKBACK, JUMP_RESET, AUTO_BOW, AUTO_SHIELD, AUTO_GAP, AUTO_POT, AUTO_XP, AUTO_TRAP, MACE_SWAP,
			HOVER_TOTEM, AUTO_ANCHOR, SAFE_ANCHOR, CRYSTAL_MACRO, AUTO_HIT_CRYSTAL, OBSIDIAN_OPTIMIZER, AUTO_CART, CART_REFILL, AUTO_WEB, ANTI_TRAP,
			ANTI_WEB, CUSTOM_ROTATIONS, ELYTRA_MACE, LUNGE_SWAP, ROD_SWAP, KB_DISPLACEMENT, HIT_SELECT, IGNORE_NPCS,
			TOTEM_HIT, INVENTORY_TOTEM, TRIDENT_ASSIST, AUTO_HOTBAR, AGGRO_PEARL,
			// Rage
			HVH_MODE, RAGE_AURA, RAGE_STRAFE, SILENT_AIM, SPIN_BOT, TP_AURA, MACE_EXPLOIT, STUN_SLAM, D_TAP, TRIPLE_TAP, WEB_HIT, BOW_RAGE, BED_AURA, SURROUND, HOLE_FILLER, BACKTRACK, FAKE_LAG, BLINK, TICK_SHIFT, TIMER,
			HIT_BOXES, LONG_JUMP, SPIDER, CLICK_TP,
			// Movement
			AUTO_SPRINT, FLY, SPEED, STEP, INVENTORY_MOVE, ELYTRA_BOOST, PARKOUR, JESUS, BOAT_FLY, ENTITY_SPEED, AIR_STUCK, NULL_MOVE, AUTO_MLG,
			TARGET_STRAFE, ELYTRA_HELPER, ELYTRA_SWAP, WIND_HOP, PEARL_CATCH, CLUTCH, ELYTRA_MOTION, TRIDENT_BOOST, PERFECT_WIND,
			// Player
			AUTO_EAT, AUTO_TOOL, AUTO_RESPAWN, AUTO_RECONNECT, AUTO_DISCONNECT, AUTO_FARM, AUTO_FISH, NUKER, AUTO_TUNNEL, INV_CLEANER, REFILL, AIR_PLACE,
			COMMAND_MACRO, SPEED_MINE, BED_BREAKER, IGNORE_ENTITY, CLICK_ACTION, AUTO_CRAFTING, AUTO_DRAIN, AUTO_SNATCH, BUILD_RECORDER, PRINTER, ANTI_GHOST,
			RELOG,
			// Render
			ESP, ITEM_ESP, TRACERS, TRAJECTORIES, FULLBRIGHT, ZOOM, FREECAM, FREELOOK, REMOVALS, CROSSHAIR, BLOCK_OVERLAY, DEATH_POINT, NAMETAGS, PICTURE,
			HIT_IMPACT, MOTION_BLUR, SHADER_LIGHT, BLOCK_ESP, WAYPOINTS, LOGOUT_SPOTS, SOUND_ESP, TNT_TIMER, LIGHT_ESP, HOLE_ESP, CUSTOM_FOV, STRETCHED_RES, SMOOTH_CAMERA,
			CUSTOM_CHAT, HIDE_ARMOR, PEARL_PREDICTION, FIREWORK_SPOTS, CUSTOM_FLAME, NO_FLAME, HEAT_COLOR, SKIN_PROTECT, NO_EXPLOSIONS, NO_BLOCK_ROTATION,
			// World
			SKY, WORLD_PARTICLES, FOG, STORAGE_ESP, XRAY, SCAFFOLD, CHEST_STEALER, NO_WEATHER, TIME_CHANGER, WET_GROUND, SNOW_GROUND, DARK_GROUND, WORLD_COLOR,
			WATER_COLOR, REALISTIC_WATER, WEATHER_CHANGER, WEATHER_NOTIFIER,
			// Finder
			BASE_FINDER, NETHERITE_FINDER, SPAWNER_FINDER, AMETHYST_FINDER, ANCHOR_HUNTER, SUS_CHUNKS, MOTION_SCANNER, PLAYER_SCANNER, DEEP_PLAYERS,
			TRADER_FINDER, ELYTRA_FINDER, LOOT_ESP,
			// Bots
			SWORD_PVP, CRYSTAL_PVP, MACE_PVP, UHC_PVP, SMP_PVP, AUTO_MINE, AREA_MINER, ORE_MINER, TRAVEL, TREE_FARMER, AUTO_BUILDER, ELYTRA_PILOT, VILLAGER_TRADER, ITEM_BUYER, AUCTION_FLIPPER, AUTO_SELL,
			ORDER_DROPPER, BONE_DROPPER, SPAWNER_PROTECT, BASE_ALERT, AUTO_TPA, AUTO_PROMO,
			// Exploits
			NO_FALL, NO_SLOW, FAST_USE, NO_BREAK_DELAY, NO_JUMP_DELAY,
			// Misc
			QUICK_START, GUI_THEME, FRIENDS, AUTO_GG, FAKE_PLAYER, PERFORMANCE, NAME_PROTECT, FAKE_FRIENDS, FAKE_FPS, NAME_CHANGER, MENU_BACKGROUND, MUSIC, WORLD_LYRICS, BASS_BOOSTER,
			MENU_DEPTH, MINI_GAMES, DISCORD,
			// HUD
			INFO_BAR, ARRAY_LIST, KEYSTROKES, COORDINATES, FPS, CPS, CLOCK, SERVER_INFO, KEYBIND_LIST, POTIONS, ARMOR, TARGET_HUD, SPEED_DISPLAY, INVENTORY,
			SUPPLY, NEARBY, ARROWS, REGION_MAP, STAFF_LIST, BOT_STATUS, LAG_FINDER, CLICK_PULSE, ISLAND,
			// Cosmetics
			LOOK_PACK, SWORDS, SLASH_FX, SWORD_ORBIT, POWER_AURA, WEAPON_TRAIL, CRYSTAL_LOOK, PROJECTILE_TRAIL, ITEM_PHYSICS, CHINA_HAT, WINGS, CAPE, PET, HIT_PARTICLES, HIT_SOUNDS, DAMAGE_NUMBERS,
			KILL_EFFECT, TARGET_RING, TOTEM, JUMP_CIRCLES, TRAIL, HAND_GLOW, SLOW_SWING, VIEW_MODEL, SELF_VISUALS, WAVING_FOLIAGE, EMOTES, IDLE_EMOTE, WALK_STYLE,
			PLAYER_MODEL, KORBLOX, SKIN_CHANGER, FLAME_HANDS, ECHO_HAND, OLD_HITTING, SWORD_INSPECT, LINE_GLYPHS, CELESTIAL_WEATHER, MAP_ART);

	private static final List<HudModule> HUD = ALL.stream()
			.filter(HudModule.class::isInstance)
			.map(HudModule.class::cast)
			.toList();

	private static final List<Module> EFFECTS = ALL.stream().filter(WorldEffect.class::isInstance).toList();
	private static final List<Module> OVERLAYS = ALL.stream().filter(ScreenOverlay.class::isInstance).toList();
	private static final List<BotModule> BOTS = ALL.stream()
			.filter(BotModule.class::isInstance)
			.map(BotModule.class::cast)
			.toList();

	static {
		AURA.also("Kill Aura", "KillAura");
		SPIN_BOT.also("Spin Bot", "Spinbot", "AntiAim", "Jitter");
		MACE_EXPLOIT.also("MaceExploit", "Mace Exploit");
		D_TAP.also("Double Tap", "DTap", "Deetap");
		TRIPLE_TAP.also("Tripple Tap", "3 Tap");
		WEB_HIT.also("Cobweb Hit", "Durch Spinnweben schlagen", "NoWeb Hit");
		SLOW_SWING.also("Slow Swing", "Slow Animations", "Hit Animation");
		HVH_MODE.also("Hack vs Hack", "Rage Mode");
		RAGE_AURA.also("Multi Aura", "Silent Kill Aura");
		RAGE_STRAFE.also("Target Strafe", "Strafe", "Behind");
		AUTO_TOTEM.also("Offhand Totem");
		ESP.also("Entity ESP", "PlayerESP", "Chams", "Glow");
		TARGET_RING.also("Target ESP", "Target Ring", "Circle ESP", "Ghost ESP");
		MAP_ART.also("Larp Maparts");
		VIEW_MODEL.also("Animations", "Swing Animation");
		TOTEM.also("Totem Pop Effect");
		SHIELD_BREAKER.also("Auto Shield Disabler");
		SUS_CHUNKS.also("ChunkFinderV2", "SusChunkFinderV2", "Bloodhound");
		WORLD_PARTICLES.also("FireFly", "World Particles");
		WORLD_COLOR.also("CustomWorld");
		BLOCK_OVERLAY.also("Block Highlight");
		HAND_GLOW.also("HandShader", "Hand Glow");
		FAST_USE.also("Fast Place");
		SPEED_MINE.also("Fastbreak");
		CAPE.also("Capes Library", "Umhang");
		REFILL.also("Potion Refill");
		CUSTOM_FOV.also("FOVSlider");
		MENU_DEPTH.also("GUI Animation", "World Menu");
		INFO_BAR.also("Show HUD");
		MINI_GAMES.also("Armor Game", "Arrow Game", "Fishing Game", "Higher or Lower", "Horse Racing", "Even or Odd", "Paper");
		SWORD_PVP.also("PvP Bot");
		SKY.also("Sky Shader");
		WEAPON_TRAIL.also("Weapon Trail");
		SWORDS.also("Custom Swords");
		HIT_PARTICLES.also("Hit Particles", "HitFX");
		JUMP_CIRCLES.also("Jump Circles");
		TRAIL.also("Trails");
		PET.also("Crypto Pets");
		FRIENDS.also("Freunde");
		GUI_THEME.also("GUI Theme", "Hauptmenü", "Inventar Design", "Hotbar", "Custom GUI", "Font");
		WIND_HOP.also("Wind Hop");
		CRYSTAL_MACRO.also("Crystal Tap", "CrystalXIM");
		PEARL_CATCH.also("Pearl Catch");
		ELYTRA_PILOT.also("Elytra Pilot");
		AREA_MINER.also("Area Miner");
		KORBLOX.also("Headless");
		PROJECTILE_TRAIL.also("Pearl & Arrow Trail");
	}

	private Modules() {
	}

	public static List<Module> all() {
		return ALL;
	}

	/** All modules that draw something in the world. */
	public static List<Module> effects() {
		return EFFECTS;
	}

	/** All modules that draw something on the screen apart from the displays. */
	public static List<Module> overlays() {
		return OVERLAYS;
	}

	public static List<BotModule> bots() {
		return BOTS;
	}

	public static List<HudModule> hud() {
		return HUD;
	}

	/** Everything that is switched on and does something right now, without displays and helpers. */
	public static List<Module> active() {
		return ALL.stream()
				.filter(module -> module.isEnabled() && module.category() != Category.HUD && !module.worksWhileHeld() && module != FRIENDS
						&& module != IGNORE_NPCS && module != MENU_BACKGROUND && module != MENU_DEPTH && module != GUI_THEME)
				.toList();
	}
}
