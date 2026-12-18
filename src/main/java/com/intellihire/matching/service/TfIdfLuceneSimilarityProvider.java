package com.intellihire.matching.service;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Baseline semantic similarity using Apache Lucene StandardAnalyzer tokenization
 * and sublinear TF-IDF cosine similarity normalized to [0.0, 100.0].
 */
@Component
@Primary
public class TfIdfLuceneSimilarityProvider implements SemanticSimilarityProvider {

    @Override
    public double computeSimilarity(String candidateText, String jobText) {
        if (candidateText == null || candidateText.isBlank() || jobText == null || jobText.isBlank()) {
            return 0.0;
        }

        Map<String, Integer> candidateTf = tokenizeToTermFreq(candidateText);
        Map<String, Integer> jobTf = tokenizeToTermFreq(jobText);

        if (candidateTf.isEmpty() || jobTf.isEmpty()) {
            return 0.0;
        }

        Set<String> vocabulary = new HashSet<>(candidateTf.keySet());
        vocabulary.addAll(jobTf.keySet());

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (String term : vocabulary) {
            int freqA = candidateTf.getOrDefault(term, 0);
            int freqB = jobTf.getOrDefault(term, 0);

            int docFreq = (freqA > 0 ? 1 : 0) + (freqB > 0 ? 1 : 0);
            // Smoothed IDF across the 2-document comparison space
            double idf = 1.0 + Math.log((2.0 + 1.0) / (docFreq + 1.0));

            double weightA = freqA > 0 ? (1.0 + Math.log(freqA)) * idf : 0.0;
            double weightB = freqB > 0 ? (1.0 + Math.log(freqB)) * idf : 0.0;

            dotProduct += weightA * weightB;
            normA += weightA * weightA;
            normB += weightB * weightB;
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        double cosine = dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
        return Math.max(0.0, Math.min(100.0, cosine * 100.0));
    }

    @Override
    public String providerName() {
        return "TFIDF_LUCENE";
    }

    private Map<String, Integer> tokenizeToTermFreq(String text) {
        Map<String, Integer> freqs = new HashMap<>();
        try (Analyzer analyzer = new StandardAnalyzer();
             TokenStream stream = analyzer.tokenStream("content", new StringReader(text))) {
            CharTermAttribute termAttr = stream.addAttribute(CharTermAttribute.class);
            stream.reset();
            while (stream.incrementToken()) {
                String term = termAttr.toString();
                if (term.length() > 1) {
                    freqs.merge(term, 1, Integer::sum);
                }
            }
            stream.end();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to tokenize text with Lucene analyzer", ex);
        }
        return freqs;
    }
}
