package dreukrag.casseconomy;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorAPI;

import dreukrag.casseconomy.colony.FledglingColonies;
import dreukrag.casseconomy.colony.NexusRevealScript;
import dreukrag.casseconomy.military.SlowCRRecoveryListener;

public class CassModPlugin extends BaseModPlugin {

	@Override
	public void onApplicationLoad() {
		CassConfig.load();
		if (CassConfig.lunaEnabled()) {
			LunaBridge.registerListener();
		}
	}

	@Override
	public void onGameLoad(boolean newGame) {
		CassConfig.load();
		SectorAPI sector = Global.getSector();
		// Transient: re-added every load, never written to the save.
		if (!sector.hasTransientScript(FledglingColonies.class)) {
			sector.addTransientScript(new FledglingColonies());
		}
		if (!sector.hasTransientScript(NexusRevealScript.class)) {
			sector.addTransientScript(new NexusRevealScript());
		}
		FledglingColonies.ensureFactor();
		SlowCRRecoveryListener.register();
	}

	/** Keep the Fledgling colonies factor out of the save, so removing the mod can't break it. */
	@Override
	public void beforeGameSave() {
		FledglingColonies.removeFactor();
	}

	@Override
	public void afterGameSave() {
		FledglingColonies.ensureFactor();
	}
}
