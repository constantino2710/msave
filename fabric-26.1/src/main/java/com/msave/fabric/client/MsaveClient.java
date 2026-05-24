package com.msave.fabric.client;

import com.msave.core.sync.SyncContext;
import com.msave.fabric.CloudSync;
import com.msave.fabric.WorldSync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Ponto de entrada client-side do mod.
 *
 * Fluxo B (Etapa 2b): ao fechar o mundo singleplayer (SERVER_STOPPED), monta o
 * SyncContext e dispara o upload para o Google Drive numa thread de fundo.
 */
public final class MsaveClient implements ClientModInitializer {

    public static final String MOD_ID = "msave";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
        CloudSync cloudSync = new CloudSync(configDir);
        LOGGER.info("[msave] cliente carregado.");

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            try {
                SyncContext ctx = WorldSync.contextFor(server);
                LOGGER.info("[msave] mundo fechado -> id={} nome='{}' versao={} pasta={}",
                        ctx.worldId(), ctx.worldName(), ctx.minecraftVersion(), ctx.worldDir());
                cloudSync.pushAsync(ctx);
            } catch (Exception e) {
                LOGGER.error("[msave] falha ao iniciar a sincronizacao no fechamento do mundo", e);
            }
        });
    }
}
