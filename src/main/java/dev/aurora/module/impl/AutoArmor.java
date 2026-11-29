package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Puts on the best armor from your inventory (by material, then durability). */
public class AutoArmor extends Module {
	public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 4, 1, 20, 1));
	public final BoolSetting keepElytra = add(new BoolSetting("Keep Elytra On", true));
	public final BoolSetting inventoryOnly = add(new BoolSetting("Only With Inventory Open", false));

	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private int timer;

	public AutoArmor() {
		super("AutoArmor", "Wears the best armor in your inventory", Category.UTILITY);
	}

	@Override
	public boolean persistEnabled() {
		return false;
	}

	private static double score(ItemStack st) {
		if (st.isEmpty()) {
			return -1;
		}
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		double tier = id.startsWith("netherite") ? 6 : id.startsWith("diamond") ? 5 : id.startsWith("iron") ? 4
			: id.startsWith("chainmail") ? 3.5 : id.startsWith("golden") ? 3 : id.startsWith("turtle") ? 2.5
			: id.startsWith("copper") ? 3.2 : id.startsWith("leather") ? 2 : 1;
		double dur = st.isDamageableItem() && st.getMaxDamage() > 0 ? 1.0 - (double) st.getDamageValue() / st.getMaxDamage() : 1.0;
		return tier + dur * 0.5;
	}

	private static EquipmentSlot slotOf(ItemStack st) {
		var eq = st.get(DataComponents.EQUIPPABLE);
		return eq == null ? null : eq.slot();
	}

	@Override
	public void onTick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || !p.isAlive()) {
			return;
		}
		if (inventoryOnly.value && !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)) {
			return;
		}
		if (timer-- > 0) {
			return;
		}
		for (int s = 0; s < SLOTS.length; s++) {
			EquipmentSlot slot = SLOTS[s];
			ItemStack worn = p.getItemBySlot(slot);
			if (keepElytra.value && worn.is(Items.ELYTRA)) {
				continue;
			}
			double best = score(worn);
			int bestSlot = -1;
			for (int i = 9; i <= 44; i++) {
				ItemStack st = p.inventoryMenu.getSlot(i).getItem();
				if (st.is(Items.ELYTRA) || slotOf(st) != slot) {
					continue;
				}
				double sc = score(st);
				if (sc > best + 0.01) {
					best = sc;
					bestSlot = i;
				}
			}
			if (bestSlot < 0) {
				continue;
			}
			int id = p.inventoryMenu.containerId;
			int armorSlot = 5 + s;
			if (worn.isEmpty()) {
				mc.gameMode.handleInventoryMouseClick(id, bestSlot, 0, ClickType.QUICK_MOVE, p);
			} else {
				mc.gameMode.handleInventoryMouseClick(id, bestSlot, 0, ClickType.PICKUP, p);
				mc.gameMode.handleInventoryMouseClick(id, armorSlot, 0, ClickType.PICKUP, p);
				mc.gameMode.handleInventoryMouseClick(id, bestSlot, 0, ClickType.PICKUP, p);
			}
			timer = delay.i();
			return;
		}
	}
}
