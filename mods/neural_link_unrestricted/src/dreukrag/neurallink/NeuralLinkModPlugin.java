package dreukrag.neurallink;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.HullModEffect;
import com.fs.starfarer.api.impl.campaign.ids.HullMods;
import com.fs.starfarer.api.loading.HullModSpecAPI;

/**
 * Points both neural hullmods at versions that link regardless of who commands the ship, and the automated
 * ship hullmod at one that allows transferring command by shuttle.
 */
public class NeuralLinkModPlugin extends BaseModPlugin {

	private static final Logger log = Global.getLogger(NeuralLinkModPlugin.class);

	public void onApplicationLoad() throws Exception {
		swapEffect(HullMods.NEURAL_INTERFACE, UnrestrictedNeuralInterface.class);
		swapEffect(HullMods.NEURAL_INTEGRATOR, UnrestrictedNeuralIntegrator.class);
		swapEffect(HullMods.AUTOMATED, CommandableAutomated.class);
	}

	private static void swapEffect(String id, Class<? extends HullModEffect> effectClass) {
		HullModSpecAPI spec = Global.getSettings().getHullModSpec(id);
		if (spec == null) {
			log.warn("Hullmod '" + id + "' not found; left unchanged.");
			return;
		}
		String before = spec.getEffectClass();
		spec.setEffectClass(effectClass.getName());
		HullModEffect effect = spec.getEffect();
		if (effectClass.isInstance(effect)) {
			log.info("Hullmod '" + id + "' now uses " + effectClass.getName() + " (was " + before + ").");
		} else {
			log.warn("Set effect class on '" + id + "', but its effect is still "
					+ (effect == null ? "null" : effect.getClass().getName()) + ".");
		}
	}

	public void onGameLoad(boolean newGame) {
		CaptainLedger.clear();
		CaptainRestorer restorer = new CaptainRestorer();
		// Transient: nothing from this mod ends up in the save.
		Global.getSector().addTransientListener(restorer);
		Global.getSector().addTransientScript(restorer);
	}

	public void beforeGameSave() {
		CaptainLedger.restoreAll();
	}
}
