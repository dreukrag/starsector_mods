package dreukrag.casseconomy.colony;

import java.awt.Color;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.intel.events.BaseEventFactor;
import com.fs.starfarer.api.impl.campaign.intel.events.BaseEventIntel;
import com.fs.starfarer.api.impl.campaign.intel.events.BaseFactorTooltip;
import com.fs.starfarer.api.impl.campaign.intel.events.EventFactor;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipCreator;
import com.fs.starfarer.api.util.Misc;

import dreukrag.casseconomy.CassConfig;

/**
 * "Fledgling colonies" row on the Colony Crises event. While the player has no colony above the size limit and no more
 * than the allowed number at the limit (default: any number of size-3 colonies plus one size-4), its monthly progress
 * cancels every other recurring factor. Vanilla sets the bar to 0 whenever monthly progress is 0 or less
 * (BaseEventIntel.reportEconomyTick), so no crisis can be picked or fired.
 *
 * Raider fleets are unaffected: they scale with each faction's threat level, not with the bar.
 * Not kept in the save: CassModPlugin removes it before saving and re-adds it after.
 */
public class FledglingColoniesFactor extends BaseEventFactor {

	/** True while the player's colonies are small enough to hold crises off. */
	public static boolean isActive() {
		if (!CassConfig.colonyEnabled || !CassConfig.smallColonyGate) return false;
		int atLimit = 0;
		for (MarketAPI market : Misc.getPlayerMarkets(false)) {
			int size = market.getSize();
			if (size > CassConfig.gateSize) return false;
			if (size == CassConfig.gateSize) atLimit++;
		}
		return atLimit <= CassConfig.gateCount;
	}

	@Override
	public int getProgress(BaseEventIntel intel) {
		if (!isActive()) return 0;
		int others = 0;
		for (EventFactor factor : intel.getFactors()) {
			if (factor == this || factor.isOneTime()) continue;
			others += factor.getProgress(intel);
		}
		return others > 0 ? -others : 0;
	}

	@Override
	public boolean shouldShow(BaseEventIntel intel) {
		return isActive();
	}

	@Override
	public String getDesc(BaseEventIntel intel) {
		return "Fledgling colonies";
	}

	@Override
	public Color getDescColor(BaseEventIntel intel) {
		return Misc.getPositiveHighlightColor();
	}

	@Override
	public TooltipCreator getMainRowTooltip(BaseEventIntel intel) {
		return new BaseFactorTooltip() {
			@Override
			public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
				String limit = "size " + CassConfig.gateSize;
				String count = CassConfig.gateCount == 1 ? "one" : "" + CassConfig.gateCount;
				tooltip.addPara("Your colonies are too small to draw serious attention. No colony crisis will "
						+ "develop while none of them is larger than %s and no more than %s of them "
						+ "is %s.", 0f, Misc.getHighlightColor(), limit, count, limit);
				tooltip.addPara("Pirate and Luddic Path raiders still prowl your systems.", 10f);
			}
		};
	}
}
