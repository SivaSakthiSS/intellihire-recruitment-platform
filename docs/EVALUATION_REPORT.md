# IntelliHire — Matching Engine Research Methodology & Evaluation Report

## 1. Objective
Evaluate the proposed **Java-based Hybrid Matching Engine** against two classical baselines:
1. **Basic Keyword Matching** (`KeywordBaselineMatcher`)
2. **TF-IDF + Cosine Similarity** (`TfIdfLuceneSimilarityProvider` using Apache Lucene `StandardAnalyzer`)
3. **Proposed Hybrid Matching Engine** (`HybridMatchingEngine`)

## 2. Hybrid Scoring Formulation
$$\text{FinalScore} = 0.30 \cdot S_{\text{semantic}} + 0.35 \cdot S_{\text{skill}} + 0.15 \cdot S_{\text{exp}} + 0.10 \cdot S_{\text{edu}} + 0.10 \cdot S_{\text{projCert}}$$

All sub-scores are normalized to $[0, 100]$. Weights are configurable experimental parameters stored in `platform_settings`. Protected attributes (`fullName`, `email`, `gender`, `age`, `photo`, `religion`, `caste`) are structurally excluded by `AnonymizedCandidateInput`.

## 3. Measured Benchmark Results (`MatchingEvaluationServiceTest`)
Evaluated on the curated 5-candidate labeled benchmark (`K = 3`, `3` relevant ground-truth candidates, `2` non-relevant candidates) via `mvn -o test -Dtest=MatchingEvaluationServiceTest`:

| Approach | Precision@3 | Recall@3 | F1 | NDCG@3 | MRR | Avg Time (ms) |
|---|---:|---:|---:|---:|---:|---:|
| 1. Basic Keyword Matching | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 0.2428 |
| 2. TF-IDF Cosine (Lucene) | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 19.4963 |
| 3. Proposed Hybrid Engine | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 1.0000 | 8.7319 |

*Note on timing:* Method 2 includes cold `StandardAnalyzer` initialization on the first invocation in the JVM; subsequent calls in Method 3 reuse warm JVM state (`8.73 ms` average per candidate-job pair, well below the 500 ms target).

## 4. Fairness & Perturbation Verification
Verified via `FairnessEvaluationService` and `HybridMatchingEngineTest`:
- **Protected-Attribute Invariance:** `100.0%` pass rate, `0.00` maximum score drift.
- **Unrelated-Skill Guard:** Counterfactual simulation (`MatchingControllerIntegrationTest`) confirms adding an unrelated skill (`Photoshop` for a Java backend role) yields `<= 0.0` score delta.

## 5. Limitations & Future Enhancements
- **Benchmark Scale:** The built-in curated benchmark (`N = 5`) validates ranking correctness, metric computation, and latency; larger manually annotated resume-job corpora (with synonym-only and borderline-experience edge cases) are recommended for publication-grade statistical significance testing.
- **ONNX Sentence Embeddings:** `OnnxEmbeddingSimilarityProvider` is architected as a replaceable adapter (`-Ponnx` Maven profile) for `all-MiniLM-L6-v2` (Apache-2.0) and falls back cleanly to Lucene TF-IDF when no local `.onnx` model and WordPiece vocabulary are supplied.
- **Future Work:** Add WordPiece tokenizer bundling for full offline ONNX inference, email verification/SMTP notifications, and multi-tenant organization support.
