# Changelog

All notable changes to `xxsx-mc-earth-life-sciences` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.2.4] - 2026-12-08

### Release Purity, Vanilla+ GUI & JEI Patch (Strict §7.5 Compliance — Patch Bump Only)
- **Purged 18 Unobtainable Creative-Only Drug Shells**: Removed 18 dead pharmaceutical items (`anticoagulant`, `anticonvulsant`, `antidepressant`, `antidiabetic`, `antifungal_agent`, `antihypertensive`, `antipsychotic`, `antiviral_agent`, `bronchodilator`, `chemotherapy_agent`, `codeine`, `corticosteroid`, `fentanyl`, `immunosuppressant`, `morphine`, `muscle_relaxant`, `statin`, `thyroxine`) and their dangling lore unlocks from the packaged release JAR. Retained all 12 real machines + 31 obtainable items (43 total, including all 5 fermenter/centrifuge antibiotics + `attenuated_vaccine`, `lidocaine`, `naloxone`, `insulin`).
- **Vanilla+ 256×256 Clinical-Botanical Lab GUI**: Upgraded `LifeMachineScreen` from flat `g.fill` rectangles to a textured 256×256 PNG (`life_machine_gui.png`) rendered via `RenderPipelines.GUI_TEXTURED` with recessed dynamic slot frames and animated progress/EOU gauges (keeping `@IPNPlayerSideOnly`).
- **Optional JEI Integration (`LifeSciencesJeiPlugin`)**: Added `LifeLabRecipeCatalog` (12 real lab workflows across Incubator, Fermenter, Centrifuge, Breeding Station, PCR Cycler, Gene Editor) + JEI category, catalysts, and info pages (`compileOnly` JEI API).
- **BadMat & Lang Cleanup**: Replaced `minecraft:redstone` with `minecraft:copper_ingot` in `centrifuge.json` and `pcr_cycler.json` (0 BadMat) and removed all 12 `[LANG-DUP-NAME]` duplicate `item.*` entries across `en_us`/`zh_cn`.
- **Automated §7.1–§7.5 Compliance Guard**: Added `LifeSciencesStage10ComplianceTest` verifying 43/43 packaged items are genuinely obtainable.

## [Unreleased]

### Added
- Standardized bilingual documentation (`README.md` + `README.zh-CN.md`) and repository governance files (`NOTICE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`).
- Baseline summary: 地球（硬核）系列 · 地球：生命科学 (Earth: Life Sciences) — Biology & Advanced Medicine Expansion (NeoForge 26.1.2).
