package com.contract.compare.dto;

import lombok.Data;
import java.util.List;

@Data
public class CompareRequest {
    
    private String compareType;
    
    private IgnoreRules ignoreRules;
    
    @Data
    public static class IgnoreRules {
        private boolean ignoreWhitespace;
        private boolean ignoreNumbers;
        private boolean ignoreDates;
        private List<String> customPatterns;
    }
}
