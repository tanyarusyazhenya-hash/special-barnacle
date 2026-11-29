package dev.aurora.gui;

import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.setting.Setting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Built-in helper for the ClickGUI. It is not a language model: it works offline from the module list,
 * short written explanations and keyword matching, so it answers questions about what a module or
 * setting does, recommends modules for a goal and explains how the interface works.
 */
public final class Assistant {
	private Assistant() {}

	private static final Map<String, String> ABOUT = new HashMap<>();
	private static final Map<String, String> SETTING_HINTS = new HashMap<>();
	private static final String[][] GOALS = {
		{"pvp пвп бой драка combat fight дуэль", "KillAura, TriggerBot, AutoCrystal, AutoAnchor, MaceAura, AutoTotem, ClickPearl, Criticals-подобное в KillAura, PopCounter, TargetHUD"},
		{"руда руды ore алмаз diamond xray икс-рей", "Xray, BlockFinder (режим Exposed Only против фейковых руд), Nuker (Ores Only)"},
		{"база базы base стеш stash", "BaseFinder (Scan / Explore / Go To Base), StorageFinder, SpawnerFinder, Waypoints"},
		{"фпс fps лаги тормоза производительность", "FpsBoost, выключи тяжёлые визуалы (HoleESP, Particles, Hitboxes), уменьши Range у ESP"},
		{"красиво визуал внешний вид cosmetic косметика крылья нимб", "Cosmetics, ChinaHat, Trail, JumpCircles, Particles, CustomCrosshair, темы в Interface"},
		{"камера смотреть осмотр freecam", "Freecam (режимы Free и Orbit), Zoom, Predictions"},
		{"копать ломать mine nuker копание", "Nuker, BaseFinder (Explore копает сам), Waypoints"},
		{"друзья friend группа team", "Friends и окно Groups в заголовке кликгуи, FriendAlert"},
		{"движение бег speed sprint", "AutoSprint, TargetAura (бежит за игроком), Freecam"},
		{"защита totem тотем здоровье", "AutoTotem, PopCounter, настройка Self Damage Check у AutoCrystal/AutoAnchor"},
	};

	static {
		ABOUT.put("killaura", "Бьёт цели в радиусе. Режимы Legit/Strict/Grim/Custom меняют человечность прицела и тайминги. Не атакует друзей и участников групп. Главные настройки: Range, Priority, Rotation, Weapon Only.");
		ABOUT.put("triggerbot", "Бьёт то, на что наведён прицел, с человеческой задержкой реакции, пропусками и порогом кулдауна. Хорош, когда нужна меньшая заметность, чем у KillAura.");
		ABOUT.put("autocrystal", "Ставит кристаллы на обсидиан/бедрок рядом с врагом и взрывает их. Считает урон по игре (броня, чары, сложность). Если не работает, смотри статус в списке модулей: там написана причина (нет обсидиана, цель далеко, слишком опасно). Self Damage Check: Normal/Lenient/Off.");
		ABOUT.put("autoanchor", "Ставит якорь возрождения, заряжает глоустоуном и взрывает. Работает только вне Незера. Причина простоя видна в статусе модуля.");
		ABOUT.put("maceaura", "Атака булавой: взлетает (Wind Charge, Elytra или None), в воздухе надевает нагрудник и осматривается, увидев цель, пикирует и бьёт смэшем. Есть Stun Slam (топор по щиту, затем серия ударов булавой), фокус на цели после тотема, приоритет целей, Combo Mode и профиль Anti-Cheat.");
		ABOUT.put("autototem", "Держит тотем в левой руке. Настраиваются задержка, порог здоровья и только хотбар.");
		ABOUT.put("clickpearl", "Бросает жемчуг эндера по нажатию бинда и сразу возвращает прошлый предмет.");
		ABOUT.put("targetaura", "Бежит за ближайшим врагом и прыгает (Follow или Orbit). Только двигает тебя, бьёт KillAura.");
		ABOUT.put("basefinder", "Ищет базы по скоплениям контейнеров: сервер присылает их даже с анти-xray. Режим Scan только ищет, Explore сам идёт длинными полосами и копает, Go To Base идёт к найденной базе. Использует встроенный A*-поиск пути, Baritone не нужен.");
		ABOUT.put("xray", "Подсвечивает руды сквозь стены как оверлей (камень не становится прозрачным). Anti-Xray Filter -> Exposed Only отсекает фейковые руды анти-xray серверов.");
		ABOUT.put("blockfinder", "Подсвечивает выбранные руды в загруженных чанках. Exposed Only показывает только руды с открытой стороной, то есть настоящие.");
		ABOUT.put("nuker", "Ломает блоки вокруг: All, Ores Only, Same As Looked At, Flat Layer. В выживании ломает по одному ближайшему видимому блоку, в креативе несколько за тик. Не трогает контейнеры, незаканчиваемые блоки и всё рядом с лавой.");
		ABOUT.put("freecam", "Камера летает отдельно от персонажа, он стоит на месте. Режим Free (WASD, пробел/шифт, ускорение спринтом, можно ограничить дальность и отключить проход сквозь блоки) и Orbit (камера вращается вокруг тела). Метка показывает, где твоё тело.");
		ABOUT.put("cosmetics", "Нимб, корона, рога, крылья ангела и демона, хвост. Рисуются линиями поверх игрока, видны только тебе. Цвет: статичный, радуга, пульс и др.");
		ABOUT.put("fpsboost", "Снижает видео-настройки, влияющие на FPS (тени сущностей, смешивание биомов, дальность сущностей). При выключении возвращает твои значения.");
		ABOUT.put("nametags", "Подписи над игроками: имя, здоровье, дистанция, предметы, броня. Работает в первом лице.");
		ABOUT.put("esp", "Подсветка объектов. Общие настройки: Mode (Outline/Filled/Both/Corners), Through Walls, Range, Color Mode.");
		ABOUT.put("waypoints", "Запоминает спавнеры и стеши по серверу и показывает их в HUD и трассерами.");
		ABOUT.put("macros", "Клавиша отправляет команду или сообщение. Окно Macros открывается из настроек модуля.");
		ABOUT.put("popcounter", "Считает, сколько тотемов потратили другие игроки (по эффектам тотема), показывает в чате, плашках и над головой.");
		ABOUT.put("timechanger", "Меняет время суток только у тебя на экране. Сервер своё время не меняет.");
		ABOUT.put("predictions", "Показывает траекторию и точку падения жемчуга, снежков, зелий, стрел и тому подобного.");
		ABOUT.put("targethud", "Карточка цели: голова, имя, полоска здоровья и предметы. Много стилей в настройках.");

		SETTING_HINTS.put("range", "Дальность действия в блоках. Больше значит заметнее для серверных проверок.");
		SETTING_HINTS.put("delay", "Пауза между действиями в тиках (20 тиков = 1 секунда).");
		SETTING_HINTS.put("rotate", "Поворачивает камеру к цели. Без него модуль действует без поворота, это выглядит менее естественно для проверок.");
		SETTING_HINTS.put("speed", "Скорость в блоках в секунду или в градусах за тик, смотри единицы в названии.");
		SETTING_HINTS.put("opacity", "Прозрачность: 0 невидимо, 1 полностью непрозрачно.");
		SETTING_HINTS.put("color", "Цвет: статичный, радуга, пульс, по расстоянию и т.п.");
		SETTING_HINTS.put("through walls", "Рисовать сквозь блоки.");
		SETTING_HINTS.put("auto switch", "Сам переключает слот хотбара на нужный предмет.");
		SETTING_HINTS.put("self damage", "Ограничение урона по тебе: Normal (лимит), Lenient (не смертельно), Off (без проверки, можно умереть).");
		SETTING_HINTS.put("min", "Нижний порог. Модуль не действует, пока значение ниже порога.");
		SETTING_HINTS.put("max", "Верхний предел значения.");
		SETTING_HINTS.put("friends", "Друзья и участники групп игнорируются.");
		SETTING_HINTS.put("bind", "Клавиша модуля. Нажми на строку Bind, затем клавишу; правой кнопкой сбросить. Бывает Toggle и Hold.");
	}

	private static String norm(String s) {
		return s.toLowerCase(Locale.ROOT).replace("ё", "е");
	}

	private static String key(Module m) {
		return norm(m.name).replace(" ", "");
	}

	/** What a module does, with its settings listed. */
	public static String explain(Module m) {
		StringBuilder b = new StringBuilder();
		b.append(m.name).append(" (").append(m.category.label).append("): ").append(m.description).append(".");
		String about = ABOUT.get(key(m));
		if (about == null && key(m).endsWith("esp")) {
			about = ABOUT.get("esp");
		}
		if (about != null) {
			b.append("\n").append(about);
		}
		List<String> names = new ArrayList<>();
		for (Setting s : m.settings) {
			if (s.isVisible()) {
				names.add(s.name);
			}
		}
		if (!names.isEmpty()) {
			b.append("\nНастройки: ").append(String.join(", ", names)).append(".");
		}
		b.append("\nВключить: левый клик по модулю. Настройки: правый клик. Бинд: строка Bind в настройках.");
		return b.toString();
	}

	public static String answer(String question, Module focus) {
		String q = norm(question.trim());
		if (q.isEmpty()) {
			return "Спроси про модуль, настройку или цель, например: «что делает MaceAura», «чем искать базы», «как настроить бинд».";
		}
		if (q.matches(".*\\b(привет|здравствуй|hello|hi|хай)\\b.*") && q.length() < 20) {
			return "Привет! Я встроенный помощник Aurora. Спроси, что делает любой модуль, что значит настройка или что включить для твоей цели (пвп, поиск баз, руды, фпс). Я не нейросеть, отвечаю по базе знаний клиента.";
		}
		// interface how-to
		if (q.contains("бинд") || q.contains("клавиш") || q.contains("bind") || q.contains("кнопк")) {
			return "Бинд: открой настройки модуля (правый клик), нажми на строку Bind и затем на клавишу. Правый клик по строке сбрасывает. Режим Toggle включает и выключает, Hold работает, пока клавиша зажата. Клавиша окна ClickGUI: Right Shift (меняется в Управлении).";
		}
		if (q.contains("поиск") && (q.contains("модул") || q.contains("найти модул"))) {
			return "Поле Search в заголовке окна: нажми на него и печатай. Правый клик очищает.";
		}
		if (q.contains("тем") || q.contains("цвет интерфейс") || q.contains("theme")) {
			return "Темы и цвета интерфейса: вкладка Settings (Interface), там Theme, Gradient Accents и Custom Color.";
		}
		if (q.contains("груп") || q.contains("друз")) {
			return "Группы: кнопка Groups в заголовке ClickGUI. Создай группу и кликай по онлайн-игрокам, чтобы добавить. Друзья и члены групп не атакуются боевыми модулями и перекрашиваются в ESP. Группы только у тебя в клиенте.";
		}
		if (q.contains("список модул") || q.contains("категор")) {
			StringBuilder b = new StringBuilder("Категории: Combat, Visuals, World, Utility, HUD, Settings. Модулей всего " + ModuleManager.all().size() + ".");
			return b.toString();
		}
		// a module named in the question
		Module named = null;
		int bestLen = 0;
		for (Module m : ModuleManager.all()) {
			String k = key(m);
			if (k.length() >= 3 && q.replace(" ", "").contains(k) && k.length() > bestLen) {
				named = m;
				bestLen = k.length();
			}
		}
		if (named == null && (q.contains("этот модул") || q.contains("эта функц") || q.contains("выбранн") || q.contains("this")) && focus != null) {
			named = focus;
		}
		// a setting named in the question
		if (named != null) {
			for (Setting s : named.settings) {
				if (q.contains(norm(s.name))) {
					return named.name + " -> " + s.name + ": " + hint(s.name);
				}
			}
			return explain(named);
		}
		// a setting of the focused module
		if (focus != null) {
			for (Setting s : focus.settings) {
				if (q.contains(norm(s.name))) {
					return focus.name + " -> " + s.name + ": " + hint(s.name);
				}
			}
		}
		// general setting words
		for (Map.Entry<String, String> e : SETTING_HINTS.entrySet()) {
			if (q.contains(e.getKey()) && (q.contains("что") || q.contains("значит") || q.contains("what"))) {
				return e.getKey() + ": " + e.getValue();
			}
		}
		// goals
		for (String[] g : GOALS) {
			for (String w : g[0].split(" ")) {
				if (w.length() >= 3 && q.contains(w)) {
					return "Для этого подойдут: " + g[1] + ".";
				}
			}
		}
		// keyword search across modules
		List<Module> hits = search(q);
		if (!hits.isEmpty()) {
			StringBuilder b = new StringBuilder("Похоже, тебе подойдёт:");
			for (int i = 0; i < Math.min(3, hits.size()); i++) {
				Module m = hits.get(i);
				b.append("\n- ").append(m.name).append(": ").append(m.description);
			}
			return b.toString();
		}
		return "Не нашёл ответа. Назови модуль («что делает KillAura»), настройку («что такое Range у Nuker») или цель («что включить для пвп»). Я работаю офлайн по базе знаний клиента, не как нейросеть.";
	}

	private static String hint(String settingName) {
		String n = norm(settingName);
		for (Map.Entry<String, String> e : SETTING_HINTS.entrySet()) {
			if (n.contains(e.getKey())) {
				return e.getValue();
			}
		}
		return "это настройка модуля; значение видно и меняется в карточке настроек (клик, правый клик или ползунок).";
	}

	private static List<Module> search(String q) {
		List<String> words = new ArrayList<>();
		for (String w : q.split("[^a-zа-я0-9]+")) {
			if (w.length() >= 3) {
				words.add(w);
			}
		}
		List<Module> out = new ArrayList<>();
		Map<Module, Integer> score = new HashMap<>();
		for (Module m : ModuleManager.all()) {
			String hay = norm(m.name + " " + m.description);
			int s = 0;
			for (String w : words) {
				if (hay.contains(w)) {
					s++;
				}
			}
			if (s > 0) {
				score.put(m, s);
				out.add(m);
			}
		}
		out.sort(Comparator.comparingInt((Module m) -> -score.get(m)));
		return out;
	}
}
