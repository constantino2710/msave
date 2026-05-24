package com.msave.core.zip;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ZipService {

    // 2010-01-01T00:00:00Z: tempo fixo de entrada, bem acima do minimo do formato ZIP (1980).
    private static final long FIXED_ENTRY_TIME = 1262304000000L;

    public Path zipDirectory(Path sourceDir, Path targetZip) throws IOException {
        if (!Files.isDirectory(sourceDir)) {
            throw new IOException("Nao e um diretorio: " + sourceDir);
        }
        Path parent = targetZip.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        List<Path> files;
        try (Stream<Path> walk = Files.walk(sourceDir)) {
            files = walk.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> entryName(sourceDir, p)))
                    .toList();
        }

        try (OutputStream fos = Files.newOutputStream(targetZip);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            for (Path path : files) {
                ZipEntry entry = new ZipEntry(entryName(sourceDir, path));
                // Ordem estavel + tempo fixo => o mesmo conteudo gera bytes identicos,
                // mantendo o checksum SHA-256 estavel para a deduplicacao do Fluxo B.
                entry.setTime(FIXED_ENTRY_TIME);
                zos.putNextEntry(entry);
                Files.copy(path, zos);
                zos.closeEntry();
            }
        }
        return targetZip;
    }

    public void unzip(Path zipFile, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        Path normalizedTarget = targetDir.toAbsolutePath().normalize();

        try (InputStream fis = Files.newInputStream(zipFile);
             ZipInputStream zis = new ZipInputStream(fis)) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path out = targetDir.resolve(entry.getName()).toAbsolutePath().normalize();
                if (!out.startsWith(normalizedTarget)) {
                    throw new IOException("Zip-slip detectado em entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    if (out.getParent() != null) {
                        Files.createDirectories(out.getParent());
                    }
                    Files.copy(zis, out, StandardCopyOption.REPLACE_EXISTING);
                }
                zis.closeEntry();
            }
        }
    }

    private static String entryName(Path sourceDir, Path file) {
        return sourceDir.relativize(file).toString().replace('\\', '/');
    }
}
