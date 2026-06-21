package me.sshcrack.local_ai_lib;

import me.sshcrack.local_ai_lib.provider.OllamaLlm;
import me.sshcrack.local_ai_lib.provider.PiperTts;
import me.sshcrack.local_ai_lib.provider.WhisperStt;
import me.sshcrack.mc_talking.api.provider.AiProviderRegistry;

public class LocalAiLib {
    public static final String MOD_ID = "local_ai_lib";

    public LocalAiLib() {
        AiProviderRegistry.register(new WhisperStt());
        AiProviderRegistry.register(new OllamaLlm());
        AiProviderRegistry.register(new PiperTts());
        System.out.println("[LocalAiLib] Registered local AI providers");
    }
}
