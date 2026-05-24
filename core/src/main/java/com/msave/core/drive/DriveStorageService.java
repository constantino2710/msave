package com.msave.core.drive;

import com.google.api.client.http.AbstractInputStreamContent;
import com.google.api.client.http.ByteArrayContent;
import com.google.api.client.http.FileContent;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.msave.core.manifest.Manifest;
import com.msave.core.manifest.ManifestService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Implementacao de {@link CloudStorage} sobre a AppFolder oculta do Google Drive.
 * Convencao de nomes na nuvem: {@code <worldId>.zip} e {@code <worldId>_manifest.json}.
 */
public final class DriveStorageService implements CloudStorage {

    private static final String APP_FOLDER = "appDataFolder";

    private final Drive drive;
    private final ManifestService manifests;

    public DriveStorageService(Drive drive, ManifestService manifests) {
        this.drive = drive;
        this.manifests = manifests;
    }

    @Override
    public Optional<Manifest> fetchManifest(String worldId) throws IOException {
        Optional<File> remote = findByName(manifestName(worldId));
        if (remote.isEmpty()) {
            return Optional.empty();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        drive.files().get(remote.get().getId()).executeMediaAndDownloadTo(out);
        return Optional.of(manifests.fromBytes(out.toByteArray()));
    }

    @Override
    public void downloadWorld(String worldId, Path targetZip) throws IOException {
        File remote = findByName(zipName(worldId))
                .orElseThrow(() -> new IOException("Zip remoto nao encontrado para o mundo: " + worldId));
        Path parent = targetZip.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (OutputStream os = Files.newOutputStream(targetZip)) {
            drive.files().get(remote.getId()).executeMediaAndDownloadTo(os);
        }
    }

    @Override
    public void uploadWorld(String worldId, Path zipFile, Manifest manifest) throws IOException {
        upsert(zipName(worldId), new FileContent("application/zip", zipFile.toFile()));
        upsert(manifestName(worldId), new ByteArrayContent("application/json", manifests.toBytes(manifest)));
    }

    private void upsert(String name, AbstractInputStreamContent content) throws IOException {
        Optional<File> existing = findByName(name);
        if (existing.isPresent()) {
            drive.files().update(existing.get().getId(), new File(), content)
                    .setFields("id")
                    .execute();
        } else {
            File metadata = new File()
                    .setName(name)
                    .setParents(List.of(APP_FOLDER));
            drive.files().create(metadata, content)
                    .setFields("id")
                    .execute();
        }
    }

    private Optional<File> findByName(String name) throws IOException {
        FileList list = drive.files().list()
                .setSpaces(APP_FOLDER)
                .setQ("name = '" + name + "' and trashed = false")
                .setFields("files(id, name, modifiedTime)")
                .setPageSize(10)
                .execute();
        List<File> files = list.getFiles();
        if (files == null || files.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(files.get(0));
    }

    private static String zipName(String worldId) {
        return worldId + ".zip";
    }

    private static String manifestName(String worldId) {
        return worldId + "_manifest.json";
    }
}
