package dreukrag.neurallink;

import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DeployedFleetMemberAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.impl.campaign.skills.NeuralLinkScript;
import com.fs.starfarer.api.impl.hullmods.NeuralInterface;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.mission.FleetSide;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

/**
 * Vanilla's neural link without the "no officer or AI core" checks.
 *
 * The game creates the vanilla script itself, and there's no API to find and remove it. Instead,
 * takeOverLink() moves the ship's "has neural link" flag to a stat only this class reads, so the vanilla
 * script never finds a ship to link and stays idle.
 *
 * canLink() and updateLinkState() are vanilla's with the officer checks dropped; the control, transfer
 * delay and autofire handling are inherited unchanged.
 */
public class UnrestrictedNeuralLinkScript extends NeuralLinkScript {

	public static final String LINK_STAT = "dreukrag_unrestricted_neural_link";
	private static final String ADDED_KEY = "dreukrag_unrestricted_neural_link_script";

	public static void takeOverLink(ShipAPI ship, String id) {
		ship.getMutableStats().getDynamic().getMod(Stats.HAS_NEURAL_LINK).unmodifyFlat(id);
		ship.getMutableStats().getDynamic().getMod(LINK_STAT).modifyFlat(id, 1f);
	}

	public static void ensureAdded(CombatEngineAPI engine) {
		if (engine == null || engine.getCustomData().containsKey(ADDED_KEY)) return;
		engine.getCustomData().put(ADDED_KEY, Boolean.TRUE);
		engine.addPlugin(new UnrestrictedNeuralLinkScript(engine));
		Global.getLogger(UnrestrictedNeuralLinkScript.class).info("Unrestricted neural link active for this battle.");
	}

	public static void addTooltip(TooltipMakerAPI tooltip) {
		tooltip.addPara("Links even if the ship has an %s. While linked, you replace them in command, "
				+ "and their skills do not apply. They resume command after the battle.", 10f,
				Misc.getHighlightColor(), "officer or AI core");
	}

	public UnrestrictedNeuralLinkScript(CombatEngineAPI engine) {
		init(engine);
	}

	public void advance(float amount, List<InputEventAPI> events) {
		super.advance(amount, events);
		// The simulator can return straight to the refit screen, so never leave the campaign fleet changed.
		if (engine != null && engine.isInCampaignSim()) CaptainLedger.restoreAll();
	}

	private boolean usesCampaignPlayer() {
		return engine.isInCampaign() || engine.isInCampaignSim();
	}

	public void doTransfer(ShipAPI ship) {
		// Vanilla sets the campaign captain again here; in the simulator it has already been put back.
		if (ship != null) CaptainLedger.record(ship.getFleetMember());
		super.doTransfer(ship);
	}

	public boolean canLink(ShipAPI ship) {
		if (usesCampaignPlayer() && Global.getSector().getPlayerStats().getDynamic()
				.getMod(Stats.HAS_NEURAL_LINK).computeEffective(0f) <= 0) {
			return false;
		}
		// The player can stay linked to a disabled ship they aren't physically aboard, to switch back out of it.
		boolean remote = ship == engine.getPlayerShip() && ship != engine.getShipPlayerLastTransferredCommandTo();
		return (ship.isAlive() || remote) && !ship.isShuttlePod()
				&& ship.getMutableStats().getDynamic().getMod(LINK_STAT).computeEffective(0f) > 0;
	}

	public void updateLinkState() {
		ShipAPI playerShip = engine.getPlayerShip();
		if (playerShip == null) return;

		ShipAPI physicalLocation = engine.getShipPlayerLastTransferredCommandTo();
		for (ShipAPI ship : new ArrayList<ShipAPI>(linked)) {
			if (ship.isAlive()) continue;
			if (ship == playerShip && ship != physicalLocation) continue;
			if (ship != playerShip) ship.setCaptain(captainWithoutPlayer(ship));
			linked.remove(ship);
		}

		boolean physicallyPresent = linked.contains(physicalLocation);
		if (!linked.contains(playerShip) || !physicallyPresent || !canLink(playerShip)) {
			for (ShipAPI ship : linked) {
				PersonAPI captain = captainWithoutPlayer(ship);
				if (ship.getCaptain() == captain) continue;
				ship.setCaptain(captain);
				if (ship.getFleetMember() != null) {
					ship.getFleetMember().setCaptain(ship.getOriginalCaptain());
				}
			}
			linked.clear();
			if (canLink(playerShip)) linked.add(playerShip);
		}
		if (linked.isEmpty()) return;

		if (physicallyPresent && linked.size() < 2) {
			ShipAPI target = findLinkTarget();
			if (target != null) linked.add(target);
		}

		PersonAPI player = findPlayer(playerShip);
		for (ShipAPI ship : linked) {
			if (ship.getCaptain() == player) continue;
			CaptainLedger.record(ship.getFleetMember());
			ship.setCaptain(player);
			if (ship.getFleetMember() != null) ship.getFleetMember().setCaptain(player);
		}

		showStatus(playerShip, physicallyPresent);
	}

	/** First deployed ship that can link, taking one without an officer (vanilla's only choice) if there is one. */
	private ShipAPI findLinkTarget() {
		ShipAPI officered = null;
		for (DeployedFleetMemberAPI dfm : engine.getFleetManager(FleetSide.PLAYER).getDeployedCopyDFM()) {
			if (dfm.isFighterWing() || dfm.isAlly()) continue;
			ShipAPI ship = dfm.getShip();
			if (ship == null || linked.contains(ship) || ship.controlsLocked() || !canLink(ship)) continue;
			PersonAPI captain = ship.getCaptain();
			if (captain == null || captain.isDefault() || captain.isPlayer()) return ship;
			if (officered == null) officered = ship;
		}
		return officered;
	}

	/**
	 * Vanilla takes whoever commands the player's ship. That could now be an officer, if the player moved to
	 * their ship by shuttle, so ask the campaign instead when the captain isn't the player.
	 */
	private PersonAPI findPlayer(ShipAPI playerShip) {
		if (playerPerson != null) return playerPerson;
		PersonAPI captain = playerShip.getCaptain();
		if (usesCampaignPlayer() && (captain == null || !captain.isPlayer())) {
			captain = Global.getSector().getPlayerPerson();
		}
		if (captain != null && !captain.isDefault()) playerPerson = captain;
		return captain;
	}

	/** The ship's own captain, or a blank one if that was the player, who is no longer aboard. */
	private PersonAPI captainWithoutPlayer(ShipAPI ship) {
		PersonAPI captain = ship.getOriginalCaptain();
		if (captain != null && !captain.isPlayer()) return captain;
		captain = Global.getFactory().createPerson();
		if (usesCampaignPlayer()) {
			captain.setPersonality(Global.getSector().getPlayerFaction().pickPersonality());
		}
		return captain;
	}

	/** Vanilla's status lines. */
	private void showStatus(ShipAPI playerShip, boolean physicallyPresent) {
		if (!linked.contains(playerShip)) return;
		ShipAPI other = null;
		for (ShipAPI ship : linked) {
			if (ship != playerShip) other = ship;
		}
		String icon = Global.getSettings().getSpriteName("ui", "icon_neural_link");

		String reset = "Neural System Reset";
		Float timeout = other == null ? null : (Float) other.getCustomData().get(NeuralInterface.SYSTEM_RESET_TIMEOUT_KEY);
		if (other == null) {
			engine.maintainStatusForPlayerShip(KEY_STATUS2, icon, reset, "No signal", true);
		} else if (timeout == null || timeout <= 0) {
			engine.maintainStatusForPlayerShip(KEY_STATUS2, icon, reset, "Ready on transfer", false);
		} else {
			engine.maintainStatusForPlayerShip(KEY_STATUS2, icon, reset,
					"Ready in " + (int) Math.ceil(timeout) + " seconds", true);
		}

		if (other == null) {
			engine.maintainStatusForPlayerShip(KEY_STATUS, icon, "Neural Link Inactive",
					physicallyPresent ? "No signal" : "requires physical transfer", true);
		} else if (untilTransfer <= 0f) {
			engine.maintainStatusForPlayerShip(KEY_STATUS, icon, "Neural Link Active",
					"Target: " + other.getHullSpec().getHullNameWithDashClass(), false);
		} else {
			engine.maintainStatusForPlayerShip(KEY_STATUS, icon, "Neural Transfer",
					"Link in " + (int) Math.ceil(untilTransfer) + " seconds", true);
		}
	}
}
