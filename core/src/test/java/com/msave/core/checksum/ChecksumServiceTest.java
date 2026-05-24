package com.msave.core.checksum;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ChecksumServiceTest {

    private final ChecksumService checksumService = new ChecksumService();

    @Test
    void sha256OfKnownStringMatchesReferenceHash(@TempDir Path tmp) throws Exception {
        Path file = tmp.resolve("hello.txt");
        Files.writeString(file, "Hello, World!", StandardCharsets.UTF_8);

        String hash = checksumService.sha256(file);

        assertEquals(
                "dffd6021bb2bd5b0af676290809ec3a53191dd81c7f70a4b28688a362182986f",
                hash
        );
    }

    @Test
    void sha256IsDifferentForDifferentContent(@TempDir Path tmp) throws Exception {
        Path a = tmp.resolve("a.txt");
        Path b = tmp.resolve("b.txt");
        Files.writeString(a, "conteudo um");
        Files.writeString(b, "conteudo dois");

        assertNotEquals(checksumService.sha256(a), checksumService.sha256(b));
    }

    @Test
    void sha256IsStableForSameContent(@TempDir Path tmp) throws Exception {
        Path file = tmp.resolve("stable.txt");
        Files.writeString(file, "mesmo conteudo");

        assertEquals(checksumService.sha256(file), checksumService.sha256(file));
    }
}
