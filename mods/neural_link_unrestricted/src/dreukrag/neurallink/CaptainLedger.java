package dreukrag.neurallink;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

/**
 * Remembers who commanded each fleet member before the neural link put the player in charge.
 *
 * The link overwrites the captain on the campaign's FleetMemberAPI, not just on the combat ship.
 * For an AI core that reference is the only thing keeping the core in existence, so it must be put back.
 */
public class CaptainLedger {

	private static final Logger log = Global.getLogger(CaptainLedger.class);

	private static final Map<FleetMemberAPI, PersonAPI> original = new LinkedHashMap<FleetMemberAPI, PersonAPI>();

	/** Call before changing the member's captain. Keeps the first captain recorded. */
	public static void record(FleetMemberAPI member) {
		if (member == null || original.containsKey(member)) return;
		PersonAPI captain = member.getCaptain();
		if (captain == null || captain.isPlayer()) return;
		original.put(member, captain);
	}

	/** Puts captains back wherever the player is still in the seat, and forgets them all. */
	public static void restoreAll() {
		if (original.isEmpty()) return;
		for (Map.Entry<FleetMemberAPI, PersonAPI> e : original.entrySet()) {
			FleetMemberAPI member = e.getKey();
			PersonAPI current = member.getCaptain();
			// Anyone else in command was put there by the game or the player since; leave that alone.
			if (current == null || !current.isPlayer()) continue;
			member.setCaptain(e.getValue());
			if (!e.getValue().isDefault()) {
				log.info("Returned command of " + member.getShipName() + " to "
						+ e.getValue().getNameString() + ".");
			}
		}
		original.clear();
	}

	public static void clear() {
		original.clear();
	}
}
