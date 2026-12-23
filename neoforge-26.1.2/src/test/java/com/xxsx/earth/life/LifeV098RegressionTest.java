package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.*;

import com.xxsx.earth.core.energy.EnergyRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * v0.9.8 regression tests covering:
 * 1) pullNetworkEnergy src.canExtract() + electrical type guard (while preserving PoweredMachineBlockEntity canExtract=false/extract=0L)
 * 2) Incubator & Centrifuge early-return progress/rotorRpm/boost dirty tracking without redundant per-tick setChanged()
 * 3) Side-docked [?] visual guide panel X left/right flip + viewport clamping across init/background/tooltips
 * 4) Version sync 0.9.8 across build.gradle and neoforge.mods.toml
 */
final class LifeV098RegressionTest {

    private static Path moduleRoot() {
        Path p = Path.of("").toAbsolutePath();
        return Files.exists(p.resolve("src/main/java")) ? p : p.resolve("neoforge-26.1.2");
    }

    @Test
    void pullNetworkEnergySourceGuardRequiresExtractableElectricalCharge() {
        String elec = EnergyRegistry.ELECTRICAL_CHARGE_ID;
        String thermal = EnergyRegistry.THERMAL_HEAT_ID;

        assertTrue(LifeDeviceMechanics.canPullElectricalSource(true, elec, elec));
        assertFalse(LifeDeviceMechanics.canPullElectricalSource(false, elec, elec),
                "Sources with canExtract()==false must be rejected");
        assertFalse(LifeDeviceMechanics.canPullElectricalSource(true, thermal, elec),
                "Non-electrical energy storages must be rejected");
        assertFalse(LifeDeviceMechanics.canPullElectricalSource(true, null, elec));
    }

    @Test
    void progressOrAuxDirtyDetectorTriggersOnlyOnRealMutations() {
        assertFalse(LifeDeviceMechanics.didProgressOrAuxChange(0, 0, 0, 0),
                "Steady-state idle tick must not trigger redundant setChanged()");
        assertTrue(LifeDeviceMechanics.didProgressOrAuxChange(25, 0, 0, 0),
                "Resetting progress to 0 on early return must mark dirty");
        assertTrue(LifeDeviceMechanics.didProgressOrAuxChange(0, 0, 12000, 11850),
                "Spinning down centrifuge rotorRpm must mark dirty");
        assertTrue(LifeDeviceMechanics.didProgressOrAuxChange(0, 0, 10, 9),
                "Decrementing sterileBoostTicks must mark dirty");
    }

    @Test
    void guidePanelXFlipsLeftWhenRightOverflowsAndClampsInsideNarrowViewports() {
        // Wide viewport: docks right
        assertEquals(412, LifeDeviceMechanics.computeGuidePanelX(232, 176, 132, 640));

        // Shifted viewport where right overflows but left fits cleanly
        int flippedLeft = LifeDeviceMechanics.computeGuidePanelX(180, 176, 132, 420);
        assertEquals(44, flippedLeft);
        assertTrue(flippedLeft >= 4 && flippedLeft + 132 + 4 <= 420);

        // Tight centered viewport: clamps inside [4, screenWidth - panelWidth - 4]
        int clamped = LifeDeviceMechanics.computeGuidePanelX(132, 176, 132, 440);
        assertTrue(clamped >= 4, "Clamped X must never go negative");
        assertTrue(clamped + 132 + 4 <= 440, "Clamped panel must fit within screen width");

        // Ultra-narrow viewport fallback
        assertEquals(4, LifeDeviceMechanics.computeGuidePanelX(10, 176, 132, 120));
    }

    @Test
    void blockEntityAndClientSourcesWireAllV098FixesAndPreserveEnergyContract() throws IOException {
        String be = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/life/LifeBlockEntities.java"),
                StandardCharsets.UTF_8);

        assertTrue(be.contains("LifeDeviceMechanics.canPullElectricalSource(")
                        && be.contains("src.canExtract()"),
                "pullNetworkEnergy must check src.canExtract() before transferDirect");
        assertTrue(be.contains("public boolean canExtract() {\n            return false;\n        }"),
                "PoweredMachineBlockEntity must preserve canExtract() == false");
        assertTrue(be.contains("public long extract(long maxAmount, boolean simulate) {\n            return 0L;\n        }"),
                "PoweredMachineBlockEntity must preserve extract(...) == 0L");
        assertEquals(7, countMatches(be, "\\bdidProgressOrAuxChange\\("),
                "Incubator (4) and Centrifuge (3) early-return branches must guard setChanged() with didProgressOrAuxChange");

        String cli = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/life/client/EarthLifeSciencesClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(cli.contains("LifeDeviceMechanics.computeGuidePanelX("),
                "Client must delegate guide panel X to computeGuidePanelX");
        assertEquals(3, countMatches(cli, "\\bint gx = guidePanelX\\(\\);"),
                "init, extractBackground, and renderGuideTooltips must all use guidePanelX()");
        assertTrue(cli.contains(".bounds(this.leftPos + 154, this.topPos + 3, 16, 16)"),
                "[?] toggle button bounds must stay synced");
        assertTrue(cli.contains("this.isHovering(154, 3, 16, 16, mouseX, mouseY)"),
                "[?] toggle button hover hitbox must stay synced");
    }

    @Test
    void versionSyncedTo098AcrossBuildAndModsToml() throws IOException {
        String gradle = Files.readString(moduleRoot().resolve("build.gradle"), StandardCharsets.UTF_8);
        String toml = Files.readString(
                moduleRoot().resolve("src/main/resources/META-INF/neoforge.mods.toml"),
                StandardCharsets.UTF_8);
        assertTrue(gradle.contains("version = '0.9.8'"));
        assertTrue(toml.contains("version=\"0.9.8\""));
    }

    private static int countMatches(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }
}
