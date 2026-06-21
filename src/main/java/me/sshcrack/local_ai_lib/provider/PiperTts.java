package me.sshcrack.local_ai_lib.provider;

import me.sshcrack.mc_talking.api.provider.AudioData;
import me.sshcrack.mc_talking.api.provider.TtsProvider;
import me.sshcrack.mc_talking.api.provider.TtsRequest;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PiperTts implements TtsProvider {
    private String piperPath = "piper";
    private String modelPath = "";
    private final ExecutorService executor;

    public PiperTts() {
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "piper-tts");
            t.setDaemon(true);
            return t;
        });
    }

    @Override
    public String providerId() {
        return "piper";
    }

    @Override
    public String displayName() {
        return "Piper (Local TTS)";
    }

    @Override
    public CompletableFuture<AudioData> synthesize(TtsRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Path tempInput = Files.createTempFile("piper_input_", ".txt");
                Path tempOutput = Files.createTempFile("piper_output_", ".raw");
                try {
                    Files.writeString(tempInput, request.text());

                    ProcessBuilder pb = new ProcessBuilder(
                            piperPath,
                            "--model", modelPath,
                            "--output-raw",
                            "--output-file", tempOutput.toString()
                    );
                    pb.redirectInput(ProcessBuilder.Redirect.from(tempInput.toFile()));
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                    Process process = pb.start();
                    int exitCode = process.waitFor();
                    if (exitCode != 0) {
                        throw new IOException("Piper exited with code " + exitCode);
                    }

                    byte[] pcmData = Files.readAllBytes(tempOutput);
                    return new AudioData(pcmData, 22050, 1);
                } finally {
                    Files.deleteIfExists(tempInput);
                    Files.deleteIfExists(tempOutput);
                }
            } catch (Exception e) {
                throw new RuntimeException("Piper TTS failed", e);
            }
        }, executor);
    }

    public void setPiperPath(String piperPath) {
        this.piperPath = piperPath;
    }

    public void setModelPath(String modelPath) {
        this.modelPath = modelPath;
    }
}
