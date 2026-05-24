package com.msave.core.sync;

import java.nio.file.Path;

/**
 * Identidade e caminhos locais de um mundo para uma operacao de sincronizacao.
 *
 * @param worldId           UUID estavel do mundo (base dos nomes na nuvem)
 * @param worldName         nome visivel do mundo
 * @param minecraftVersion  versao do cliente atual (ex.: "1.21")
 * @param worldDir          pasta local saves/&lt;mundo&gt;
 * @param workDir           pasta temporaria para preparar/baixar o zip
 * @param localManifestFile manifesto da ultima sincronizacao, em cache local
 */
public record SyncContext(
        String worldId,
        String worldName,
        String minecraftVersion,
        Path worldDir,
        Path workDir,
        Path localManifestFile
) {}
