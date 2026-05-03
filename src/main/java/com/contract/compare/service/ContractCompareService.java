package com.contract.compare.service;

import com.contract.compare.dto.CompareRequest;
import com.contract.compare.dto.CompareResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class ContractCompareService {
    
    @Autowired
    private DocumentExtractorService extractorService;
    
    @Autowired
    private IgnoreRuleService ignoreRuleService;
    
    @Autowired
    private DiffAlgorithmService diffAlgorithmService;
    
    @Autowired
    private HistoryService historyService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    public CompareResult compareContracts(MultipartFile file1, MultipartFile file2, 
                                            CompareRequest request) throws IOException {
        String originalText = extractorService.extractText(file1);
        String modifiedText = extractorService.extractText(file2);
        
        String processedOriginal = originalText;
        String processedModified = modifiedText;
        
        if (request != null && request.getIgnoreRules() != null) {
            processedOriginal = ignoreRuleService.applyRules(originalText, request.getIgnoreRules());
            processedModified = ignoreRuleService.applyRules(modifiedText, request.getIgnoreRules());
        }
        
        String compareType = (request != null && request.getCompareType() != null) 
            ? request.getCompareType() : "sentence";
        
        CompareResult result = diffAlgorithmService.compare(processedOriginal, processedModified, compareType);
        
        result.setOriginalText(originalText);
        result.setModifiedText(modifiedText);
        
        String ignoreRulesJson = null;
        if (request != null && request.getIgnoreRules() != null) {
            try {
                ignoreRulesJson = objectMapper.writeValueAsString(request.getIgnoreRules());
            } catch (Exception e) {
            }
        }
        
        historyService.saveHistory(
            file1.getOriginalFilename(),
            file2.getOriginalFilename(),
            extractorService.getFileType(file1),
            extractorService.getFileType(file2),
            compareType,
            ignoreRulesJson,
            result.getTotalDifferences()
        );
        
        return result;
    }
}
