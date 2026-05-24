package com.msave.core.sync;

import com.msave.core.checksum.ChecksumService;
import com.msave.core.drive.CloudStorage;
import com.msave.core.manifest.Manifest;
import com.msave.core.manifest.ManifestService;
import com.msave.core.zip.ZipService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyncServiceTest {

    private final ZipService zip = new ZipService();
    private final ChecksumService checksum = new ChecksumService();
    private final ManifestService manifests = new ManifestService();

    private SyncContext ctxAt(Path base, String version) {
        return new SyncContext(
                "w-1",
                "Mundo",
                version,
                base.resolve("world"),
                base.resolve("work"),
                base.resolve("manifest.json")
        );
    }

    private static void writeWorld(Path worldDir, String file, String content) throws IOException {
        Files.createDirectories(worldDir);
        Files.writeString(worldDir.resolve(file), content);
    }

    @Test
    void pushUploadsNewWorldAndCachesManifest(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);
        SyncContext ctx = ctxAt(tmp, "1.21");
        writeWorld(ctx.worldDir(), "level.dat", "data-A");

        assertEquals(PushResult.UPLOADED, sync.push(ctx));
        assertEquals(1, cloud.uploads);
        assertTrue(Files.exists(ctx.localManifestFile()));
        assertTrue(cloud.fetchManifest("w-1").isPresent());
    }

    @Test
    void pushSkipsWhenContentUnchanged(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);
        SyncContext ctx = ctxAt(tmp, "1.21");
        writeWorld(ctx.worldDir(), "level.dat", "data-A");

        assertEquals(PushResult.UPLOADED, sync.push(ctx));
        assertEquals(PushResult.SKIPPED_UNCHANGED, sync.push(ctx));
        assertEquals(1, cloud.uploads, "segundo push identico nao deveria reenviar");
    }

    @Test
    void pullDownloadsWhenNoLocalWorld(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);

        SyncContext a = ctxAt(tmp.resolve("A"), "1.21");
        writeWorld(a.worldDir(), "level.dat", "world-data");
        sync.push(a);

        SyncContext b = ctxAt(tmp.resolve("B"), "1.21");
        assertEquals(PullResult.DOWNLOADED, sync.pull(b));
        assertEquals("world-data", Files.readString(b.worldDir().resolve("level.dat")));
        assertTrue(Files.exists(b.localManifestFile()));
    }

    @Test
    void pullBlocksDowngradeWhenRemoteVersionNewer(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);

        SyncContext a = ctxAt(tmp.resolve("A"), "1.22");
        writeWorld(a.worldDir(), "level.dat", "x");
        sync.push(a);

        SyncContext b = ctxAt(tmp.resolve("B"), "1.21");
        assertEquals(PullResult.BLOCKED_DOWNGRADE, sync.pull(b));
        assertFalse(Files.exists(b.worldDir().resolve("level.dat")));
    }

    @Test
    void pullReportsUpToDateAfterDownload(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);

        SyncContext a = ctxAt(tmp.resolve("A"), "1.21");
        writeWorld(a.worldDir(), "level.dat", "x");
        sync.push(a);

        SyncContext b = ctxAt(tmp.resolve("B"), "1.21");
        assertEquals(PullResult.DOWNLOADED, sync.pull(b));
        assertEquals(PullResult.UP_TO_DATE, sync.pull(b));
        assertEquals(1, cloud.downloads, "segundo pull ja sincronizado nao deveria baixar");
    }

    @Test
    void pullReportsConflictWhenLocalDataHasNoManifest(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);

        SyncContext a = ctxAt(tmp.resolve("A"), "1.21");
        writeWorld(a.worldDir(), "level.dat", "remote");
        sync.push(a);

        SyncContext b = ctxAt(tmp.resolve("B"), "1.21");
        writeWorld(b.worldDir(), "level.dat", "local-sem-registro");
        assertEquals(PullResult.CONFLICT, sync.pull(b));
        assertEquals(0, cloud.downloads);
        assertEquals("local-sem-registro", Files.readString(b.worldDir().resolve("level.dat")));
    }

    @Test
    void pullReportsLocalAheadWhenLocalManifestIsNewer(@TempDir Path tmp) throws Exception {
        FakeCloud cloud = new FakeCloud();
        SyncService sync = new SyncService(cloud, zip, checksum, manifests);

        SyncContext a = ctxAt(tmp.resolve("A"), "1.21");
        writeWorld(a.worldDir(), "level.dat", "remote");
        sync.push(a);

        SyncContext b = ctxAt(tmp.resolve("B"), "1.21");
        // Manifesto local mais novo que a nuvem e com hash diferente => local na frente.
        manifests.writeToFile(
                new Manifest("w-1", "Mundo", "2999-01-01T00:00:00Z", "1.21", "hash-diferente"),
                b.localManifestFile()
        );
        assertEquals(PullResult.LOCAL_AHEAD, sync.pull(b));
        assertEquals(0, cloud.downloads);
    }

    /** Nuvem em memoria: guarda zip + manifesto e conta operacoes. */
    static final class FakeCloud implements CloudStorage {
        final Map<String, byte[]> zips = new HashMap<>();
        final Map<String, Manifest> remoteManifests = new HashMap<>();
        int uploads = 0;
        int downloads = 0;

        @Override
        public Optional<Manifest> fetchManifest(String worldId) {
            return Optional.ofNullable(remoteManifests.get(worldId));
        }

        @Override
        public void downloadWorld(String worldId, Path targetZip) throws IOException {
            byte[] data = zips.get(worldId);
            if (data == null) {
                throw new IOException("Sem zip remoto: " + worldId);
            }
            downloads++;
            Path parent = targetZip.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(targetZip, data);
        }

        @Override
        public void uploadWorld(String worldId, Path zipFile, Manifest manifest) throws IOException {
            uploads++;
            zips.put(worldId, Files.readAllBytes(zipFile));
            remoteManifests.put(worldId, manifest);
        }
    }
}
