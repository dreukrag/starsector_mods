package dreukrag.casseconomy;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;

/**
 * All tunable values. Defaults come from this mod's data/config/settings.json (merged into the game's
 * settings); when LunaLib is enabled its saved values override them. Reloaded whenever LunaLib settings change.
 */
public final class CassConfig {

	public static final String MOD_ID = "cass_economy_overhaul";
	public static final Logger log = Global.getLogger(CassConfig.class);

	// --- Colony management ---
	public static boolean colonyEnabled = true;
	/** No colony crises while colonies are small (see FledglingColoniesFactor). */
	public static boolean smallColonyGate = true;
	/** Colonies above this size always allow crises. */
	public static int gateSize = 4;
	/** How many colonies may be exactly gateSize before crises are allowed. */
	public static int gateCount = 1;
	public static boolean revealNexus = true;

	// --- Military ---
	public static boolean militaryEnabled = true;
	/** Enemy CR recovery rate multiplier after fighting the player. */
	public static float crRecoveryMult = 0.33f;
	/** Days the slower recovery lasts. */
	public static int crBuffDays = 30;

	private CassConfig() {}

	public static void load() {
		colonyEnabled = bool("cass_colony_enabled", true);
		smallColonyGate = bool("cass_crisis_smallColonyGate", true);
		gateSize = clamp(integer("cass_crisis_gateSize", 4), 3, 10);
		gateCount = clamp(integer("cass_crisis_gateCount", 1), 0, 100);
		revealNexus = bool("cass_crisis_revealNexus", true);

		militaryEnabled = bool("cass_military_enabled", true);
		crRecoveryMult = Math.max(0f, Math.min(1f, number("cass_cr_aiRecoveryMult", 0.33f)));
		crBuffDays = clamp(integer("cass_cr_buffDays", 30), 1, 365);

		log.info("Cass Economy Overhaul settings: colony=" + colonyEnabled + " smallColonyGate=" + smallColonyGate
				+ " (up to " + gateCount + " colonies of size " + gateSize + ", none larger)"
				+ " revealNexus=" + revealNexus
				+ " | military=" + militaryEnabled + " enemyCRRecovery=x" + crRecoveryMult + " for " + crBuffDays + " days"
				+ (lunaEnabled() ? " (LunaLib)" : " (settings.json)"));
	}

	public static boolean lunaEnabled() {
		return Global.getSettings().getModManager().isModEnabled("lunalib");
	}

	private static boolean bool(String key, boolean def) {
		if (lunaEnabled()) {
			Boolean v = LunaBridge.getBoolean(key);
			if (v != null) return v;
		}
		try {
			return Global.getSettings().getBoolean(key);
		} catch (Throwable t) {
			return def;
		}
	}

	private static int integer(String key, int def) {
		if (lunaEnabled()) {
			Integer v = LunaBridge.getInt(key);
			if (v != null) return v;
		}
		try {
			return Math.round(Global.getSettings().getFloat(key));
		} catch (Throwable t) {
			return def;
		}
	}

	private static float number(String key, float def) {
		if (lunaEnabled()) {
			Float v = LunaBridge.getFloat(key);
			if (v != null) return v;
		}
		try {
			return Global.getSettings().getFloat(key);
		} catch (Throwable t) {
			return def;
		}
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}
}
