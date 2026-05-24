package com.msave.core.drive;

import com.msave.core.manifest.Manifest;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Abstracao do armazenamento na nuvem de um mundo (zip + manifesto).
 * Permite que o {@link com.msave.core.sync.SyncService} seja testado sem depender
 * do Google Drive real; o {@link DriveStorageService} e a implementacao de producao.
 */
public interface CloudStorage {

    /** Le o manifesto remoto do mundo, ou vazio se ele ainda nao existe na nuvem. */
    Optional<Manifest> fetchManifest(String worldId) throws IOException;

    /** Baixa o zip remoto do mundo para {@code targetZip}. Lanca IOException se nao existir. */
    void downloadWorld(String worldId, Path targetZip) throws IOException;

    /** Sobe (cria ou atualiza) o zip do mundo e o manifesto associado. */
    void uploadWorld(String worldId, Path zipFile, Manifest manifest) throws IOException;
}
