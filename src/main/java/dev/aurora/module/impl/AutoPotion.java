package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * Throws splash potions from the hotbar at your feet: Healing when your health is low, and optionally
 * Speed, Strength and Fire Resistance when you are missing them and an enemy is close. It looks
 * straight down for the throw and switches back to your item afterwards.
 */
public class AutoPotion extends Module {
	public final NumberSetting healthBelow = add(new NumberSetting("Heal Below Health", 10, 2, 19, 1));
	public final BoolSetting buffs = add(new BoolSetting("Throw Buff Potions", true));
	public final NumberSetting enemyRange = add(new NumberSetting("Buff Only If Enemy Within", 12, 4, 30, 1));
	public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 10, 3, 40, 1));

	private int cooldown;
	private int restoreSlot = -1;
	private int restoreIn;
	private String status = "Idle";

	public AutoPotion() {
		super("AutoPotion", "Throws healing and buff splash potions at your feet", Category.COMBAT);
		enemyRange.visibleWhen(() -> buffs.value);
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
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.level == null || mc.screen != null || !p.isAlive()
			|| ModuleManager.freecam.isEnabled()) {
			return;
		}
		if (restoreSlot >= 0 && --restoreIn <= 0) {
			p.getInventory().setSelectedSlot(restoreSlot);
			restoreSlot = -1;
		}
		if (cooldown-- > 0) {
			return;
		}
		boolean low = p.getHealth() + p.getAbsorptionAmount() <= healthBelow.value;
		int slot = -1;
		if (low) {
			slot = find(p, true, false);
			status = slot < 0 ? "No healing potions" : "Healing";
		}
		if (slot < 0 && buffs.value && CombatUtil.nearestTarget(mc, enemyRange.value, true, false) != null) {
			slot = find(p, false, true);
			if (slot >= 0) {
				status = "Buff";
			}
		}
		if (slot < 0) {
			if (!low) {
				status = "Idle";
			}
			return;
		}
		int prev = p.getInventory().getSelectedSlot();
		p.getInventory().setSelectedSlot(slot);
		p.setXRot(90f);
		mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
		p.swing(InteractionHand.MAIN_HAND);
		restoreSlot = prev;
		restoreIn = 2;
		cooldown = delay.i();
	}

	/** Hotbar slot with a splash potion that heals (heal) or gives a buff we do not have (buff). */
	private int find(LocalPlayer p, boolean heal, boolean buff) {
		for (int i = 0; i < 9; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.is(Items.SPLASH_POTION)) {
				continue;
			}
			PotionContents pc = st.get(DataComponents.POTION_CONTENTS);
			if (pc == null) {
				continue;
			}
			for (MobEffectInstance e : pc.getAllEffects()) {
				if (heal && e.getEffect().is(MobEffects.INSTANT_HEALTH)) {
					return i;
				}
				if (buff && ((e.getEffect().is(MobEffects.SPEED) && !p.hasEffect(MobEffects.SPEED))
					|| (e.getEffect().is(MobEffects.STRENGTH) && !p.hasEffect(MobEffects.STRENGTH))
					|| (e.getEffect().is(MobEffects.FIRE_RESISTANCE) && !p.hasEffect(MobEffects.FIRE_RESISTANCE)))) {
					return i;
				}
			}
		}
		return -1;
	}
}
