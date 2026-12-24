package dreukrag.neurallink;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.impl.hullmods.NeuralIntegrator;
import com.fs.starfarer.api.ui.TooltipMakerAPI;

/** Vanilla Neural Integrator, linked by UnrestrictedNeuralLinkScript instead of the vanilla script. */
public class UnrestrictedNeuralIntegrator extends NeuralIntegrator {

	public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
		super.applyEffectsAfterShipCreation(ship, id);
		UnrestrictedNeuralLinkScript.takeOverLink(ship, id);
	}

	public void advanceInCombat(ShipAPI ship, float amount) {
		super.advanceInCombat(ship, amount);
		UnrestrictedNeuralLinkScript.ensureAdded(Global.getCombatEngine());
	}

	public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize, ShipAPI ship, float width, boolean isForModSpec) {
		super.addPostDescriptionSection(tooltip, hullSize, ship, width, isForModSpec);
		UnrestrictedNeuralLinkScript.addTooltip(tooltip);
	}
}
