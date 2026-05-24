package com.msave.fabric;

import com.msave.core.sync.SyncContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Cola entre o jogo e o {@link SyncContext} do core: extrai pasta, nome, versao e
 * worldId a partir de um {@link MinecraftServer} vivo (singleplayer/integrado).
 *
 * O worldId fica num arquivo dentro da propria pasta do mundo, entao ele viaja
 * junto no zip e o mesmo mundo mantem o mesmo id em outra maquina.
 */
public final class WorldSync {

    private static final String WORLD_ID_FILE = "msave-world-id.txt";

    private WorldSync() {
    }

    public static SyncContext contextFor(MinecraftServer server) throws IOException {
        Path worldDir = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        String worldName = server.getWorldData().getLevelName();
        String minecraftVersion = server.getServerVersion();
        String worldId = resolveWorldId(worldDir);

        Path base = FabricLoader.getInstance().getConfigDir().resolve("msave");
        Path workDir = base.resolve("work");
        Path localManifestFile = base.resolve("manifests").resolve(worldId + ".json");

        return new SyncContext(worldId, worldName, minecraftVersion, worldDir, workDir, localManifestFile);
    }

    private static String resolveWorldId(Path worldDir) throws IOException {
        Path idFile = worldDir.resolve(WORLD_ID_FILE);
        if (Files.exists(idFile)) {
            String existing = Files.readString(idFile).trim();
            if (!existing.isEmpty()) {
                return existing;
            }
        }
        String id = UUID.randomUUID().toString();
        Files.writeString(idFile, id);
        return id;
    }
}
