package com.msave.core.zip;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZipServiceTest {

    private final ZipService zipService = new ZipService();

    @Test
    void zipUnzipRoundtripPreservesContent(@TempDir Path tmp) throws Exception {
        Path source = tmp.resolve("world");
        Path nested = source.resolve("region/sub");
        Files.createDirectories(nested);
        Files.writeString(source.resolve("level.dat"), "binary-stand-in");
        Files.writeString(source.resolve("region/r.0.0.mca"), "region-data");
        Files.writeString(nested.resolve("nested.txt"), "deeply nested");

        Path zip = tmp.resolve("out/world.zip");
        zipService.zipDirectory(source, zip);
        assertTrue(Files.exists(zip));
        assertTrue(Files.size(zip) > 0);

        Path extracted = tmp.resolve("extracted");
        zipService.unzip(zip, extracted);

        assertArrayEquals(
                Files.readAllBytes(source.resolve("level.dat")),
                Files.readAllBytes(extracted.resolve("level.dat"))
        );
        assertArrayEquals(
                Files.readAllBytes(source.resolve("region/r.0.0.mca")),
                Files.readAllBytes(extracted.resolve("region/r.0.0.mca"))
        );
        assertEquals(
                "deeply nested",
                Files.readString(extracted.resolve("region/sub/nested.txt"), StandardCharsets.UTF_8)
        );
    }

    @Test
    void zipFailsWhenSourceIsNotDirectory(@TempDir Path tmp) throws Exception {
        Path file = tmp.resolve("not-a-dir.txt");
        Files.writeString(file, "x");
        assertThrows(java.io.IOException.class,
                () -> zipService.zipDirectory(file, tmp.resolve("out.zip")));
    }
}
