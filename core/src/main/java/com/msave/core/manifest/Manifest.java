package com.msave.core.manifest;

public record Manifest(
        String worldId,
        String worldName,
        String lastPlayed,
        String minecraftVersion,
        String fileHash
) {}
