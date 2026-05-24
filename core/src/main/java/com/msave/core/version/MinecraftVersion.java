package com.msave.core.version;

/**
 * Comparacao de versoes do Minecraft no formato pontilhado ("1.21", "1.20.4").
 * Apenas os digitos iniciais de cada segmento sao considerados; sufixos nao
 * numericos (ex.: snapshots "24w13a") sao tratados como 0 -- suficiente para a
 * regra de bloqueio de downgrade do Fluxo A.
 */
public final class MinecraftVersion implements Comparable<MinecraftVersion> {

    private final int[] parts;
    private final String raw;

    private MinecraftVersion(int[] parts, String raw) {
        this.parts = parts;
        this.raw = raw;
    }

    public static MinecraftVersion parse(String version) {
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Versao do Minecraft vazia");
        }
        String trimmed = version.trim();
        String[] segments = trimmed.split("\\.");
        int[] parts = new int[segments.length];
        for (int i = 0; i < segments.length; i++) {
            parts[i] = leadingInt(segments[i]);
        }
        return new MinecraftVersion(parts, trimmed);
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        int max = Math.max(parts.length, other.parts.length);
        for (int i = 0; i < max; i++) {
            int a = i < parts.length ? parts[i] : 0;
            int b = i < other.parts.length ? other.parts[i] : 0;
            if (a != b) {
                return Integer.compare(a, b);
            }
        }
        return 0;
    }

    public boolean isNewerThan(MinecraftVersion other) {
        return compareTo(other) > 0;
    }

    private static int leadingInt(String segment) {
        int end = 0;
        while (end < segment.length() && Character.isDigit(segment.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : Integer.parseInt(segment.substring(0, end));
    }

    @Override
    public String toString() {
        return raw;
    }
}
