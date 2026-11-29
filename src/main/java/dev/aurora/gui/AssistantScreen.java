package dev.aurora.gui;

import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.util.ColorUtil;
import dev.aurora.util.GuiUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Chat window of the built-in helper (see Assistant): explains modules and settings and recommends modules. */
public class AssistantScreen extends Screen {
	private static final int W = 420;
	private static final int H = 270;
	private static final int TB = 26;

	private record Msg(boolean user, String text) {}

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private static final List<Msg> HISTORY = new ArrayList<>();

	private final Screen parent;
	private final Module focus;
	private final List<Hit> hits = new ArrayList<>();
	private final StringBuilder input = new StringBuilder();
	private int scroll;
	private boolean stick = true;

	public AssistantScreen(Screen parent, Module focus, boolean explainFocus) {
		super(Component.literal("Assistant"));
		this.parent = parent;
		this.focus = focus;
		if (HISTORY.isEmpty()) {
			HISTORY.add(new Msg(false, "Привет! Я помощник Aurora. Спроси, что делает модуль или настройка, или что включить для цели (пвп, поиск баз, руды, фпс). Я отвечаю офлайн по базе знаний клиента, я не нейросеть."));
		}
		if (explainFocus && focus != null) {
			ask("Что делает " + focus.name + "?");
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	private int c(int rgb, float a) {
		return ColorUtil.argb(rgb, a);
	}

	private void ask(String q) {
		HISTORY.add(new Msg(true, q));
		HISTORY.add(new Msg(false, Assistant.answer(q, focus)));
		stick = true;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		hits.clear();
		Font font = minecraft.font;
		int accent = ModuleManager.ui.accent();
		g.fill(0, 0, width, height, c(0x000000, 0.5f));
		int x0 = (width - W) / 2;
		int y0 = (height - H) / 2;
		for (int i = 4; i >= 1; i--) {
			GuiUtil.rrect(g, x0 - i * 2, y0 - i * 2, W + i * 4, H + i * 4, 10 + i * 2, c(accent, 0.025f * (5 - i)));
		}
		GuiUtil.rrect(g, x0 - 1, y0 - 1, W + 2, H + 2, 11, c(accent, 0.42f));
		GuiUtil.rrect(g, x0, y0, W, H, 10, c(0x0A0A0D, 0.97f));
		GuiUtil.rrect(g, x0, y0, W, TB, 10, c(0x101013, 1f));
		g.fill(x0, y0 + TB - 10, x0 + W, y0 + TB, c(0x101013, 1f));
		g.drawString(font, "Assistant", x0 + 12, y0 + 9, c(0xFFFFFF, 1f), false);
		g.drawString(font, "offline helper", x0 + 12 + font.width("Assistant") + 8, y0 + 9, c(0x7A7A84, 1f), false);
		boolean hoverBack = mx >= x0 + W - 58 && mx < x0 + W - 6 && my >= y0 + 5 && my < y0 + 21;
		GuiUtil.rrect(g, x0 + W - 58, y0 + 5, 52, 16, 6, c(accent, hoverBack ? 0.35f : 0.18f));
		g.drawString(font, "Back", x0 + W - 32 - font.width("Back") / 2, y0 + 9, c(0xFFFFFF, 1f), false);
		hits.add(new Hit(x0 + W - 58, y0 + 5, 52, 16, this::onClose));

		// chat area
		int cx = x0 + 10;
		int cy = y0 + TB + 6;
		int cw = W - 20;
		int chatBottom = y0 + H - 62;
		int bubbleW = cw - 36;
		List<Object[]> lines = new ArrayList<>(); // {FormattedCharSequence, user(Boolean), first(Boolean), last(Boolean)}
		for (Msg m : HISTORY) {
			List<FormattedCharSequence> split = new ArrayList<>();
			for (String para : m.text().split("\n")) {
				split.addAll(font.split(Component.literal(para), bubbleW - 12));
			}
			for (int i = 0; i < split.size(); i++) {
				lines.add(new Object[]{split.get(i), m.user(), i == 0, i == split.size() - 1});
			}
		}
		int lh = 11;
		int total = lines.size() * lh + HISTORY.size() * 8;
		int view = chatBottom - cy;
		int maxScroll = Math.max(0, total - view);
		if (stick) {
			scroll = maxScroll;
			stick = false;
		}
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		g.enableScissor(cx, cy, cx + cw, chatBottom);
		int y = cy - scroll;
		for (Object[] l : lines) {
			boolean user = (Boolean) l[1];
			boolean first = (Boolean) l[2];
			boolean last = (Boolean) l[3];
			FormattedCharSequence seq = (FormattedCharSequence) l[0];
			int bx = user ? cx + cw - bubbleW : cx;
			int col = user ? accent : 0xFFFFFF;
			g.fill(bx, y, bx + bubbleW, y + lh, c(col, user ? 0.22f : 0.07f));
			if (first) {
				GuiUtil.rrect(g, bx, y - 1, bubbleW, 6, 5, c(col, user ? 0.22f : 0.07f));
			}
			if (last) {
				GuiUtil.rrect(g, bx, y + lh - 5, bubbleW, 6, 5, c(col, user ? 0.22f : 0.07f));
			}
			g.drawString(font, seq, bx + 6, y + 2, c(0xF0F0F4, 1f), false);
			y += lh;
			if (last) {
				y += 8;
			}
		}
		g.disableScissor();

		// quick chips
		int chipY = y0 + H - 56;
		int chipX = cx;
		List<String[]> chips = new ArrayList<>();
		if (focus != null) {
			chips.add(new String[]{"Что делает " + focus.name, "Что делает " + focus.name + "?"});
		}
		chips.add(new String[]{"Для пвп", "Что включить для пвп?"});
		chips.add(new String[]{"Поиск баз", "Чем искать базы?"});
		chips.add(new String[]{"Бинды", "Как настроить бинд?"});
		for (String[] chip : chips) {
			int w = font.width(chip[0]) + 12;
			if (chipX + w > cx + cw) {
				break;
			}
			boolean hov = mx >= chipX && mx < chipX + w && my >= chipY && my < chipY + 16;
			GuiUtil.rrect(g, chipX, chipY, w, 16, 8, c(accent, hov ? 0.30f : 0.15f));
			g.drawString(font, chip[0], chipX + 6, chipY + 4, c(0xFFFFFF, 1f), false);
			final String q = chip[1];
			hits.add(new Hit(chipX, chipY, w, 16, () -> ask(q)));
			chipX += w + 6;
		}

		// input
		int iy = y0 + H - 34;
		GuiUtil.rrect(g, cx, iy, cw - 62, 24, 8, c(accent, 0.45f));
		GuiUtil.rrect(g, cx + 1, iy + 1, cw - 64, 22, 7, c(0x101013, 1f));
		boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
		String shown = font.plainSubstrByWidth(input.toString(), cw - 84);
		if (input.length() == 0) {
			g.drawString(font, "Спроси что-нибудь...", cx + 8, iy + 8, c(0x6A6A74, 1f), false);
		} else {
			g.drawString(font, shown + (caret ? "_" : ""), cx + 8, iy + 8, c(0xFFFFFF, 1f), false);
		}
		boolean hovSend = mx >= cx + cw - 56 && mx < cx + cw && my >= iy && my < iy + 24;
		GuiUtil.rrect(g, cx + cw - 56, iy, 56, 24, 8, c(accent, hovSend ? 0.9f : 0.7f));
		g.drawString(font, "Send", cx + cw - 28 - font.width("Send") / 2, iy + 8, c(0x14100C, 1f), false);
		hits.add(new Hit(cx + cw - 56, iy, 56, 24, this::send));
	}

	private void send() {
		String q = input.toString().trim();
		if (!q.isEmpty()) {
			input.setLength(0);
			ask(q);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit h = hits.get(i);
				if (h.contains(event.x(), event.y())) {
					h.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= (int) (sy * 24);
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		int cp = event.codepoint();
		if (input.length() < 120 && cp >= 32 && cp != 127) {
			input.appendCodePoint(cp);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
			send();
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
			if (input.length() > 0) {
				input.setLength(input.length() - 1);
			}
			return true;
		}
		return super.keyPressed(event);
	}
}
