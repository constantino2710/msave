package com.msave.core.drive;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

public final class DriveAuthService {

    private static final String APPLICATION_NAME = "Minecraft Cloud Save Mod";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final List<String> SCOPES = List.of(DriveScopes.DRIVE_APPDATA);

    private final Path credentialsFile;
    private final Path tokensDir;

    public DriveAuthService(Path credentialsFile, Path tokensDir) {
        this.credentialsFile = credentialsFile;
        this.tokensDir = tokensDir;
    }

    public Drive connect() throws IOException, GeneralSecurityException {
        if (!Files.exists(credentialsFile)) {
            throw new IOException("credentials.json nao encontrado em: " + credentialsFile.toAbsolutePath());
        }
        Files.createDirectories(tokensDir);

        NetHttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
        Credential credential = authorize(httpTransport);

        return new Drive.Builder(httpTransport, JSON_FACTORY, credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    private Credential authorize(NetHttpTransport httpTransport) throws IOException {
        try (InputStream in = Files.newInputStream(credentialsFile)) {
            GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(
                    JSON_FACTORY, new InputStreamReader(in)
            );

            GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                    httpTransport, JSON_FACTORY, clientSecrets, SCOPES
            )
                    .setDataStoreFactory(new FileDataStoreFactory(tokensDir.toFile()))
                    .setAccessType("offline")
                    .build();

            LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                    .setPort(8888)
                    .build();

            return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
        }
    }
}
