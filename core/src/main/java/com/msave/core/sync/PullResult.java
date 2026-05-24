package com.msave.core.sync;

/** Resultado do Fluxo A (entrada no menu / decisao de download). */
public enum PullResult {
    /** Mundo ainda nao existe na nuvem. */
    NO_REMOTE,
    /** Versao remota e mais nova que o cliente; download bloqueado (risco de downgrade). */
    BLOCKED_DOWNGRADE,
    /** Local e nuvem tem o mesmo conteudo. */
    UP_TO_DATE,
    /** Zip remoto baixado e extraido em saves/. */
    DOWNLOADED,
    /** Local esta mais novo que a nuvem; nada baixado (pendente de upload). */
    LOCAL_AHEAD,
    /** Ha dados locais sem registro de sincronizacao e a nuvem e mais nova; resolver via UI. */
    CONFLICT
}
