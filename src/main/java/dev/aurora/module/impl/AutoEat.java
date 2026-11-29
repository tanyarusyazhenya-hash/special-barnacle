package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats for you: golden apples when your health is low, normal food when you are hungry. */
public class AutoEat extends Module {
	public final BoolSetting gapples = add(new BoolSetting("Golden Apples When Hurt", true));
	public final NumberSetting healthBelow = add(new NumberSetting("Hurt Below Health", 10, 2, 19, 1));
	public final BoolSetting food = add(new BoolSetting("Eat When Hungry", true));
	public final NumberSetting hungerBelow = add(new NumberSetting("Hungry At (food points)", 14, 1, 19, 1));

	private boolean eating;
	private int prevSlot = -1;
	private int timeout;
	private int usedTicks;
	private String status = "Idle";

	public AutoEat() {
		super("AutoEat", "Eats golden apples when hurt and food when hungry", Category.UTILITY);
		healthBelow.visibleWhen(() -> gapples.value);
		hungerBelow.visibleWhen(() -> food.value);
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
		stop(Minecraft.getInstance());
	}

	private void stop(Minecraft mc) {
		if (eating && mc.player != null && prevSlot >= 0) {
			mc.player.getInventory().setSelectedSlot(prevSlot);
		}
		eating = false;
		prevSlot = -1;
		KeyMapping.setAll();
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.screen != null || !p.isAlive() || ModuleManager.freecam.isEnabled()) {
			return;
		}
		if (eating) {
			KeyMapping.setAll();
			mc.options.keyUse.setDown(true);
			if (p.isUsingItem()) {
				usedTicks++;
			}
			if ((usedTicks > 0 && !p.isUsingItem()) || --timeout <= 0) {
				stop(mc);
				status = "Idle";
			}
			return;
		}
		if (p.isUsingItem()) {
			return;
		}
		int slot = -1;
		if (gapples.value && p.getHealth() + p.getAbsorptionAmount() <= healthBelow.value) {
			slot = findHotbar(p, true);
			status = slot < 0 ? "No golden apples" : "Eating gapple";
		}
		if (slot < 0 && food.value && p.getFoodData().getFoodLevel() <= hungerBelow.value) {
			slot = findHotbar(p, false);
			status = slot < 0 ? "No food" : "Eating";
		}
		if (slot < 0) {
			return;
		}
		prevSlot = p.getInventory().getSelectedSlot();
		p.getInventory().setSelectedSlot(slot);
		mc.options.keyUse.setDown(true);
		eating = true;
		usedTicks = 0;
		timeout = 60;
	}

	private int findHotbar(LocalPlayer p, boolean gapple) {
		for (int i = 0; i < 9; i++) {
			ItemStack st = p.getInventory().getItem(i);
			boolean isGapple = st.is(Items.GOLDEN_APPLE) || st.is(Items.ENCHANTED_GOLDEN_APPLE);
			if (gapple ? isGapple : (st.has(DataComponents.FOOD) && !isGapple && !st.is(Items.ROTTEN_FLESH)
				&& !st.is(Items.SPIDER_EYE) && !st.is(Items.POISONOUS_POTATO) && !st.is(Items.PUFFERFISH)
				&& !st.is(Items.CHORUS_FRUIT))) {
				return i;
			}
		}
		return -1;
	}
}
