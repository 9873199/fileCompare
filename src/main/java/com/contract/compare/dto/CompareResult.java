package com.contract.compare.dto;

import lombok.Data;
import java.util.List;

@Data
public class CompareResult {
    
    private String originalText;
    private String modifiedText;
    private List<DiffSegment> diffs;
    private int totalDifferences;
    private String htmlDiff;
    private String sideBySideHtml;
    private CompareStats stats;
    
    @Data
    public static class DiffSegment {
        private String type;
        private String value;
        private int originalLine;
        private int modifiedLine;
    }
    
    @Data
    public static class CompareStats {
        private int additions;
        private int deletions;
        private int changes;
        private int totalSegments;
        private double similarity;
    }
}
