package com.offerlens.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "scans")
@Getter
@Setter
public class Scan {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 64)
    private String sessionToken;

    @Column(nullable = false)
    private String filename;

    private String company;
    private String website;
    private String email;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false, length = 32)
    private String verdict;

    @Column(nullable = false, length = 64)
    private String modelVersion;

    @Column(nullable = false, length = 32)
    private String mlLabel;

    @Column(nullable = false)
    private double fraudProb;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String extractedText;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String reportJson;

    @Column(nullable = false)
    private Instant createdAt;
}
