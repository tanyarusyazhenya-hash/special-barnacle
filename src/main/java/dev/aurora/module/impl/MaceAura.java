package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.ModeSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.CombatUtil;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mace smash attacks. The mace deals more damage the further you fall, so this module first gets you
 * up in the air, then holds the mace, turns toward the target while you come down and hits it once
 * you are falling and in reach.
 * <p>
 * Launch: Wind Charge (throws one at your feet, needs wind charges in the hotbar) or None (you get
 * the height yourself, for example by falling from a ledge). It presses your forward key while
 * airborne to drift toward the target. Friends and group members are never hit. Off by default every
 * launch. Many servers ban this; it is not tested against any anti-cheat.
 */
public class MaceAura extends Module implements dev.aurora.render.EspProvider, dev.aurora.render.LineProvider {
	public final BoolSetting showBox = add(new BoolSetting("Target Box", true));
	public final BoolSetting showTracer = add(new BoolSetting("Target Tracer", true));
	public final BoolSetting showRing = add(new BoolSetting("Attack Range Ring", true));
	public final BoolSetting showFall = add(new BoolSetting("Fall Height Marker", true));
	public final ModeSetting colorMode = add(dev.aurora.util.VisualColor.mode());
	public final dev.aurora.setting.ColorSetting staticColor = add(new dev.aurora.setting.ColorSetting("Static Color", 0xFF4D4D));
	private LivingEntity shown;
	private long shownAt;

	public final ModeSetting launch = add(new ModeSetting("Launch", "Wind Charge", "Wind Charge", "Elytra", "None"));
	public final BoolSetting players = add(new BoolSetting("Players", true));
	public final BoolSetting hostile = add(new BoolSetting("Hostile Mobs", false));
	public final NumberSetting range = add(new NumberSetting("Attack Range", 3.0, 2.0, 5.0, 0.1));
	public final NumberSetting launchRange = add(new NumberSetting("Launch Range", 4, 2, 12, 1));
	public final NumberSetting climbHeight = add(new NumberSetting("Elytra Climb Height", 20, 8, 100, 2));
	public final ModeSetting priority = add(new ModeSetting("Target Priority", "Closest", "Closest", "Lowest Health",
		"Lowest Armor", "No Shield"));
	public final BoolSetting combo = add(new BoolSetting("Combo Mode", true));
	public final BoolSetting focusPopped = add(new BoolSetting("Focus Popped Target", true));
	public final NumberSetting focusTime = add(new NumberSetting("Focus Time (s)", 15, 3, 60, 1));
	public final ModeSetting profile = add(new ModeSetting("Anti-Cheat Profile", "Legit", "Off", "Legit", "Strict"));
	public final BoolSetting lookAround = new BoolSetting("Look Around Before Dive", false);
	public final BoolSetting wearChest = add(new BoolSetting("Wear Chestplate In Air", true));
	public final NumberSetting stunHits = add(new NumberSetting("Stun Combo Hits", 3, 1, 5, 1));
	public final BoolSetting stunSlam = add(new BoolSetting("Stun Slam (axe vs shield)", true));
	public final BoolSetting swapChest = add(new BoolSetting("Swap Chestplate For Hit", true));
	public final NumberSetting minFall = add(new NumberSetting("Min Fall Distance", 2.5, 1.5, 20, 0.5));
	public final NumberSetting launchDelay = add(new NumberSetting("Launch Delay (ticks)", 20, 5, 60, 1));
	public final BoolSetting driftToTarget = add(new BoolSetting("Drift To Target", true));
	public final BoolSetting autoSwitch = add(new BoolSetting("Auto Switch Items", true));
	public final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 30, 10, 180, 5));
	public final NumberSetting aimNoise = add(new NumberSetting("Aim Noise (deg)", 0.5, 0.0, 3.0, 0.1));
	public final BoolSetting groundAttack = add(new BoolSetting("Attack On Ground", true));
	public final BoolSetting requireCrosshair = add(new BoolSetting("Require Crosshair On Hitbox", true));
	public final BoolSetting randomDelay = add(new BoolSetting("Random Attack Delay", true));

	private int launchCooldown;
	private int attackDelay;
	private String status = "Idle";

	public MaceAura() {
		super("MaceAura", "Launches up and smashes targets with the mace", Category.COMBAT);
		staticColor.visibleWhen(() -> colorMode.is("Static"));
		launchRange.visibleWhen(() -> launch.is("Wind Charge"));
		launchDelay.visibleWhen(() -> launch.is("Wind Charge"));
		focusTime.visibleWhen(() -> focusPopped.value);
		stunHits.visibleWhen(() -> stunSlam.value);
		wearChest.visibleWhen(() -> !launch.is("Elytra"));
		climbHeight.visibleWhen(() -> launch.is("Elytra"));
		swapChest.visibleWhen(() -> launch.is("Elytra"));
		minFall.visibleWhen(() -> !launch.is("Elytra"));
		driftToTarget.visibleWhen(() -> !launch.is("Elytra"));
	}

	@Override
	public boolean persistEnabled() {
		return false;
	}

	@Override
	public String info() {
		return status;
	}

	@Override
	protected void onDisable() {
		if (swapped) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && mc.gameMode != null) {
				swapArmor(mc, mc.player, elytraSlot);
			}
			swapped = false;
		}
		KeyMapping.setAll();
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.level == null || mc.screen != null || !p.isAlive()
			|| ModuleManager.freecam.isEnabled()) {
			return;
		}
		if (launchCooldown > 0) {
			launchCooldown--;
		}
		if (attackDelay > 0) {
			attackDelay--;
		}
		if (++popTick % 4 == 0) {
			trackPops(mc);
		}
		double scan = launch.is("Elytra") ? 48 : Math.max(range.value, launch.is("Wind Charge") ? launchRange.value : range.value) + 2;
		List<LivingEntity> list = CombatUtil.targets(mc, scan, players.value, hostile.value, false, true);
		if (list.isEmpty()) {
			status = "No target";
			return;
		}
		if (comboTarget != null && list.stream().noneMatch(e -> e.getUUID().equals(comboTarget))) {
			comboTarget = null;
		}
		list.sort(Comparator.comparingDouble(e -> CombatUtil.reach(p, e)));
		switch (priority.get()) {
			case "Lowest Health" -> list.sort(Comparator.comparingDouble(e -> e.getHealth() + e.getAbsorptionAmount()));
			case "Lowest Armor" -> list.sort(Comparator.comparingDouble(e -> e.getArmorValue()));
			case "No Shield" -> list.sort(Comparator.comparingInt((LivingEntity e) -> e.isBlocking() ? 1 : 0)
				.thenComparingDouble(e -> CombatUtil.reach(p, e)));
			default -> { }
		}
		LivingEntity target = list.get(0);
		shown = target;
		shownAt = System.currentTimeMillis();
		if (combo.value && comboTarget != null) {
			for (LivingEntity e : list) {
				if (e.getUUID().equals(comboTarget)) {
					target = e;
					break;
				}
			}
		}
		if (focusPopped.value) {
			for (LivingEntity e : list) {
				Long t = popped.get(e.getUUID());
				if (t != null && System.currentTimeMillis() - t < focusTime.value * 1000) {
					target = e;
					break;
				}
			}
		}

		if (CombatUtil.findHotbar(p, Items.MACE) < 0 && !p.getMainHandItem().is(Items.MACE)) {
			status = "No mace in hotbar";
			return;
		}

		if (stunBurst > 0) {
			if (stunGap > 0) {
				stunGap--;
				return;
			}
			if (CombatUtil.reach(p, target) <= range.value) {
				int slot = CombatUtil.findHotbar(p, Items.MACE);
				if (slot >= 0) {
					p.getInventory().setSelectedSlot(slot);
				}
				aim(p, CombatUtil.rotationsTo(p.getEyePosition(), target.getBoundingBox().getCenter()));
				mc.gameMode.attack(p, target);
				p.swing(InteractionHand.MAIN_HAND);
				stunBurst--;
				stunGap = profile.is("Off") ? 1 : 2;
				status = "Stun combo";
				return;
			}
			stunBurst = 0;
		}
		if (launch.is("Elytra")) {
			elytra(mc, p, target);
			return;
		}
		boolean grounded = p.onGround() && !p.isInWater();
		if (grounded) {
			chestChecked = false;
			airTicks = 0;
			aimFail = 0;
			if (!launch.is("Wind Charge")) {
				status = "Waiting to fall";
				groundHit(mc, p, target);
				return;
			}
			if (CombatUtil.reach(p, target) > launchRange.value) {
				status = "Target too far";
				return;
			}
			if (driftToTarget.value && CombatUtil.reach(p, target) > 2.2 && approachTicks < 40) {
				// walk up close first: the wind charge only lifts you straight up, so launching from far away never reaches the target
				approachTicks++;
				walkToward(mc, p, target, 0);
				aim(p, CombatUtil.rotationsTo(p.getEyePosition(), target.getBoundingBox().getCenter()));
				status = "Approaching";
				return;
			}
			if (launchCooldown > 0) {
				status = "Launch cooldown";
				return;
			}
			if (CombatUtil.findHotbar(p, Items.WIND_CHARGE) < 0 && !p.getOffhandItem().is(Items.WIND_CHARGE)) {
				status = "No wind charges";
				groundHit(mc, p, target);
				return;
			}
			InteractionHand hand = CombatUtil.holdItem(p, Items.WIND_CHARGE, autoSwitch.value);
			if (hand == null) {
				status = "Hold wind charge";
				return;
			}
			p.setXRot(90f);
			mc.gameMode.useItem(p, hand);
			p.swing(hand);
			launchCooldown = launchDelay.i();
			approachTicks = 0;
			airTicks = 0;
			aimFail = 0;
			status = "Launching";
			return;
		}

		// airborne
		if (!p.getMainHandItem().is(Items.MACE)) {
			int slot = CombatUtil.findHotbar(p, Items.MACE);
			if (slot < 0 || !autoSwitch.value) {
				status = "Hold the mace";
				return;
			}
			p.getInventory().setSelectedSlot(slot);
		}
		if (wearChest.value && !chestChecked) {
			chestChecked = true;
			if (p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
				int cs = findChestplate(p);
				if (cs >= 0) {
					swapArmor(mc, p, cs);
					status = "Chestplate on";
					return;
				}
			}
		}
		if (lookAround.value && !canSee(mc, p, target)) {
			scanAround(p);
			status = "Looking around";
			return;
		}
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		Vec3 eye = p.getEyePosition();
		AABB box = target.getBoundingBox();
		float[] rot = CombatUtil.rotationsTo(eye, box.getCenter());
		rot[0] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		rot[1] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		aim(p, rot);

		airTicks++;
		if (driftToTarget.value) {
			walkToward(mc, p, target, 4);
		}

		boolean falling = p.getDeltaMovement().y < -0.05;
		if (!falling) {
			status = "Rising";
			return;
		}
		if (p.fallDistance < minFall.value) {
			status = "Falling (" + String.format("%.1f", p.fallDistance) + ")";
			return;
		}
		if (CombatUtil.reach(p, target) > range.value) {
			status = "Falling, out of reach";
			return;
		}
		if (requireCrosshair.value) {
			Optional<Vec3> hit = box.inflate(0.3).clip(eye, eye.add(p.getLookAngle().scale(range.value + 0.5)));
			if (hit.isEmpty() && ++aimFail < 6) {
				status = "Aiming";
				return;
			}
		}
		if (attackDelay > 0) {
			return;
		}
		if (skipSwing()) {
			attackDelay = 2;
			return;
		}
		if (stunFirst(mc, p, target)) {
			return;
		}
		mc.gameMode.attack(p, target);
		p.swing(InteractionHand.MAIN_HAND);
		attackDelay = randomDelay.value || !profile.is("Off") ? 2 + rnd.nextInt(3) : 0;
		status = "Smash!";
		afterHit(target);
	}

	private int rocketCd;
	private boolean jumpPulse;
	private boolean diving;

	/**
	 * Elytra mode: jump, open the elytra, climb with fireworks until Elytra Climb Height above the
	 * target, then dive onto it with the mace. Needs an elytra worn, fireworks and a mace in the hotbar.
	 * The smash bonus depends on how the server counts fall distance while gliding.
	 */
	private void elytra(Minecraft mc, LocalPlayer p, LivingEntity target) {
		KeyMapping.setAll();
		if (swapped) {
			swappedHit(mc, p, target);
			return;
		}
		if (!p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
			status = "Wear an elytra";
			return;
		}
		if (rocketCd > 0) {
			rocketCd--;
		}
		if (!p.isFallFlying()) {
			diving = false;
			if (p.onGround()) {
				mc.options.keyJump.setDown(true);
				status = "Taking off";
			} else if (p.getDeltaMovement().y < 0 && !p.isInWater()) {
				jumpPulse = !jumpPulse;
				if (jumpPulse) {
					mc.options.keyJump.setDown(true);
				}
				status = "Opening elytra";
			}
			return;
		}
		Vec3 eye = p.getEyePosition();
		AABB box = target.getBoundingBox();
		double dist = CombatUtil.reach(p, target);
		if (p.getY() >= target.getY() + climbHeight.value) {
			diving = true;
		}
		if (!diving) {
			float[] rot = CombatUtil.rotationsTo(eye, box.getCenter());
			rot[1] = -55f;
			aim(p, rot);
			if (rocketCd <= 0) {
				InteractionHand hand = CombatUtil.holdItem(p, Items.FIREWORK_ROCKET, autoSwitch.value);
				if (hand == null) {
					status = "No fireworks";
					return;
				}
				mc.gameMode.useItem(p, hand);
				p.swing(hand);
				rocketCd = 22;
			}
			status = "Climbing";
			return;
		}
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		float[] rot = CombatUtil.rotationsTo(eye, box.getCenter());
		rot[0] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		rot[1] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		aimFast(p, rot);
		status = "Diving";
		// the mace cannot smash while gliding, so the chestplate goes on only just before impact (keeps the dive speed)
		if (swapChest.value && dist <= 10) {
			int cs = findChestplate(p);
			if (cs >= 0) {
				swapArmor(mc, p, cs);
				swapped = true;
				elytraSlot = cs;
				swapTicks = 0;
				status = "Chestplate on";
				return;
			}
			status = "No chestplate in hotbar";
		}
		if (dist > 14) {
			return;
		}
		if (!p.getMainHandItem().is(Items.MACE)) {
			int slot = CombatUtil.findHotbar(p, Items.MACE);
			if (slot < 0 || !autoSwitch.value) {
				status = "Hold the mace";
				return;
			}
			p.getInventory().setSelectedSlot(slot);
		}
		if (dist > range.value || attackDelay > 0) {
			return;
		}
		if ((requireCrosshair.value || profile.is("Strict")) && box.inflate(0.3).clip(eye, eye.add(p.getLookAngle().scale(range.value + 0.5))).isEmpty() && ++aimFail < 4) {
			return;
		}
		if (skipSwing()) {
			attackDelay = 2;
			return;
		}
		if (stunFirst(mc, p, target)) {
			return;
		}
		mc.gameMode.attack(p, target);
		p.swing(InteractionHand.MAIN_HAND);
		attackDelay = randomDelay.value || !profile.is("Off") ? 2 + rnd.nextInt(3) : 0;
		aimFail = 0;
		diving = false;
		status = "Smash!";
		afterHit(target);
	}

	/** Eased turning: covers part of the remaining angle each tick, capped by Turn Speed, so aim never snaps. */
	private final dev.aurora.util.Aim aimer = new dev.aurora.util.Aim();

	/** Faster turning for dives, where the target closes in at gliding speed. */
	private void aimFast(LocalPlayer p, float[] rot) {
		if (profile.is("Off")) {
			aim(p, rot);
			return;
		}
		aimer.turn(p, rot, Math.max(turnSpeed.f() * 2f, 60f) * (profile.is("Strict") ? 0.8f : 1f), true);
	}

	private void aim(LocalPlayer p, float[] rot) {
		float cap = turnSpeed.f() * (profile.is("Strict") ? 0.7f : 1f);
		if (profile.is("Off")) {
			float dy = net.minecraft.util.Mth.wrapDegrees(rot[0] - p.getYRot());
			float dp = rot[1] - p.getXRot();
			p.setYRot(p.getYRot() + net.minecraft.util.Mth.clamp(dy * 0.4f, -cap, cap));
			p.setXRot(net.minecraft.util.Mth.clamp(p.getXRot() + net.minecraft.util.Mth.clamp(dp * 0.4f, -cap, cap), -90f, 90f));
			return;
		}
		aimer.turn(p, rot, cap, true);
	}

	/** Legit / Strict: a small chance to skip a swing, so hits are not perfectly regular. */
	private boolean skipSwing() {
		double chance = profile.is("Strict") ? 0.04 : profile.is("Legit") ? 0.02 : 0.0;
		return chance > 0 && ThreadLocalRandom.current().nextDouble() < chance;
	}

	/** Stun slam: a target that is blocking with a shield gets an axe hit first (it disables the shield), the mace follows. */
	private boolean stunFirst(Minecraft mc, LocalPlayer p, LivingEntity target) {
		if (!stunSlam.value || !(target instanceof net.minecraft.world.entity.player.Player pl) || !pl.isBlocking()) {
			return false;
		}
		for (int i = 0; i < 9; i++) {
			if (p.getInventory().getItem(i).is(ItemTags.AXES)) {
				p.getInventory().setSelectedSlot(i);
				mc.gameMode.attack(p, target);
				p.swing(InteractionHand.MAIN_HAND);
				attackDelay = 1;
				stunBurst = stunHits.i();
				stunGap = 1;
				status = "Stun!";
				return true;
			}
		}
		return false;
	}

	private final java.util.Map<java.util.UUID, Long> popped = new java.util.HashMap<>();
	private final java.util.Set<java.util.UUID> poppedNow = new java.util.HashSet<>();

	/** Notes players whose totem just popped (Regeneration II + Absorption appear), same guess as PopCounter. */
	private void trackPops(Minecraft mc) {
		popped.values().removeIf(t -> System.currentTimeMillis() - t > 60000);
		for (net.minecraft.world.entity.player.Player pl : mc.level.players()) {
			if (pl == mc.player) {
				continue;
			}
			var regen = pl.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
			boolean totemLike = regen != null && regen.getAmplifier() == 1 && regen.getDuration() >= 860
				&& pl.getEffect(net.minecraft.world.effect.MobEffects.ABSORPTION) != null;
			if (totemLike && poppedNow.add(pl.getUUID())) {
				popped.put(pl.getUUID(), System.currentTimeMillis());
			} else if (!totemLike && (regen == null || regen.getDuration() < 800)) {
				poppedNow.remove(pl.getUUID());
			}
		}
	}

	/** Combo Mode: keep hitting the same target and relaunch quickly until it dies or leaves. */
	private void afterHit(LivingEntity target) {
		if (!combo.value) {
			return;
		}
		comboTarget = target.getUUID();
		launchCooldown = Math.min(launchCooldown, 5);
	}

	private int stunBurst;
	private int stunGap;
	private boolean chestChecked;
	private int approachTicks;
	private int airTicks;
	private int aimFail;

	/** Presses forward and sprint toward where the target will be in {@code lead} ticks. */
	private void walkToward(Minecraft mc, LocalPlayer p, LivingEntity target, int lead) {
		KeyMapping.setAll();
		Vec3 v = target.getDeltaMovement();
		double dx = target.getX() + v.x * lead - p.getX();
		double dz = target.getZ() + v.z * lead - p.getZ();
		if (Math.hypot(dx, dz) > 0.5) {
			float want = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
			p.setYRot(p.getYRot() + net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(want - p.getYRot()), -40f, 40f));
			mc.options.keyUp.setDown(true);
			mc.options.keySprint.setDown(true);
		}
	}
	private int popTick;
	private java.util.UUID comboTarget;
	private boolean swapped;
	private int elytraSlot;
	private int swapTicks;

	private static int findChestplate(LocalPlayer p) {
		for (int i = 0; i < 9; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (st.is(ItemTags.CHEST_ARMOR) && !st.is(Items.ELYTRA)) {
				return i;
			}
		}
		return -1;
	}

	/** Swaps the worn chest item with a hotbar slot (the hotkey swap of the inventory screen). */
	private void swapArmor(Minecraft mc, LocalPlayer p, int hotbar) {
		mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, 6, hotbar, ClickType.SWAP, p);
	}

	private boolean canSee(Minecraft mc, LocalPlayer p, LivingEntity t) {
		Vec3 eye = p.getEyePosition();
		Vec3 to = t.getBoundingBox().getCenter();
		return mc.level.clip(new net.minecraft.world.level.ClipContext(eye, to,
			net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p))
			.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
	}

	/** Turns the head around and a little downward, like looking for the enemy. */
	private void scanAround(LocalPlayer p) {
		p.setYRot(p.getYRot() + turnSpeed.f() * 0.6f);
		p.setXRot(net.minecraft.util.Mth.lerp(0.2f, p.getXRot(), 25f));
	}

	/**
	 * The chestplate is on (the elytra is off, so gliding has ended and the mace can smash): look around
	 * for the target, and once it is seen dive onto it and hit. The elytra goes back on after the hit, or
	 * when the fall gets too long to be safe.
	 */
	private void swappedHit(Minecraft mc, LocalPlayer p, LivingEntity target) {
		swapTicks++;
		Vec3 eye = p.getEyePosition();
		AABB box = target.getBoundingBox();
		double dist = CombatUtil.reach(p, target);
		boolean done = false;
		boolean sees = canSee(mc, p, target);
		KeyMapping.setAll();
		if (lookAround.value && !sees) {
			scanAround(p);
			status = "Looking around";
		} else {
			aimFast(p, CombatUtil.rotationsTo(eye, box.getCenter()));
			if (driftToTarget.value) {
				walkToward(mc, p, target, 3);
			}
			status = "Diving";
			if (swapTicks >= 2 && dist <= range.value) {
				int slot = CombatUtil.findHotbar(p, Items.MACE);
				if (slot >= 0) {
					p.getInventory().setSelectedSlot(slot);
				}
				if (p.getMainHandItem().is(Items.MACE)) {
					if (skipSwing()) {
						attackDelay = 2;
						return;
					}
					if (stunFirst(mc, p, target)) {
						return;
					}
					mc.gameMode.attack(p, target);
					p.swing(InteractionHand.MAIN_HAND);
					status = "Smash!";
					afterHit(target);
					done = true;
				}
			}
		}
		if (done || p.fallDistance > 12 || p.onGround() || swapTicks > 80) {
			swapArmor(mc, p, elytraSlot);
			swapped = false;
			diving = false;
			rocketCd = 6;
			if (!done) {
				status = "Missed, elytra back on";
			}
		}
	}

	/** Plain mace hit when you are on the ground (no smash bonus, but it still hits). */
	private void groundHit(Minecraft mc, LocalPlayer p, LivingEntity target) {
		if (!groundAttack.value || CombatUtil.reach(p, target) > range.value) {
			return;
		}
		if (!p.getMainHandItem().is(Items.MACE)) {
			int slot = CombatUtil.findHotbar(p, Items.MACE);
			if (slot < 0 || !autoSwitch.value) {
				return;
			}
			p.getInventory().setSelectedSlot(slot);
		}
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		float[] rot = CombatUtil.rotationsTo(p.getEyePosition(), target.getBoundingBox().getCenter());
		rot[0] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		rot[1] += (float) ((rnd.nextDouble() - 0.5) * 2.0 * Math.max(aimNoise.value, profile.is("Off") ? 0.0 : 0.4));
		aim(p, rot);
		if (requireCrosshair.value) {
			Vec3 eye = p.getEyePosition();
			if (target.getBoundingBox().clip(eye, eye.add(p.getLookAngle().scale(range.value))).isEmpty()) {
				return;
			}
		}
		if (attackDelay > 0 || p.getAttackStrengthScale(0.5f) < 0.92f) {
			return;
		}
		if (skipSwing()) {
			attackDelay = 2;
			return;
		}
		if (stunFirst(mc, p, target)) {
			return;
		}
		mc.gameMode.attack(p, target);
		p.swing(InteractionHand.MAIN_HAND);
		attackDelay = randomDelay.value || !profile.is("Off") ? 2 + rnd.nextInt(3) : 0;
		status = "Hit";
	}

	private LivingEntity visible() {
		LivingEntity t = shown;
		if (t == null || !t.isAlive() || System.currentTimeMillis() - shownAt > 600) {
			return null;
		}
		return t;
	}

	private int color(float t) {
		return dev.aurora.util.VisualColor.pick(colorMode, staticColor, t);
	}

	/** Target position interpolated between ticks so the visuals do not stutter. */
	private Vec3 lerpPos(LivingEntity e, float partial) {
		return new Vec3(net.minecraft.util.Mth.lerp(partial, e.xo, e.getX()),
			net.minecraft.util.Mth.lerp(partial, e.yo, e.getY()),
			net.minecraft.util.Mth.lerp(partial, e.zo, e.getZ()));
	}

	@Override
	public void collect(List<dev.aurora.render.EspBox> out) {
		Minecraft mc = Minecraft.getInstance();
		LivingEntity t = visible();
		if (t == null || mc.player == null || !showBox.value) {
			return;
		}
		// the box turns green when the target is in attack reach
		boolean inReach = CombatUtil.reach(mc.player, t) <= range.value;
		int rgb = inReach ? 0x55FF55 : color(0f);
		out.add(new dev.aurora.render.EspBox(t.getBoundingBox().inflate(0.05), rgb, 0.9f, inReach ? 0.25f : 0.12f, 2f, 2, true));
	}

	@Override
	public void collectLines(List<dev.aurora.render.EspLine> out, Vec3 start) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		LivingEntity t = visible();
		if (p == null || t == null) {
			return;
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 tp = lerpPos(t, partial);
		if (showTracer.value) {
			out.add(new dev.aurora.render.EspLine(start, tp.add(0, t.getBbHeight() * 0.5, 0), color(0.3f), 0.8f, 1.5f, true));
		}
		if (showRing.value) {
			double r = range.value;
			int seg = 40;
			for (int i = 0; i < seg; i++) {
				double a1 = i * Math.PI * 2 / seg;
				double a2 = (i + 1) * Math.PI * 2 / seg;
				Vec3 c = tp.add(0, 0.05, 0);
				out.add(new dev.aurora.render.EspLine(c.add(Math.cos(a1) * r, 0, Math.sin(a1) * r),
					c.add(Math.cos(a2) * r, 0, Math.sin(a2) * r), color(i / (float) seg), 0.7f, 1.5f, true));
			}
		}
		if (showFall.value && p.fallDistance > 1.0f) {
			// vertical line from where the fall started down to you, so you can see the smash height
			Vec3 pp = lerpPos(p, partial);
			Vec3 top = pp.add(0, p.fallDistance, 0);
			out.add(new dev.aurora.render.EspLine(top, pp, 0xFFC93C, 0.9f, 2f, true));
			out.add(new dev.aurora.render.EspLine(top.add(-0.3, 0, 0), top.add(0.3, 0, 0), 0xFFC93C, 0.9f, 2f, true));
			out.add(new dev.aurora.render.EspLine(top.add(0, 0, -0.3), top.add(0, 0, 0.3), 0xFFC93C, 0.9f, 2f, true));
		}
	}
}
