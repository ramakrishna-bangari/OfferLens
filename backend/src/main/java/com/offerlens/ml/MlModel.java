package com.offerlens.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MlModel {

    private static final Pattern TOKEN_RE = Pattern.compile("\\b\\w\\w+\\b", Pattern.UNICODE_CHARACTER_CLASS);

    private final ObjectMapper mapper;
    private String version = "offerlens-tfidf-lr-v3-kaggle";
    private Map<String, Integer> vocab = Map.of();
    private double[] idf = new double[0];
    private double[] coef = new double[0];
    private double intercept = 0.0;

    public MlModel(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @PostConstruct
    public void load() throws IOException {
        ClassPathResource resource = new ClassPathResource("models/offerlens_model.json");
        if (!resource.exists()) {
            throw new IllegalStateException("Missing model file: models/offerlens_model.json");
        }
        try (InputStream is = resource.getInputStream()) {
            JsonNode root = mapper.readTree(is);
            if (root == null || !root.has("vocabulary") || !root.has("idf") || !root.has("coefficients")) {
                throw new IllegalStateException("Malformed model JSON structure");
            }
            version = root.path("modelVersion").asText("offerlens-tfidf-lr-v3-kaggle");
            intercept = root.path("intercept").asDouble(0.0);
            if (!Double.isFinite(intercept)) {
                throw new IllegalStateException("Invalid model intercept");
            }

            Map<String, Integer> map = new HashMap<>();
            root.path("vocabulary").fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asInt()));
            if (map.isEmpty()) {
                throw new IllegalStateException("Model vocabulary is empty");
            }

            JsonNode idfNode = root.path("idf");
            JsonNode coefNode = root.path("coefficients");
            if (!idfNode.isArray() || !coefNode.isArray() || idfNode.size() != map.size() || coefNode.size() != map.size()) {
                throw new IllegalStateException("Model array dimensions do not match vocabulary size");
            }

            double[] loadedIdf = new double[idfNode.size()];
            double[] loadedCoef = new double[coefNode.size()];
            for (int i = 0; i < idfNode.size(); i++) {
                loadedIdf[i] = idfNode.get(i).asDouble();
                loadedCoef[i] = coefNode.get(i).asDouble();
                if (!Double.isFinite(loadedIdf[i]) || !Double.isFinite(loadedCoef[i])) {
                    throw new IllegalStateException("Non-finite model weight at index " + i);
                }
            }

            this.vocab = map;
            this.idf = loadedIdf;
            this.coef = loadedCoef;
        }
    }

    public MlResult predict(String text) {
        if (text == null || text.isBlank() || vocab.isEmpty()) {
            return new MlResult("INSUFFICIENT_EVIDENCE", 0.5, 0, false, version);
        }

        List<String> tokens = tokenize(text.toLowerCase(Locale.ROOT));
        Map<Integer, Integer> counts = new HashMap<>();

        for (int i = 0; i < tokens.size(); i++) {
            Integer idx1 = vocab.get(tokens.get(i));
            if (idx1 != null) {
                counts.merge(idx1, 1, Integer::sum);
            }
            if (i + 1 < tokens.size()) {
                Integer idx2 = vocab.get(tokens.get(i) + " " + tokens.get(i + 1));
                if (idx2 != null) {
                    counts.merge(idx2, 1, Integer::sum);
                }
            }
        }

        int matched = counts.size();
        if (matched < 2) {
            return new MlResult("INSUFFICIENT_EVIDENCE", 0.5, matched, false, version);
        }

        double sumSq = 0.0;
        double[] weights = new double[matched];
        int[] indices = new int[matched];
        int k = 0;

        for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
            int idx = entry.getKey();
            double w = entry.getValue() * idf[idx];
            indices[k] = idx;
            weights[k] = w;
            sumSq += w * w;
            k++;
        }

        double norm = Math.sqrt(sumSq);
        double z = intercept;
        if (norm > 0.0) {
            for (int i = 0; i < k; i++) {
                z += (weights[i] / norm) * coef[indices[i]];
            }
        }

        double prob = sigmoid(z);
        String label = prob >= 0.65 ? "FRAUDULENT" : prob >= 0.35 ? "SUSPICIOUS" : "LEGITIMATE";
        return new MlResult(label, prob, matched, true, version);
    }

    private List<String> tokenize(String lower) {
        List<String> list = new ArrayList<>();
        Matcher m = TOKEN_RE.matcher(lower);
        while (m.find()) {
            list.add(m.group());
        }
        return list;
    }

    private double sigmoid(double z) {
        if (z >= 0) {
            return 1.0 / (1.0 + Math.exp(-z));
        }
        double ez = Math.exp(z);
        return ez / (1.0 + ez);
    }

    public int vocabSize() {
        return vocab.size();
    }
}
