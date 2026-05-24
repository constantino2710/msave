package com.msave.fabric;

import com.msave.core.drive.GoogleDriveFactory;
import com.msave.core.sync.PushResult;
import com.msave.core.sync.SyncContext;
import com.msave.core.sync.SyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Orquestra o upload (Fluxo B) fora da thread do jogo. Autentica no Drive de
 * forma preguicosa (so na primeira sincronizacao) e reusa o SyncService.
 * Nunca propaga excecao: falha de rede/credencial apenas vira log.
 */
public final class CloudSync {

    private static final Logger LOGGER = LoggerFactory.getLogger("msave");

    private final Path configDir;
    private final Object lock = new Object();
    private volatile SyncService syncService;
    private boolean unconfiguredWarned;

    public CloudSync(Path configDir) {
        this.configDir = configDir;
    }

    /** Sobe o mundo numa thread de fundo (daemon). Retorna imediatamente. */
    public void pushAsync(SyncContext ctx) {
        Thread thread = new Thread(() -> {
            try {
                SyncService sync = ensureSyncService();
                if (sync == null) {
                    return;
                }
                LOGGER.info("[msave] enviando '{}' para o Drive...", ctx.worldName());
                PushResult result = sync.push(ctx);
                LOGGER.info("[msave] upload de '{}': {}", ctx.worldName(), result);
            } catch (Exception e) {
                LOGGER.error("[msave] falha ao sincronizar o mundo '{}'", ctx.worldName(), e);
            }
        }, "msave-push");
        thread.setDaemon(true);
        thread.start();
    }

    private SyncService ensureSyncService() throws Exception {
        SyncService existing = syncService;
        if (existing != null) {
            return existing;
        }
        synchronized (lock) {
            if (syncService != null) {
                return syncService;
            }
            Path credentials = configDir.resolve("credentials.json");
            if (!Files.exists(credentials)) {
                if (!unconfiguredWarned) {
                    LOGGER.warn("[msave] credentials.json nao encontrado em {} -- upload desativado. "
                            + "Coloque o arquivo nessa pasta para ativar o Cloud Save.", credentials);
                    unconfiguredWarned = true;
                }
                return null;
            }
            Path tokens = configDir.resolve("tokens");
            LOGGER.info("[msave] autenticando no Google Drive (pode abrir o navegador na primeira vez)...");
            syncService = GoogleDriveFactory.syncService(credentials, tokens);
            LOGGER.info("[msave] autenticado no Google Drive.");
            return syncService;
        }
    }
}
