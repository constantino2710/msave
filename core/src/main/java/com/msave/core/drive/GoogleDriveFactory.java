package com.msave.core.drive;

import com.google.api.services.drive.Drive;
import com.msave.core.checksum.ChecksumService;
import com.msave.core.manifest.ManifestService;
import com.msave.core.sync.SyncService;
import com.msave.core.zip.ZipService;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/**
 * Monta um {@link SyncService} apoiado no Google Drive a partir das credenciais
 * locais. Encapsula os tipos da API do Google aqui no core, para que os modulos
 * de jogo (Fabric) dependam apenas das classes do proprio core.
 */
public final class GoogleDriveFactory {

    private GoogleDriveFactory() {
    }

    public static SyncService syncService(Path credentialsFile, Path tokensDir)
            throws IOException, GeneralSecurityException {
        ManifestService manifests = new ManifestService();
        Drive drive = new DriveAuthService(credentialsFile, tokensDir).connect();
        CloudStorage storage = new DriveStorageService(drive, manifests);
        return new SyncService(storage, new ZipService(), new ChecksumService(), manifests);
    }
}
