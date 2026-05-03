package com.contract.compare.service;

import com.contract.compare.dto.CompareRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class IgnoreRuleService {
    
    private static final Pattern DATE_PATTERN_1 = Pattern.compile(
        "\\d{4}[-/年]\\d{1,2}[-/月]\\d{1,2}[日]?");
    private static final Pattern DATE_PATTERN_2 = Pattern.compile(
        "\\d{1,2}[-/月]\\d{1,2}[-/日]\\d{4}[年]?");
    private static final Pattern NUMBER_PATTERN = Pattern.compile(
        "\\d+(\\.\\d+)?([%\\u4e07\\u4ebf\\u5343\\u767e]?)");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    
    public String applyRules(String text, CompareRequest.IgnoreRules rules) {
        if (rules == null) {
            return text;
        }
        
        String result = text;
        
        if (rules.isIgnoreWhitespace()) {
            result = normalizeWhitespace(result);
        }
        
        if (rules.isIgnoreDates()) {
            result = replaceDates(result);
        }
        
        if (rules.isIgnoreNumbers()) {
            result = replaceNumbers(result);
        }
        
        List<String> customPatterns = rules.getCustomPatterns();
        if (customPatterns != null && !customPatterns.isEmpty()) {
            for (String pattern : customPatterns) {
                try {
                    Pattern custom = Pattern.compile(pattern);
                    result = custom.matcher(result).replaceAll("");
                } catch (Exception e) {
                }
            }
        }
        
        return result;
    }
    
    private String normalizeWhitespace(String text) {
        return WHITESPACE_PATTERN.matcher(text).replaceAll(" ").trim();
    }
    
    private String replaceDates(String text) {
        String result = DATE_PATTERN_1.matcher(text).replaceAll("{日期}");
        result = DATE_PATTERN_2.matcher(result).replaceAll("{日期}");
        return result;
    }
    
    private String replaceNumbers(String text) {
        return NUMBER_PATTERN.matcher(text).replaceAll("{数字}");
    }
}
