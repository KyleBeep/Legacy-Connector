# 1.20.2 to 1.20.6: batch 2, paused 2027-01-02

Paused for the priority versions (1.7.10, 1.12.2, 1.16.5, 1.20.1). The drive sets for 1.20.2 to 1.20.6 passed.

Done in this batch: settings list constructors (20.3 to 20.6), jigsaw structure constructor and getPoolAliases, suspicious stew saves and list codec,
ModelDataManager$Active, loadResourcePacks and I18nExtension. None was run in a game, and CheckJar was not re-run on the jars.

Open:
- Link check: the CheckJar logs this list came from predate several fixes (the pack supplier of 20.2 to 20.4 was already fixed). Run it again before picking more.
- PuzzlesLib: `IRecipeOutputExtension.accept` in its 20.4 shape, and its tag providers (datagen only).
- amendments against moonlight, and puffish_skills/pandalib packet or criterion shapes (one mod each).
- Release 1.20.5: check that no class row is still only in a folder its stage does not read.
- Driver, not settled: AE2's grid node initialised twice and a Traveler's Backpack menu slot out of range. The driver now logs `DRIVE REVIVED` and `DRIVE STACK`.
