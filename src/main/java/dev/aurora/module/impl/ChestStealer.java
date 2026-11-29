package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;

/** When a chest, barrel or ender chest is open, takes all items from it one by one. */
public class ChestStealer extends Module {
	public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
	public final BoolSetting closeWhenDone = add(new BoolSetting("Close When Empty", true));

	private int timer;

	public ChestStealer() {
		super("ChestStealer", "Takes all items from the open chest", Category.UTILITY);
	}

	@Override
	public boolean persistEnabled() {
		return false;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null || mc.gameMode == null || !(mc.screen instanceof ContainerScreen cs)
			|| !(cs.getMenu() instanceof ChestMenu menu)) {
			timer = 0;
			return;
		}
		if (timer-- > 0) {
			return;
		}
		int size = menu.getRowCount() * 9;
		for (int i = 0; i < size; i++) {
			if (!menu.getSlot(i).getItem().isEmpty()) {
				mc.gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, mc.player);
				timer = delay.i();
				return;
			}
		}
		if (closeWhenDone.value) {
			mc.player.closeContainer();
		}
	}
}
