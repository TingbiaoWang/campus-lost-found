package com.campus.lostfound.matching.dto;

import com.campus.lostfound.matching.model.MatchScore;
import com.campus.lostfound.report.dto.ReportView;
import java.time.LocalDateTime;

public record MatchView(
        long id,
        ReportView lost,
        ReportView found,
        MatchScore score,
        int ruleVersion,
        LocalDateTime updatedAt) {}
