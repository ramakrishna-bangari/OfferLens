package com.offerlens.repository;

import com.offerlens.dto.ScanSummary;
import com.offerlens.entity.Scan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ScanRepo extends JpaRepository<Scan, String> {

    @Query("""
            select new com.offerlens.dto.ScanSummary(
                s.id, s.filename, s.company, s.status, s.score,
                s.verdict, s.mlLabel, s.fraudProb, s.modelVersion, s.createdAt
            )
            from Scan s
            where s.sessionToken = :sessionToken
            order by s.createdAt desc
            """)
    List<ScanSummary> findSummariesBySessionToken(@Param("sessionToken") String sessionToken);

    Optional<Scan> findByIdAndSessionToken(String id, String sessionToken);
}
