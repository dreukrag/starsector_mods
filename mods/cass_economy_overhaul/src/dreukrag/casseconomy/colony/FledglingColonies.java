package dreukrag.casseconomy.colony;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.impl.campaign.intel.events.EventFactor;
import com.fs.starfarer.api.impl.campaign.intel.events.HostileActivityEventIntel;
import com.fs.starfarer.api.util.IntervalUtil;

/**
 * Keeps one {@link FledglingColoniesFactor} on the Colony Crises event. The event can be created later (first colony)
 * or rebuild its factor list, so this checks about once a second. Transient script: not saved.
 */
public class FledglingColonies implements EveryFrameScript {

	private final IntervalUtil interval = new IntervalUtil(0.5f, 1f);

	public static void ensureFactor() {
		HostileActivityEventIntel intel = HostileActivityEventIntel.get();
		if (intel == null || intel.isEnding() || intel.isEnded()) return;
		for (EventFactor factor : intel.getFactors()) {
			if (factor instanceof FledglingColoniesFactor) return;
		}
		intel.addFactor(new FledglingColoniesFactor());
	}

	public static void removeFactor() {
		HostileActivityEventIntel intel = HostileActivityEventIntel.get();
		if (intel == null) return;
		intel.removeFactorOfClass(FledglingColoniesFactor.class);
	}

	public boolean isDone() {
		return false;
	}

	public boolean runWhilePaused() {
		return false;
	}

	public void advance(float amount) {
		interval.advance(amount);
		if (interval.intervalElapsed()) ensureFactor();
	}
}
