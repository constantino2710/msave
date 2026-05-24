package com.msave.core.sync;

/** Resultado do Fluxo B (saida do mundo / envio para a nuvem). */
public enum PushResult {
    /** Zip enviado e manifesto remoto atualizado. */
    UPLOADED,
    /** Hash identico ao manifesto remoto; upload abortado para poupar banda. */
    SKIPPED_UNCHANGED
}
