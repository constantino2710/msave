package com.msave.core.version;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftVersionTest {

    @Test
    void newerMinorIsDetected() {
        assertTrue(MinecraftVersion.parse("1.21").isNewerThan(MinecraftVersion.parse("1.20")));
        assertFalse(MinecraftVersion.parse("1.20").isNewerThan(MinecraftVersion.parse("1.21")));
    }

    @Test
    void missingPatchIsTreatedAsZero() {
        assertTrue(MinecraftVersion.parse("1.21.4").isNewerThan(MinecraftVersion.parse("1.21")));
        assertFalse(MinecraftVersion.parse("1.21").isNewerThan(MinecraftVersion.parse("1.21.0")));
    }

    @Test
    void equalVersionsAreNotNewer() {
        assertEquals(0, MinecraftVersion.parse("1.21.1").compareTo(MinecraftVersion.parse("1.21.1")));
        assertFalse(MinecraftVersion.parse("1.21.1").isNewerThan(MinecraftVersion.parse("1.21.1")));
    }

    @Test
    void nonNumericSuffixIsIgnored() {
        assertEquals(0, MinecraftVersion.parse("1.21").compareTo(MinecraftVersion.parse("1.21-pre1")));
    }
}
