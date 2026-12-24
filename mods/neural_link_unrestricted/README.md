# Neural Link Unrestricted

The Neural Link skill can switch you into a ship **whether or not it has an officer or AI core**.
Vanilla only links to ships with nobody assigned.

- **Neural Interface** (crewed ships): works on ships with an officer.
- **Neural Integrator** (automated ships): works with or without an AI core installed.
- **Shuttle transfer**: you can transfer command to automated ships during combat like any other ship, with or
  without an AI core. This needs neither the Neural Link skill nor a neural hullmod.

Unchanged from vanilla: for the link, you need the Neural Link skill, both ships need the hullmod, two ships are linked at
a time, transfer delay, OP and deployment costs, the automated ship CR penalty, and hulls that forbid neural links.

Still blocked: the pre-battle "Transfer command for this engagement" option doesn't list automated ships. That
check is in the game's encounter dialog, which many mods replace. Deploy in another ship and transfer by shuttle.

## What happens to the officer or AI core

As with any linked ship, you become its captain as soon as the link forms, not just while you're flying it:
your combat skills apply on both ships and the officer's or core's skills don't. They get their post back when the
link breaks or the battle ends.

If several ships could be the link target, one without an officer is picked first (the same ship vanilla
would pick), then the first deployed. To choose a target, put the hullmod only on your flagship and that ship.

The Neural Link skill's own tooltip still says the destination must not have an officer or AI core; that text is
fixed in the game's code. The hullmod tooltips state the new rule.

## How it works

At game load, `NeuralLinkModPlugin` points both hullmods at subclasses that add `UnrestrictedNeuralLinkScript` to
the battle. That extends vanilla's `NeuralLinkScript` and drops the officer checks from `canLink` and
`updateLinkState`. The game also starts the vanilla script, so the hullmods move the ship's `HAS_NEURAL_LINK` flag to
a private stat, which leaves the vanilla script with nothing to link.

`CommandableAutomated` replaces the `automated` hullmod's effect and undoes the one flag vanilla uses to refuse
automated ships as shuttle destinations. After the shuttle docks, the game's own rules decide who counts as captain,
as for a crewed ship with or without an officer.

The link overwrites the captain on the campaign fleet member too. `CaptainLedger` records who was there and
`CaptainRestorer` puts them back before losses, salvage and officer XP are worked out (every frame in the simulator).

Another mod's hullmod that grants `HAS_NEURAL_LINK` itself still uses vanilla's script and won't link with these two.

## Status

Compiles against the 0.98.5a-RC6 API; **not yet tested in-game**. Try it on a copy of your save first.

## Verify in game

1. `starsector-core/starsector.log` has `Hullmod 'neural_interface' now uses ...` and the same for `neural_integrator` and `automated`.
2. Simulator: flagship with Neural Interface plus an officered ship with it. "Neural Link Active" shows the
   officered ship as target, and the transfer key switches both ways. Leave; the officer is still assigned.
3. The same with an AI core on an automated ship with Neural Integrator.
4. Real battle with each: afterwards the officer and core are still assigned, and the log has
   `Returned command of ... to ...`.
5. Transfer command by shuttle to an automated ship without a core, then to one with a core. You can fly both,
   and after a real battle the core is still installed.
6. Lose or scuttle a linked ship with an AI core: the core shows up in salvage as it would normally.

## Build

```bash
tools/build_mod.sh neural_link_unrestricted
```
