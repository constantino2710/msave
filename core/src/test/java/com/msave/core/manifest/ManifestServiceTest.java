package com.msave.core.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManifestServiceTest {

    private final ManifestService service = new ManifestService();

    private Manifest sample() {
        return new Manifest(
                "uuid-1234",
                "Meu Mundo",
                "2026-05-24T17:00:00Z",
                "26.1.2",
                "dffd6021bb2bd5b0af676290809ec3a53191dd81c7f70a4b28688a362182986f"
        );
    }

    @Test
    void jsonUsesSnakeCaseFieldsAsSpec() {
        String json = service.toJson(sample());
        assertTrue(json.contains("\"world_id\""), "esperava world_id em snake_case: " + json);
        assertTrue(json.contains("\"world_name\""));
        assertTrue(json.contains("\"last_played\""));
        assertTrue(json.contains("\"minecraft_version\""));
        assertTrue(json.contains("\"file_hash\""));
    }

    @Test
    void roundtripJsonPreservesAllFields() {
        Manifest original = sample();
        Manifest decoded = service.fromJson(service.toJson(original));
        assertEquals(original, decoded);
    }

    @Test
    void roundtripFileWriteAndReadPreservesAllFields(@TempDir Path tmp) throws Exception {
        Manifest original = sample();
        Path file = tmp.resolve("nested/manifest.json");
        service.writeToFile(original, file);
        Manifest decoded = service.readFromFile(file);
        assertEquals(original, decoded);
    }
}
