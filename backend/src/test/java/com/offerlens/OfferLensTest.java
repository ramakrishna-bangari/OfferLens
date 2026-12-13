package com.offerlens;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = OfferLensApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "DATABASE_URL=jdbc:h2:mem:offerlenstest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "CORS_ALLOWED_ORIGINS=http://localhost:5173",
        "offerlens.domain-check.enabled=false",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class OfferLensTest {

    private static final String SESSION_A = "session-user-a";
    private static final String SESSION_B = "session-user-b";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void healthReturnsUp() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void legitOfferIsLowRiskAndSessionScoped() throws Exception {
        String body = """
                {
                  "offerText": "Dear Candidate, Razorpay Software Private Limited offers you Software Engineer Intern. Stipend INR 35,000. There is no registration fee or security deposit required. Contact people@razorpay.com.",
                  "companyName": "Razorpay",
                  "companyWebsite": "https://razorpay.com",
                  "senderEmail": "people@razorpay.com"
                }
                """;

        MvcResult res = mvc.perform(post("/api/scans/text")
                        .header("X-Session-Token", SESSION_A)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = mapper.readTree(res.getResponse().getContentAsString());
        String id = json.path("scanId").asText();
        assertEquals("LOW_RISK", json.path("verdict").asText());
        assertTrue(json.path("score").asInt() < 25);
        assertEquals(0, json.path("flags").size());

        mvc.perform(get("/api/scans/" + id).header("X-Session-Token", SESSION_B))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/scans/" + id).header("X-Session-Token", SESSION_B))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/scans/" + id).header("X-Session-Token", SESSION_A))
                .andExpect(status().isNoContent());
    }

    @Test
    void samplePdfsRunThroughFullPipeline() throws Exception {
        Path samplesDir = Path.of("..", "sample-offers");
        String[] files = {"legit_offer.pdf", "suspicious_offer.pdf", "scam_offer.pdf"};

        for (String name : files) {
            Path pdfPath = samplesDir.resolve(name);
            assertTrue(Files.exists(pdfPath), "Missing sample PDF: " + pdfPath);

            MockMultipartFile multipartFile = new MockMultipartFile(
                    "file", name, "application/pdf", Files.readAllBytes(pdfPath)
            );

            MvcResult res = mvc.perform(multipart("/api/scans")
                            .file(multipartFile)
                            .header("X-Session-Token", SESSION_A))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode json = mapper.readTree(res.getResponse().getContentAsString());
            System.out.printf(
                    "PDF=%s | score=%d | verdict=%s | ml=%s (%.4f) | flags=%d%n",
                    name,
                    json.path("score").asInt(),
                    json.path("verdict").asText(),
                    json.path("ml").path("label").asText(),
                    json.path("ml").path("fraudProb").asDouble(),
                    json.path("flags").size()
            );

            if (name.equals("legit_offer.pdf")) {
                assertEquals("LOW_RISK", json.path("verdict").asText());
            } else if (name.equals("scam_offer.pdf")) {
                assertTrue(json.path("score").asInt() >= 65);
            } else if (name.equals("suspicious_offer.pdf")) {
                assertTrue(json.path("flags").size() >= 2);
            }
        }

        Path zaalimaPdf = samplesDir.resolve("Zaalima Offer Letter - BANGARI RAMA KRISHNA.pdf");
        if (Files.exists(zaalimaPdf)) {
            MockMultipartFile mf = new MockMultipartFile(
                    "file", "Zaalima.pdf", "application/pdf", Files.readAllBytes(zaalimaPdf)
            );
            MvcResult res = mvc.perform(multipart("/api/scans")
                            .file(mf)
                            .header("X-Session-Token", SESSION_A))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode json = mapper.readTree(res.getResponse().getContentAsString());
            System.out.printf(
                    "PDF=Zaalima | score=%d | verdict=%s | ml=%s (%.4f) | domain=%s | emailMatch=%s | urls=%s | emails=%s | flags=%d%n",
                    json.path("score").asInt(),
                    json.path("verdict").asText(),
                    json.path("ml").path("label").asText(),
                    json.path("ml").path("fraudProb").asDouble(),
                    json.path("domain").path("domain").asText(),
                    json.path("domain").path("emailMatch").asText(),
                    json.path("urls").toString(),
                    json.path("emails").toString(),
                    json.path("flags").size()
            );
            assertTrue(json.path("text").asText().length() > 250, "OCR/annotations should extract full text");
            assertEquals("zaalima.in", json.path("domain").path("domain").asText());
        }
    }
}
