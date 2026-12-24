package dreukrag.neurallink;

import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.impl.hullmods.Automated;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

/**
 * Vanilla Automated Ship hullmod, minus the block on transferring command to the ship by shuttle.
 * Crew and combat readiness effects are vanilla's.
 */
public class CommandableAutomated extends Automated {

	public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
		// Put back the earlier value rather than false, in case something else blocks this ship on purpose.
		boolean blocked = ship.isInvalidTransferCommandTarget();
		super.applyEffectsAfterShipCreation(ship, id);
		ship.setInvalidTransferCommandTarget(blocked);
	}

	public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize, ShipAPI ship, float width, boolean isForModSpec) {
		super.addPostDescriptionSection(tooltip, hullSize, ship, width, isForModSpec);
		tooltip.addPara("You can %s to this ship during combat, with or without an AI core installed.", 10f,
				Misc.getHighlightColor(), "transfer command");
	}
}
