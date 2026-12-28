package de.neokit.launcher.launcher_core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JavaRuntimeManagerTest {

    @Test
    void selectsNewestInstalledRuntimeThatMeetsGameRequirement() {
        List<JavaDetector.JavaInstallation> installations = List.of(
                new JavaDetector.JavaInstallation("java-21", 21),
                new JavaDetector.JavaInstallation("java-25", 25),
                new JavaDetector.JavaInstallation("java-27", 27));

        assertEquals(27, JavaRuntimeManager.findNewestCompatible(installations, 21).orElseThrow().version());
    }

    @Test
    void preservesJavaEightCompatibilityForLegacyGameVersions() {
        List<JavaDetector.JavaInstallation> installations = List.of(
                new JavaDetector.JavaInstallation("java-8", 8),
                new JavaDetector.JavaInstallation("java-11", 11),
                new JavaDetector.JavaInstallation("java-21", 21));

        assertEquals(11, JavaRuntimeManager.findNewestCompatible(installations, 8).orElseThrow().version());
    }
}
