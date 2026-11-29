package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Bow help: releases at full charge and can aim smoothly at the nearest enemy with lead and drop compensation. */
public class BowHelper extends Module {
	public final BoolSetting autoRelease = add(new BoolSetting("Release At Full Charge", true));
	public final BoolSetting aimAssist = add(new BoolSetting("Aim Assist", true));
	public final NumberSetting range = add(new NumberSetting("Aim Range", 40, 10, 80, 2));
	public final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 12, 2, 60, 1));
	public final BoolSetting includeMobs = add(new BoolSetting("Hostile Mobs", false));

	public BowHelper() {
		super("BowHelper", "Releases the bow at full charge and assists aim", Category.COMBAT);
		range.visibleWhen(() -> aimAssist.value);
		turnSpeed.visibleWhen(() -> aimAssist.value);
	}

	@Override
	public boolean persistEnabled() {
		return false;
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.screen != null || !p.isUsingItem() || ModuleManager.freecam.isEnabled()) {
			return;
		}
		if (!p.getUseItem().is(Items.BOW)) {
			return;
		}
		if (aimAssist.value) {
			LivingEntity t = CombatUtil.nearestTarget(mc, range.value, true, includeMobs.value);
			if (t != null && p.hasLineOfSight(t)) {
				double dist = p.distanceTo(t);
				double flight = Math.max(1.0, dist / 2.8); // ticks of flight at full draw (about 3 blocks per tick)
				Vec3 vel = t.position().subtract(new Vec3(t.xo, t.yo, t.zo));
				Vec3 aim = t.getBoundingBox().getCenter().add(vel.scale(flight));
				double drop = 0.5 * 0.05 * flight * flight * 1.6; // gravity drop over the flight
				aim = aim.add(0, drop, 0);
				CombatUtil.turn(p, CombatUtil.rotationsTo(p.getEyePosition(), aim), turnSpeed.f());
			}
		}
		if (autoRelease.value && p.getTicksUsingItem() >= 20) {
			mc.gameMode.releaseUsingItem(p);
		}
	}
}
