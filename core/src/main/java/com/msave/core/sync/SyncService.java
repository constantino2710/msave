package com.msave.core.sync;

import com.msave.core.checksum.ChecksumService;
import com.msave.core.drive.CloudStorage;
import com.msave.core.manifest.Manifest;
import com.msave.core.manifest.ManifestService;
import com.msave.core.version.MinecraftVersion;
import com.msave.core.zip.ZipService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Orquestra os Fluxos A (download) e B (upload) sobre os servicos do core.
 * Nao conhece o Minecraft: recebe caminhos e versao via {@link SyncContext}, para
 * que os ganchos/Mixins da Fase 5 apenas deleguem o trabalho pesado para ca.
 */
public final class SyncService {

    private final CloudStorage cloud;
    private final ZipService zip;
    private final ChecksumService checksum;
    private final ManifestService manifests;

    public SyncService(CloudStorage cloud, ZipService zip, ChecksumService checksum, ManifestService manifests) {
        this.cloud = cloud;
        this.zip = zip;
        this.checksum = checksum;
        this.manifests = manifests;
    }

    /** Fluxo B: compacta o mundo, compara o hash com a nuvem e sobe se houve alteracao. */
    public PushResult push(SyncContext ctx) throws IOException {
        Path zipFile = ctx.workDir().resolve(ctx.worldId() + ".zip");
        zip.zipDirectory(ctx.worldDir(), zipFile);
        String hash = checksum.sha256(zipFile);

        Optional<Manifest> remote = cloud.fetchManifest(ctx.worldId());
        if (remote.isPresent() && hash.equals(remote.get().fileHash())) {
            saveLocalManifest(ctx, remote.get());
            return PushResult.SKIPPED_UNCHANGED;
        }

        Manifest manifest = new Manifest(
                ctx.worldId(),
                ctx.worldName(),
                Instant.now().toString(),
                ctx.minecraftVersion(),
                hash
        );
        cloud.uploadWorld(ctx.worldId(), zipFile, manifest);
        saveLocalManifest(ctx, manifest);
        return PushResult.UPLOADED;
    }

    /** Fluxo A: decide se baixa o mundo da nuvem, respeitando o bloqueio de downgrade. */
    public PullResult pull(SyncContext ctx) throws IOException {
        Optional<Manifest> remoteOpt = cloud.fetchManifest(ctx.worldId());
        if (remoteOpt.isEmpty()) {
            return PullResult.NO_REMOTE;
        }
        Manifest remote = remoteOpt.get();

        if (MinecraftVersion.parse(remote.minecraftVersion())
                .isNewerThan(MinecraftVersion.parse(ctx.minecraftVersion()))) {
            return PullResult.BLOCKED_DOWNGRADE;
        }

        Optional<Manifest> localOpt = readLocalManifest(ctx);
        if (localOpt.isPresent()) {
            Manifest local = localOpt.get();
            if (local.fileHash().equals(remote.fileHash())) {
                return PullResult.UP_TO_DATE;
            }
            if (isAfter(remote.lastPlayed(), local.lastPlayed())) {
                return download(ctx, remote);
            }
            return PullResult.LOCAL_AHEAD;
        }

        // Sem registro de sincronizacao local: so baixamos quando nao ha dados a perder.
        if (hasContent(ctx.worldDir())) {
            return PullResult.CONFLICT;
        }
        return download(ctx, remote);
    }

    private PullResult download(SyncContext ctx, Manifest remote) throws IOException {
        Path zipFile = ctx.workDir().resolve(ctx.worldId() + ".zip");
        cloud.downloadWorld(ctx.worldId(), zipFile);
        zip.unzip(zipFile, ctx.worldDir());
        saveLocalManifest(ctx, remote);
        return PullResult.DOWNLOADED;
    }

    private Optional<Manifest> readLocalManifest(SyncContext ctx) throws IOException {
        Path file = ctx.localManifestFile();
        if (file == null || !Files.exists(file)) {
            return Optional.empty();
        }
        return Optional.of(manifests.readFromFile(file));
    }

    private void saveLocalManifest(SyncContext ctx, Manifest manifest) throws IOException {
        if (ctx.localManifestFile() != null) {
            manifests.writeToFile(manifest, ctx.localManifestFile());
        }
    }

    private static boolean isAfter(String candidate, String reference) {
        return Instant.parse(candidate).isAfter(Instant.parse(reference));
    }

    private static boolean hasContent(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return false;
        }
        try (Stream<Path> entries = Files.list(dir)) {
            return entries.findAny().isPresent();
        }
    }
}
