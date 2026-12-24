package dreukrag.neurallink;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.GameState;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.combat.EngagementResultAPI;

/**
 * Returns officers and AI cores to their ships once combat is over.
 *
 * The engagement report comes before the game works out losses, salvage and officer XP, so those see the
 * real captains. The per-frame check is a fallback for combat that ends without a report.
 */
public class CaptainRestorer extends BaseCampaignEventListener implements EveryFrameScript {

	public CaptainRestorer() {
		super(false);
	}

	public void reportPlayerEngagement(EngagementResultAPI result) {
		CaptainLedger.restoreAll();
	}

	public void advance(float amount) {
		if (Global.getCurrentState() == GameState.CAMPAIGN) CaptainLedger.restoreAll();
	}

	public boolean isDone() {
		return false;
	}

	public boolean runWhilePaused() {
		return true;
	}
}
