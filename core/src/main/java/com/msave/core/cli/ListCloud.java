package com.msave.core.cli;

import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.msave.core.drive.DriveAuthService;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Lista (somente leitura) os arquivos que o msave guardou na AppFolder oculta
 * do Google Drive. Util para confirmar o que o Fluxo B subiu.
 */
public final class ListCloud {

    public static void main(String[] args) throws Exception {
        Path credentials = Paths.get(System.getProperty("user.dir"), "credentials.json");
        Path tokens = Paths.get(System.getProperty("user.dir"), "tokens");

        Drive drive = new DriveAuthService(credentials, tokens).connect();

        FileList list = drive.files().list()
                .setSpaces("appDataFolder")
                .setFields("files(id, name, size, modifiedTime)")
                .setPageSize(100)
                .execute();

        List<File> files = list.getFiles();
        System.out.println("=== AppFolder oculta do msave no seu Google Drive ===");
        if (files == null || files.isEmpty()) {
            System.out.println("(vazio)");
            return;
        }
        for (File f : files) {
            System.out.printf("  %-48s %12s bytes   %s%n",
                    f.getName(),
                    f.getSize() == null ? "?" : f.getSize().toString(),
                    f.getModifiedTime());
        }
        System.out.println("Total: " + files.size() + " arquivo(s).");
    }

    private ListCloud() {
    }
}
