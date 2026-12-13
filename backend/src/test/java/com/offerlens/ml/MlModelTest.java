package com.offerlens.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MlModelTest {

    private MlModel model;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() throws Exception {
        mapper = new ObjectMapper();
        model = new MlModel(mapper);
        model.load();
    }

    @Test
    void matchesPythonParityCasesAndHandlesOov() throws Exception {
        assertTrue(model.vocabSize() > 0);
        try (InputStream is = new ClassPathResource("models/model-metadata.json").getInputStream()) {
            JsonNode cases = mapper.readTree(is).path("parityCases");
            assertEquals(5, cases.size());
            for (JsonNode item : cases) {
                String text = item.path("text").asText();
                int expectedMatched = item.path("matchedTokens").asInt();
                double expectedProb = item.path("expectedFraudProbability").asDouble();

                MlResult res = model.predict(text);
                assertEquals(expectedProb, res.fraudProb(), 1e-6);
                if (expectedMatched < 2) {
                    assertFalse(res.sufficientEvidence());
                    assertEquals("INSUFFICIENT_EVIDENCE", res.label());
                } else {
                    assertTrue(res.sufficientEvidence());
                }
            }
        }
    }
}
