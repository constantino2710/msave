package com.msave.core.cli;

import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.msave.core.checksum.ChecksumService;
import com.msave.core.drive.DriveAuthService;
import com.msave.core.drive.DriveStorageService;
import com.msave.core.manifest.ManifestService;
import com.msave.core.sync.PullResult;
import com.msave.core.sync.PushResult;
import com.msave.core.sync.SyncContext;
import com.msave.core.sync.SyncService;
import com.msave.core.zip.ZipService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

/**
 * Verificacao end-to-end do {@link SyncService} contra o Google Drive REAL.
 * Usa um worldId unico ("verify-&lt;uuid&gt;") para nao colidir com mundos reais e
 * apaga os arquivos de teste da AppFolder ao final (mesmo em caso de falha).
 *
 * Rodar com: ./gradlew :core:verifySync   (abre o navegador para login OAuth)
 */
public final class VerifySync {

    public static void main(String[] args) throws Exception {
        Path credentials = Paths.get(System.getProperty("user.dir"), "credentials.json");
        Path tokens = Paths.get(System.getProperty("user.dir"), "tokens");
        Path tmp = Files.createTempDirectory("msave-verify");
        String worldId = "verify-" + UUID.randomUUID();

        System.out.println("=== Verificacao end-to-end: SyncService + DriveStorageService no Drive real ===");
        System.out.println("worldId de teste : " + worldId);
        System.out.println("dir temporario   : " + tmp);
        System.out.println();

        Drive drive = new DriveAuthService(credentials, tokens).connect();
        System.out.println("[auth] OK");
        System.out.println();

        ManifestService manifests = new ManifestService();
        DriveStorageService storage = new DriveStorageService(drive, manifests);
        SyncService sync = new SyncService(storage, new ZipService(), new ChecksumService(), manifests);

        int failures = 0;
        try {
            // --- Maquina A: mundo com conteudo ---
            Path aWorld = tmp.resolve("A/world");
            Files.createDirectories(aWorld.resolve("region"));
            Files.writeString(aWorld.resolve("level.dat"), "save de teste msave");
            Files.writeString(aWorld.resolve("region/r.0.0.mca"), "dados de regiao");
            SyncContext a = new SyncContext(worldId, "Mundo de Teste", "1.21",
                    aWorld, tmp.resolve("A/work"), tmp.resolve("A/manifest.json"));

            failures += check("1. push inicial", PushResult.UPLOADED, sync.push(a));
            failures += check("2. push sem alteracao", PushResult.SKIPPED_UNCHANGED, sync.push(a));

            // --- Maquina B: vazia, baixa da nuvem ---
            Path bWorld = tmp.resolve("B/world");
            SyncContext b = new SyncContext(worldId, "Mundo de Teste", "1.21",
                    bWorld, tmp.resolve("B/work"), tmp.resolve("B/manifest.json"));

            failures += check("3. pull em maquina nova", PullResult.DOWNLOADED, sync.pull(b));
            failures += checkEquals("4. conteudo level.dat",
                    "save de teste msave", Files.readString(bWorld.resolve("level.dat")));
            failures += checkEquals("5. conteudo region",
                    "dados de regiao", Files.readString(bWorld.resolve("region/r.0.0.mca")));
            failures += check("6. pull ja sincronizado", PullResult.UP_TO_DATE, sync.pull(b));

            // --- Cliente antigo: deve bloquear downgrade ---
            SyncContext older = new SyncContext(worldId, "Mundo de Teste", "1.20",
                    tmp.resolve("C/world"), tmp.resolve("C/work"), tmp.resolve("C/manifest.json"));
            failures += check("7. bloqueio de downgrade", PullResult.BLOCKED_DOWNGRADE, sync.pull(older));
        } finally {
            System.out.println();
            System.out.println("[limpeza] removendo arquivos de teste do Drive...");
            deleteRemote(drive, worldId + ".zip");
            deleteRemote(drive, worldId + "_manifest.json");
        }

        System.out.println();
        if (failures == 0) {
            System.out.println("=== TUDO OK: a camada Drive funciona de verdade. ===");
        } else {
            System.out.println("=== " + failures + " verificacao(oes) FALHARAM. ===");
            System.exit(1);
        }
    }

    private static int check(String label, Enum<?> expected, Enum<?> actual) {
        boolean ok = expected == actual;
        System.out.printf("  [%s] %s -> esperado=%s, obtido=%s%n",
                ok ? "OK    " : "FALHOU", label, expected, actual);
        return ok ? 0 : 1;
    }

    private static int checkEquals(String label, String expected, String actual) {
        boolean ok = expected.equals(actual);
        System.out.printf("  [%s] %s -> esperado=\"%s\", obtido=\"%s\"%n",
                ok ? "OK    " : "FALHOU", label, expected, actual);
        return ok ? 0 : 1;
    }

    private static void deleteRemote(Drive drive, String name) {
        try {
            FileList list = drive.files().list()
                    .setSpaces("appDataFolder")
                    .setQ("name = '" + name + "' and trashed = false")
                    .setFields("files(id, name)")
                    .execute();
            List<File> files = list.getFiles();
            if (files != null) {
                for (File f : files) {
                    drive.files().delete(f.getId()).execute();
                    System.out.println("    removido: " + f.getName());
                }
            }
        } catch (IOException e) {
            System.out.println("    aviso: falha ao limpar " + name + " (" + e.getMessage() + ")");
        }
    }

    private VerifySync() {
    }
}
