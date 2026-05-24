package com.msave.core.cli;

import com.google.api.client.http.ByteArrayContent;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.msave.core.drive.DriveAuthService;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;

public final class Main {

    public static void main(String[] args) throws Exception {
        Path credentials = Paths.get(System.getProperty("user.dir"), "credentials.json");
        Path tokens = Paths.get(System.getProperty("user.dir"), "tokens");

        System.out.println("[1/5] Autenticando no Google Drive...");
        System.out.println("      credentials: " + credentials.toAbsolutePath());
        System.out.println("      tokens dir : " + tokens.toAbsolutePath());

        Drive drive = new DriveAuthService(credentials, tokens).connect();
        System.out.println("      [OK] Autenticado");

        System.out.println("[2/5] Enviando hello.txt para a AppFolder...");
        File metadata = new File()
                .setName("hello.txt")
                .setParents(List.of("appDataFolder"));
        ByteArrayContent content = new ByteArrayContent(
                "text/plain",
                ("Hello from msave! Timestamp: " + Instant.now()).getBytes(StandardCharsets.UTF_8)
        );
        File uploaded = drive.files().create(metadata, content)
                .setFields("id, name")
                .execute();
        System.out.println("      [OK] Upload. ID: " + uploaded.getId());

        System.out.println("[3/5] Listando arquivos da AppFolder...");
        FileList list = drive.files().list()
                .setSpaces("appDataFolder")
                .setFields("files(id, name, modifiedTime, size)")
                .setPageSize(20)
                .execute();
        for (File f : list.getFiles()) {
            System.out.println("        - " + f.getName() + " (" + f.getId() + ")");
        }

        System.out.println("[4/5] Baixando hello.txt de volta...");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        drive.files().get(uploaded.getId()).executeMediaAndDownloadTo(out);
        System.out.println("      [OK] Conteudo: " + out.toString(StandardCharsets.UTF_8));

        System.out.println("[5/5] Apagando hello.txt do Drive (limpeza)...");
        drive.files().delete(uploaded.getId()).execute();
        System.out.println("      [OK] Removido");

        System.out.println();
        System.out.println("=== Teste end-to-end OK. OAuth + Drive + AppFolder funcionando. ===");
    }
}
