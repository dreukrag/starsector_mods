# Cass Economy Overhaul — design

Target game version: **0.98.5a-RC6** (API reference in `reference/starfarer-api/`).
Mod id `cass_economy_overhaul`, Java package `dreukrag.casseconomy`.

Three modules, each with its own on/off switch and numbers:

| Module | Package | What it does |
| --- | --- | --- |
| Colony management | `dreukrag.casseconomy.colony` | No colony crises while colonies are small; reveal Remnant nexus |
| Economy | `dreukrag.casseconomy.economy` | More battle credits, pricier AI cores, ship broker contact |
| Military | `dreukrag.casseconomy.military` | AI fleets recover CR more slowly after fighting you |

## Dependencies

- **Required:** none.
- **Optional:** LunaLib 2.1.0 (in-game settings menu). Without it, values come from the mod's
  `data/config/settings.json`.
- **Optional:** Console Commands 4.0.9 (status and debug commands). Commands only load when it is enabled.

## Settings

Every value below is a setting. Where it lives:

1. In game, with LunaLib: Mod Settings menu (Shift+F2). Applies immediately.
2. Without LunaLib: `mods/cass_economy_overhaul/data/config/settings.json`, then restart.
3. With Console Commands: `cass_status` shows the current values and state.

---

## 1. Colony management

### How vanilla decides when a crisis happens

`HostileActivityEventIntel` (the "Colony Crises" event):

- The progress bar runs 0–600 and fills from each faction's monthly points × the colony defense multiplier,
  capped by `ha_maxMonthlyProgress`.
- When progress reaches 500, one faction's crisis is picked (cancelled if progress drops back to 425). The odds are its base
  frequency × its share of the points. The same faction can't be picked twice in a row.
- At 600 the crisis fires, and progress resets to 0–400. The roll favours the low end, so about 133 on average.
- The event starts with your first colony, whatever its size (`HostileActivityManager`).

Changes in 0.98.5: "Escalate crisis" now sets the bar to 595 (was 550). The Sindrian Diktat only adds points while
the new Askonia standoff storyline is in progress.

### What each faction needs (vanilla)

| Faction | Adds points when |
| --- | --- |
| Pirates | Always: biggest colony's size + (10 − its stability) |
| Luddic Path | Pather interest (industries, AI cores, ...), with diminishing returns |
| Luddic Church | Total size of your colonies with a Luddic majority |
| Tri-Tachyon / Sindrian Diktat | A colony of size 4+ making 4+ of a commodity Tri-Tachyon exports (Diktat: only during the Askonia standoff) |
| Hegemony | AI core points; colonies of size 3 or smaller are ignored |
| Persean League | Only with a size 5+ colony, or a size 4 plus 3+ colonies in total |
| Remnant | A nexus in a system with your colonies |

### No crises for small colonies

While **no colony is larger than size 4 and at most one is size 4**, colony crises are held off. A sector-spanning
empire of size 3 colonies with a single size 4 never gets a crisis; a second size 4 (or any size 5) turns them on.

`FledglingColoniesFactor` adds a "Fledgling colonies" row to the Colony Crises event. While the condition holds, its
monthly progress cancels every other recurring factor, so monthly progress is 0. Vanilla then sets the bar to 0 on
each economy tick (`BaseEventIntel.reportEconomyTick`), so no crisis (not even the small pirate raid at 250) can be
picked or fire. The row's tooltip explains why. It switches off by itself as soon as a colony passes the limit.

Raider fleets still roam: they scale with each faction's threat level, not with the bar.

Save safety: the factor is removed in `beforeGameSave` and re-added in `afterGameSave`, and a transient script
re-adds it if the event is created later or rebuilds its factors. Nothing of it is written to the save.

The earlier "one major crisis at a time" gate was dropped in favour of this.

| Setting | Default | Meaning |
| --- | --- | --- |
| `colony_enabled` | true | Module on/off |
| `crisis_smallColonyGate` | true | No crises for small colonies |
| `crisis_gateSize` | 4 | Colonies above this size always allow crises |
| `crisis_gateCount` | 1 | How many colonies may be exactly that size |

### Remnant nexus reveal

The nexus is a Remnant station in the same system as your colony (`RemnantHostileActivityFactor.getRemnantNexus`).
When a nexus is in a system with your colonies, the mod adds a "Remnant Nexus" intel entry (Colony threats) that
points at the station on the map, like the Pather base reveal (`base.makeKnown()`), and raises the station's detected
range so it shows from anywhere in the system (to verify in game). The intel entry is saved with the game.

| Setting | Default |
| --- | --- |
| `crisis_revealNexus` | true |

---

## 2. Economy

NPC factions have no credit balance in the API. Their fleet strength comes from their markets' fleet-size stats, not
from money. So none of these changes make NPCs richer.

Avoid raising **commodity** base prices: that makes supplies and fuel cost more, and battle loot is filled by value,
so you'd get fewer units.

### Battle credits

Vanilla (`FleetEncounterContext.generatePlayerLoot`): battle value = enemy FP lost × `salvageValuePerFP` ×
the player fleet's `Stats.BATTLE_SALVAGE_MULT_FLEET`. A random share of that (`salvageFractionCreditsMin`/`Max`)
becomes credits, and the rest becomes metals, supplies, fuel and heavy machinery.

Only the **credits** go up; commodity and item loot stays vanilla. (Raising `BATTLE_SALVAGE_MULT_FLEET` would
raise both, and raising the credit share alone would take value away from commodity loot.)

The dialog pays the battle credits first, then offers "Pick through the wreckage". Opening that fires
`reportEncounterLootGenerated(context, loot)`, and there we add `context.getCreditsLooted() × (loot_creditMult − 1)`
with a line in the text panel. Nexerelin's battle dialog extends vanilla's and keeps this flow.
Edge case to test: a battle with credits but no loot never opens the loot screen, so it gets no bonus.

| Setting | Default | Meaning |
| --- | --- | --- |
| `economy_enabled` | true | Module on/off |
| `loot_creditMult` | 3.0 | Battle credits × this (loot unchanged) |

### AI cores

Vanilla (`rulecmd/salvage/AICores.java`): credits = the core's base price × the buying faction's `AICoreValueMult`.
Reputation = 15/5/2/1 per Omega/Alpha/Beta/Gamma × the faction's `AICoreRepMult`.

We multiply each core's commodity base price at load, so each faction's credit/rep trade-off stays the same.
Side effect: buying cores costs more too.

| Setting | Default |
| --- | --- |
| `aicore_gammaMult` | 1.5 |
| `aicore_betaMult` | 2.0 |
| `aicore_alphaMult` | 3.0 |
| `aicore_omegaMult` | 1.0 |

### Ship broker contact

A "ship broker" person on every market with a spaceport. Hidden pirate and Pather bases are skipped.
Added to the market's comm directory at game load, the same way vanilla adds contacts.

- Each broker holds **one request: a hull size**. The odds favour destroyers and cruisers, capitals less, frigates rare.
- Fulfil it: pick a ship of that size from your fleet (the game's ship picker) and get paid
  `member.getBaseBuyValue() × broker_payoutMult`. `getBaseBuyValue` counts mounted weapons and wings, before tariffs.
  A new request is rolled straight away.
- **1 story point: re-roll** the request. Always a different size, never a frigate.
- **1 story point: sell any ship**, at the same payout.
- Your flagship can't be sold. An AI core captain is returned to your cargo (as Nexerelin does).

For comparison, Nexerelin's "buy ship" mission (`nex_bShip`) pays `getBaseBuyValue() × buyShipBasePriceMult`, which is
1.6 in `exerelin_config.json`. Its requests go by tech base and other conditions and it appears occasionally.
The broker goes by size and is always there.

| Setting | Default |
| --- | --- |
| `broker_enabled` | true |
| `broker_payoutMult` | 1.6 |
| `broker_weightFrigate` / `Destroyer` / `Cruiser` / `Capital` | 5 / 40 / 40 / 15 |
| `broker_storyPointOptions` | true |

---

## 3. Military

Harrying a disengaging fleet costs each of its ships CR equal to its deployment cost
(`FleetEncounterContext.applyPursuitOption`). AI fleets then recover CR at their normal daily rate
(`getBaseCRRecoveryRatePercentPerDay`).

After any battle the player is in (`reportBattleFinished`), every ship on the other side gets vanilla's own
`CRRecoveryBuff` (the one Emergency Burn uses) multiplying its CR recovery rate. Fighting them again restarts the
timer. Only fleets you've fought are affected. The buff is a vanilla class and expires on its own, and the listener is
transient, so nothing of this mod is saved on fleets (`SlowCRRecoveryListener`).

To verify in game: that NPC fleets' CR recovery actually reads this stat (the repair logic itself is obfuscated).

| Setting | Default | Meaning |
| --- | --- | --- |
| `military_enabled` | true | Module on/off |
| `cr_aiRecoveryMult` | 0.33 | AI CR recovery rate × this |
| `cr_buffDays` | 30 | How long the slower recovery lasts |

---

## Open questions

1. ~~Extended mode?~~ Not played. The `ext_*` settings (salaries, combat bonus pay, tariffs, drops) only apply
   in Extended mode, so the mod ignores them.
2. Defaults above (battle credits ×3, AI cores ×1.5/×2/×3, CR ×0.33 for 30 days) — OK as a starting point?

## Build order

1. Colony management (small-colony crisis gate, nexus reveal) — built
2. Military (CR recovery) — built
3. Economy (battle loot, AI cores, ship broker)
