package dreukrag.casseconomy.console;

import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.Console;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.intel.events.HostileActivityEventIntel;
import com.fs.starfarer.api.util.Misc;

import dreukrag.casseconomy.CassConfig;
import dreukrag.casseconomy.colony.FledglingColoniesFactor;

/** Console Commands: "cass_status". Only loaded when Console Commands is enabled. */
public class CassStatus implements BaseCommand {

	@Override
	public CommandResult runCommand(String args, CommandContext context) {
		if (!context.isInCampaign()) {
			Console.showMessage("Campaign only.");
			return CommandResult.WRONG_CONTEXT;
		}
		StringBuilder sb = new StringBuilder();
		sb.append("Cass Economy Overhaul (").append(CassConfig.lunaEnabled() ? "LunaLib" : "settings.json").append(")\n");
		sb.append("Colony module: ").append(CassConfig.colonyEnabled ? "on" : "off")
				.append(", no crises for small colonies: ").append(CassConfig.smallColonyGate ? "on" : "off")
				.append(" (none above size ").append(CassConfig.gateSize).append(", at most ")
				.append(CassConfig.gateCount).append(" at size ").append(CassConfig.gateSize).append(")")
				.append(", reveal nexus: ").append(CassConfig.revealNexus ? "on" : "off").append("\n");

		sb.append("Military module: ").append(CassConfig.militaryEnabled ? "on" : "off")
				.append(", enemy CR recovery after fighting you: x").append(CassConfig.crRecoveryMult)
				.append(" for ").append(CassConfig.crBuffDays).append(" days\n");

		int[] sizes = new int[11];
		for (MarketAPI market : Misc.getPlayerMarkets(false)) {
			sizes[Math.min(10, market.getSize())]++;
		}
		sb.append("Your colonies by size:");
		for (int i = 1; i <= 10; i++) {
			if (sizes[i] > 0) sb.append(" ").append(sizes[i]).append("x size ").append(i);
		}
		sb.append("\n");
		sb.append("Crises held off: ").append(FledglingColoniesFactor.isActive() ? "yes" : "no").append("\n");

		HostileActivityEventIntel intel = HostileActivityEventIntel.get();
		if (intel != null) {
			sb.append("Crisis bar: ").append(intel.getProgress()).append(" / ").append(intel.getMaxProgress())
					.append(", ").append(intel.getMonthlyProgress()).append(" per month");
		} else {
			sb.append("Colony crises event not started yet.");
		}
		Console.showMessage(sb.toString());
		return CommandResult.SUCCESS;
	}
}
