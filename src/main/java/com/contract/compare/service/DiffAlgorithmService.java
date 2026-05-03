package com.contract.compare.service;

import com.contract.compare.dto.CompareResult;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class DiffAlgorithmService {
    
    private static final Pattern SENTENCE_PATTERN = Pattern.compile(
        "(?<=[。！？.!?])\\s*|(?<=\\n)");
    
    private static final Pattern LINE_PATTERN = Pattern.compile("(?<=\\n)");
    
    public CompareResult compare(String original, String modified, String compareType) {
        CompareResult result = new CompareResult();
        result.setOriginalText(original);
        result.setModifiedText(modified);
        
        List<CompareResult.DiffSegment> diffs;
        CompareResult.CompareStats stats = new CompareResult.CompareStats();
        
        if ("sentence".equals(compareType)) {
            diffs = compareBySentence(original, modified, stats);
        } else if ("line".equals(compareType)) {
            diffs = compareByLine(original, modified, stats);
        } else {
            diffs = compareByChar(original, modified, stats);
        }
        
        result.setDiffs(diffs);
        result.setStats(stats);
        result.setTotalDifferences(stats.getAdditions() + stats.getDeletions());
        
        result.setHtmlDiff(generateInlineHtmlDiff(diffs));
        result.setSideBySideHtml(generateSideBySideHtmlDiff(diffs));
        
        return result;
    }
    
    private List<CompareResult.DiffSegment> compareBySentence(String original, String modified, 
                                                                 CompareResult.CompareStats stats) {
        List<String> originalSentences = splitBySentence(original);
        List<String> modifiedSentences = splitBySentence(modified);
        
        return computeDiff(originalSentences, modifiedSentences, stats);
    }
    
    private List<CompareResult.DiffSegment> compareByLine(String original, String modified,
                                                              CompareResult.CompareStats stats) {
        List<String> originalLines = splitByLine(original);
        List<String> modifiedLines = splitByLine(modified);
        
        return computeDiff(originalLines, modifiedLines, stats);
    }
    
    private List<CompareResult.DiffSegment> compareByChar(String original, String modified,
                                                               CompareResult.CompareStats stats) {
        List<String> originalChars = toCharList(original);
        List<String> modifiedChars = toCharList(modified);
        
        return computeDiff(originalChars, modifiedChars, stats);
    }
    
    private List<String> splitBySentence(String text) {
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }
        String[] sentences = SENTENCE_PATTERN.split(text);
        List<String> result = new ArrayList<>();
        for (String s : sentences) {
            if (!s.trim().isEmpty()) {
                result.add(s);
            }
        }
        return result;
    }
    
    private List<String> splitByLine(String text) {
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }
        String[] lines = LINE_PATTERN.split(text);
        List<String> result = new ArrayList<>();
        for (String l : lines) {
            result.add(l);
        }
        return result;
    }
    
    private List<String> toCharList(String text) {
        List<String> chars = new ArrayList<>();
        if (text != null) {
            for (int i = 0; i < text.length(); i++) {
                chars.add(String.valueOf(text.charAt(i)));
            }
        }
        return chars;
    }
    
    private List<CompareResult.DiffSegment> computeDiff(List<String> original, List<String> modified,
                                                         CompareResult.CompareStats stats) {
        int n = original.size();
        int m = modified.size();
        
        int[][] dp = new int[n + 1][m + 1];
        
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                if (original.get(i - 1).equals(modified.get(j - 1))) {
                    dp[i][j] = dp[i - 1][j - 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i - 1][j], dp[i][j - 1]);
                }
            }
        }
        
        List<CompareResult.DiffSegment> diffs = new ArrayList<>();
        int i = n;
        int j = m;
        int additions = 0;
        int deletions = 0;
        
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && original.get(i - 1).equals(modified.get(j - 1))) {
                diffs.add(createSegment("equal", original.get(i - 1), i, j));
                i--;
                j--;
            } else if (j > 0 && (i == 0 || dp[i][j - 1] >= dp[i - 1][j])) {
                diffs.add(createSegment("insert", modified.get(j - 1), 0, j));
                additions++;
                j--;
            } else if (i > 0) {
                diffs.add(createSegment("delete", original.get(i - 1), i, 0));
                deletions++;
                i--;
            }
        }
        
        Collections.reverse(diffs);
        
        diffs = mergeConsecutiveDiffs(diffs);
        
        int finalAdditions = 0;
        int finalDeletions = 0;
        for (CompareResult.DiffSegment seg : diffs) {
            if ("insert".equals(seg.getType())) finalAdditions++;
            if ("delete".equals(seg.getType())) finalDeletions++;
        }
        
        stats.setAdditions(finalAdditions);
        stats.setDeletions(finalDeletions);
        stats.setTotalSegments(diffs.size());
        
        double totalSegments = diffs.size();
        if (totalSegments > 0) {
            long equalCount = diffs.stream().filter(seg -> "equal".equals(seg.getType())).count();
            stats.setSimilarity(Math.round((equalCount / totalSegments) * 10000.0) / 100.0);
        } else {
            stats.setSimilarity(100.0);
        }
        
        return diffs;
    }
    
    private List<CompareResult.DiffSegment> mergeConsecutiveDiffs(List<CompareResult.DiffSegment> diffs) {
        if (diffs.isEmpty()) return diffs;
        
        List<CompareResult.DiffSegment> merged = new ArrayList<>();
        CompareResult.DiffSegment current = diffs.get(0);
        
        for (int i = 1; i < diffs.size(); i++) {
            CompareResult.DiffSegment next = diffs.get(i);
            
            if (current.getType().equals(next.getType())) {
                current = createSegment(
                    current.getType(),
                    current.getValue() + next.getValue(),
                    current.getOriginalLine(),
                    current.getModifiedLine()
                );
            } else {
                merged.add(current);
                current = next;
            }
        }
        
        merged.add(current);
        return merged;
    }
    
    private CompareResult.DiffSegment createSegment(String type, String value, int originalLine, int modifiedLine) {
        CompareResult.DiffSegment segment = new CompareResult.DiffSegment();
        segment.setType(type);
        segment.setValue(value);
        segment.setOriginalLine(originalLine);
        segment.setModifiedLine(modifiedLine);
        return segment;
    }
    
    private String generateInlineHtmlDiff(List<CompareResult.DiffSegment> diffs) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"diff-inline\">");
        
        for (CompareResult.DiffSegment segment : diffs) {
            String escapedValue = escapeHtml(segment.getValue());
            
            switch (segment.getType()) {
                case "delete":
                    html.append("<span class=\"diff-delete\">").append(escapedValue).append("</span>");
                    break;
                case "insert":
                    html.append("<span class=\"diff-insert\">").append(escapedValue).append("</span>");
                    break;
                case "equal":
                    html.append("<span class=\"diff-equal\">").append(escapedValue).append("</span>");
                    break;
            }
        }
        
        html.append("</div>");
        return html.toString();
    }
    
    private String generateSideBySideHtmlDiff(List<CompareResult.DiffSegment> diffs) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"diff-side-by-side\">");
        html.append("<div class=\"diff-original\">");
        html.append("<div class=\"diff-header\">原文</div>");
        html.append("<div class=\"diff-content\">");
        
        for (CompareResult.DiffSegment segment : diffs) {
            String escapedValue = escapeHtml(segment.getValue());
            
            if ("delete".equals(segment.getType()) || "equal".equals(segment.getType())) {
                String className = "delete".equals(segment.getType()) ? "diff-delete" : "diff-equal";
                html.append("<span class=\"").append(className).append("\">").append(escapedValue).append("</span>");
            }
        }
        
        html.append("</div></div>");
        
        html.append("<div class=\"diff-modified\">");
        html.append("<div class=\"diff-header\">修改文</div>");
        html.append("<div class=\"diff-content\">");
        
        for (CompareResult.DiffSegment segment : diffs) {
            String escapedValue = escapeHtml(segment.getValue());
            
            if ("insert".equals(segment.getType()) || "equal".equals(segment.getType())) {
                String className = "insert".equals(segment.getType()) ? "diff-insert" : "diff-equal";
                html.append("<span class=\"").append(className).append("\">").append(escapedValue).append("</span>");
            }
        }
        
        html.append("</div></div>");
        html.append("</div>");
        return html.toString();
    }
    
    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
}
