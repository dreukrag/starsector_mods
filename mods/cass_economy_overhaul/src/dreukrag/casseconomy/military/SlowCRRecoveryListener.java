package dreukrag.casseconomy.military;

import java.util.List;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.BuffManagerAPI.Buff;
import com.fs.starfarer.api.campaign.CampaignEventListener;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.terrain.CRRecoveryBuff;

import dreukrag.casseconomy.CassConfig;

/**
 * After any battle the player took part in, every ship on the other side recovers CR more slowly for a while, so
 * harrying a fleet (or just beating it up) has a lasting effect.
 *
 * Uses vanilla's CRRecoveryBuff (the same buff Emergency Burn uses), which multiplies the ship's
 * BaseCRRecoveryRatePercentPerDay and expires on its own, so nothing of this mod's classes is saved on fleet members.
 * The listener itself is transient: registered on every game load.
 */
public class SlowCRRecoveryListener extends BaseCampaignEventListener {

	public static final Logger log = Global.getLogger(SlowCRRecoveryListener.class);
	public static final String BUFF_ID = "cass_slow_cr_recovery";

	public SlowCRRecoveryListener() {
		super(false);
	}

	public static void register() {
		for (CampaignEventListener l : Global.getSector().getAllListeners()) {
			if (l instanceof SlowCRRecoveryListener) return;
		}
		Global.getSector().addTransientListener(new SlowCRRecoveryListener());
	}

	@Override
	public void reportBattleFinished(CampaignFleetAPI primaryWinner, BattleAPI battle) {
		if (!CassConfig.militaryEnabled) return;
		if (battle == null || !(battle.isPlayerInvolved() || battle.isPlayerInvolvedAtStart())) return;

		List<CampaignFleetAPI> enemies = battle.hasSnapshots()
				? battle.getNonPlayerSideSnapshot() : battle.getNonPlayerSide();
		int ships = 0;
		for (CampaignFleetAPI fleet : enemies) {
			if (fleet == null || fleet.isPlayerFleet() || !fleet.isAlive()) continue;
			for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
				applyTo(member);
				ships++;
			}
		}
		if (ships > 0) {
			log.info("Slowed CR recovery of " + ships + " enemy ships to x" + CassConfig.crRecoveryMult
					+ " for " + CassConfig.crBuffDays + " days");
		}
	}

	public static void applyTo(FleetMemberAPI member) {
		Buff existing = member.getBuffManager().getBuff(BUFF_ID);
		if (existing instanceof CRRecoveryBuff) {
			// Fought again: restart the timer.
			((CRRecoveryBuff) existing).setDur(CassConfig.crBuffDays);
			return;
		}
		member.getBuffManager().addBuff(new CRRecoveryBuff(BUFF_ID, CassConfig.crRecoveryMult, CassConfig.crBuffDays));
	}
}
