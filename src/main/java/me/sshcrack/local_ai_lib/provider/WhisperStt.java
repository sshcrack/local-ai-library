package me.sshcrack.local_ai_lib.provider;

import me.sshcrack.mc_talking.api.provider.AudioData;
import me.sshcrack.mc_talking.api.provider.SttProvider;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WhisperStt implements SttProvider {
    private String whisperPath = "whisper";
    private String model = "base";
    private final ExecutorService executor;

    public WhisperStt() {
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "whisper-stt");
            t.setDaemon(true);
            return t;
        });
    }

    @Override
    public String providerId() {
        return "whisper";
    }

    @Override
    public String displayName() {
        return "Whisper (Local STT)";
    }

    @Override
    public CompletableFuture<String> transcribe(AudioData audio) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Path tempInput = Files.createTempFile("whisper_input_", ".raw");
                try {
                    Files.write(tempInput, audio.pcm());

                    ProcessBuilder pb = new ProcessBuilder(
                            whisperPath,
                            "--model", model,
                            "--language", "en",
                            "--output-format", "txt",
                            "--input-file", tempInput.toString()
                    );
                    pb.redirectErrorStream(true);
                    Process process = pb.start();

                    StringBuilder output = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(process.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            output.append(line).append("\n");
                        }
                    }

                    int exitCode = process.waitFor();
                    if (exitCode != 0) {
                        throw new RuntimeException("Whisper exited with code " + exitCode);
                    }

                    String result = output.toString().trim();
                    return result.isEmpty() ? "[silence]" : result;
                } finally {
                    Files.deleteIfExists(tempInput);
                }
            } catch (Exception e) {
                throw new RuntimeException("Whisper STT failed", e);
            }
        }, executor);
    }

    public void setWhisperPath(String whisperPath) {
        this.whisperPath = whisperPath;
    }

    public void setModel(String model) {
        this.model = model;
    }
}
