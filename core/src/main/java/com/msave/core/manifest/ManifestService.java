package com.msave.core.manifest;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ManifestService {

    private final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .setPrettyPrinting()
            .create();

    public String toJson(Manifest manifest) {
        return gson.toJson(manifest);
    }

    public Manifest fromJson(String json) {
        return gson.fromJson(json, Manifest.class);
    }

    public byte[] toBytes(Manifest manifest) {
        return toJson(manifest).getBytes(StandardCharsets.UTF_8);
    }

    public Manifest fromBytes(byte[] bytes) {
        return fromJson(new String(bytes, StandardCharsets.UTF_8));
    }

    public void writeToFile(Manifest manifest, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, toJson(manifest), StandardCharsets.UTF_8);
    }

    public Manifest readFromFile(Path file) throws IOException {
        return fromJson(Files.readString(file, StandardCharsets.UTF_8));
    }
}
