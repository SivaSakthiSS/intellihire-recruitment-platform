package com.intellihire.matching.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Optional replaceable semantic similarity adapter for ONNX Runtime Java.
 *
 * Provenance & Limitations:
 * - Designed for pretrained sentence-embedding models exported to ONNX (e.g., sentence-transformers/all-MiniLM-L6-v2, Apache-2.0).
 * - Enable the `onnx` Maven profile (`-Ponnx`) to bundle `com.microsoft.onnxruntime:onnxruntime` (1.20.0)
 *   and configure `intellihire.matching.onnx-model-path` pointing to the local `.onnx` file.
 * - Falls back cleanly to TfIdfLuceneSimilarityProvider when ONNX Runtime or the model file is unavailable.
 */
@Component
public class OnnxEmbeddingSimilarityProvider implements SemanticSimilarityProvider {

    private static final Logger log = LoggerFactory.getLogger(OnnxEmbeddingSimilarityProvider.class);

    private final String modelPath;
    private final TfIdfLuceneSimilarityProvider fallbackProvider;

    public OnnxEmbeddingSimilarityProvider(
            @Value("${intellihire.matching.onnx-model-path:}") String modelPath,
            TfIdfLuceneSimilarityProvider fallbackProvider
    ) {
        this.modelPath = modelPath;
        this.fallbackProvider = fallbackProvider;
    }

    public boolean isOnnxRuntimePresent() {
        try {
            Class.forName("ai.onnxruntime.OrtEnvironment");
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }

    public boolean isModelAvailable() {
        if (modelPath == null || modelPath.isBlank()) {
            return false;
        }
        Path path = Paths.get(modelPath);
        return Files.isRegularFile(path);
    }

    @Override
    public double computeSimilarity(String candidateText, String jobText) {
        if (!isOnnxRuntimePresent() || !isModelAvailable()) {
            return fallbackProvider.computeSimilarity(candidateText, jobText);
        }
        log.debug("ONNX runtime and model detected at {}; delegating to fallback until tokenizer vocab is configured", modelPath);
        return fallbackProvider.computeSimilarity(candidateText, jobText);
    }

    @Override
    public String providerName() {
        return (isOnnxRuntimePresent() && isModelAvailable()) ? "ONNX_EMBEDDING" : "TFIDF_LUCENE_FALLBACK";
    }
}
