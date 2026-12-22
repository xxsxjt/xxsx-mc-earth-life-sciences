package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

final class LifeV097QualityPassTest {
    private static final Pattern MC_FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    private static Path moduleRoot() {
        Path p = Path.of("").toAbsolutePath();
        return Files.exists(p.resolve("src/main/java")) ? p : p.resolve("neoforge-26.1.2");
    }

    @Test
    void singleSlotInputMachinesPreventBottomHopperExtraction() throws IOException {
        String beSource = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/life/LifeBlockEntities.java"),
                StandardCharsets.UTF_8);

        int xrayStart = beSource.indexOf("public static final class XrayMachineBlockEntity");
        int xrayEnd = beSource.indexOf("public static final class IvStandBlockEntity", xrayStart);
        assertTrue(xrayStart > 0 && xrayEnd > xrayStart, "XrayMachineBlockEntity block must exist");
        String xrayBody = beSource.substring(xrayStart, xrayEnd);
        assertTrue(xrayBody.contains("public int outputSlotStart()") && xrayBody.contains("return items.size();"),
                "XrayMachineBlockEntity must override outputSlotStart() -> items.size() so hoppers cannot steal input charts");

        int anesStart = beSource.indexOf("public static final class AnesthesiaMachineBlockEntity");
        int anesEnd = beSource.indexOf("public static final class ClinicDeskBlockEntity", anesStart);
        assertTrue(anesStart > 0 && anesEnd > anesStart, "AnesthesiaMachineBlockEntity block must exist");
        String anesBody = beSource.substring(anesStart, anesEnd);
        assertTrue(anesBody.contains("public int outputSlotStart()") && anesBody.contains("return items.size();"),
                "AnesthesiaMachineBlockEntity must override outputSlotStart() -> items.size() so hoppers cannot steal unused fuel");
    }

    @Test
    void jeiPluginRegistersInfoForAllTwelveDevices() throws IOException {
        String jeiSource = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/life/integration/jei/LifeSciencesJeiPlugin.java"),
                StandardCharsets.UTF_8);
        List<String> allDevices = List.of(
                "INCUBATOR", "FERMENTER", "CENTRIFUGE", "GENE_SEQUENCER",
                "BREEDING_STATION", "SEED_BANK", "PCR_CYCLER", "GENE_EDITOR",
                "CLINIC_DESK", "XRAY_MACHINE", "IV_STAND", "ANESTHESIA_MACHINE"
        );
        for (String dev : allDevices) {
            assertTrue(jeiSource.contains("new ItemStack(EarthLifeSciences." + dev + ".get())"),
                    "LifeSciencesJeiPlugin must register JEI item info for " + dev);
        }
    }

    @Test
    void guideToggleButtonUsesStandard16x16BoundsAndSyncedHitbox() throws IOException {
        String clientSource = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/life/client/EarthLifeSciencesClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(clientSource.contains(".bounds(this.leftPos + 154, this.topPos + 3, 16, 16)"),
                "[?] guide button must use exact 16x16 bounds");
        assertTrue(clientSource.contains("this.isHovering(154, 3, 16, 16, mouseX, mouseY)"),
                "[?] guide hover hitbox must match 16x16 bounds");
    }

    @Test
    void langFilesHaveValidMinecraftFormatSpecifiersAndPlaceholderParity() throws IOException {
        JsonObject en = JsonParser.parseString(Files.readString(
                moduleRoot().resolve("src/main/resources/assets/earth_life_sciences/lang/en_us.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject zh = JsonParser.parseString(Files.readString(
                moduleRoot().resolve("src/main/resources/assets/earth_life_sciences/lang/zh_cn.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(en.keySet(), zh.keySet(), "en_us and zh_cn must have identical keys");
        for (Map.Entry<String, JsonElement> e : en.entrySet()) {
            String k = e.getKey();
            int cEn = validateMcFormat(k, "en_us", e.getValue().getAsString());
            int cZh = validateMcFormat(k, "zh_cn", zh.get(k).getAsString());
            assertEquals(cEn, cZh, "Placeholder count mismatch for lang key " + k);
        }
    }

    private static int validateMcFormat(String key, String lang, String val) {
        Matcher m = MC_FORMAT.matcher(val);
        int idx = 0;
        int max = 0;
        while (m.find()) {
            String pos = m.group(1);
            String spec = m.group(2);
            if ("%".equals(spec)) continue;
            assertEquals("s", spec, "Invalid MC TranslatableContents specifier '" + m.group(0) + "' in " + lang + " key " + key);
            if (pos != null) {
                max = Math.max(max, Integer.parseInt(pos));
            } else {
                idx++;
                max = Math.max(max, idx);
            }
        }
        return max;
    }
}
