package dev.aurora.module;

import dev.aurora.setting.BindSetting;
import dev.aurora.setting.Setting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting> settings = new ArrayList<>();

	/** Toggle key. Added to the settings list by ModuleManager for modules that can be toggled. */
	public final BindSetting bind = new BindSetting();
	public boolean keyWasDown;

	private boolean enabled;

	// GUI state
	public boolean expanded;
	public float expandAnim;
	public float enableAnim;
	public float hoverAnim;

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public <T extends Setting> T add(T setting) {
		settings.add(setting);
		return setting;
	}

	/** Modules like Interface are always on and only expose settings. */
	public boolean hasToggle() {
		return true;
	}

	/** Modules with temporary side effects (like Zoom) should start disabled every launch. */
	public boolean persistEnabled() {
		return true;
	}

	/** If true the module is on only while its bind is held, instead of toggling. */
	public boolean holdToActivate() {
		return false;
	}

	/** Whether this module appears in the HUD module list when enabled. */
	public boolean showInList() {
		return hasToggle();
	}

	/** Short extra text shown next to the name in the HUD module list (e.g. the current mode). */
	public String info() {
		return null;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		enableAnim = value ? 1f : 0f;
		dev.aurora.hud.Notifications.moduleToggled(this, value);
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	protected void onEnable() {}

	protected void onDisable() {}

	public void onTick(Minecraft mc) {}
}
