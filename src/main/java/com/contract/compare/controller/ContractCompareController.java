package com.contract.compare.controller;

import com.contract.compare.dto.CompareRequest;
import com.contract.compare.dto.CompareResult;
import com.contract.compare.entity.CompareHistory;
import com.contract.compare.service.ContractCompareService;
import com.contract.compare.service.ExportService;
import com.contract.compare.service.HistoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ContractCompareController {
    
    @Autowired
    private ContractCompareService compareService;
    
    @Autowired
    private ExportService exportService;
    
    @Autowired
    private HistoryService historyService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @PostMapping("/compare")
    public ResponseEntity<Map<String, Object>> compare(
            @RequestParam("file1") MultipartFile file1,
            @RequestParam("file2") MultipartFile file2,
            @RequestParam(value = "request", required = false) String requestJson) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (file1.isEmpty() || file2.isEmpty()) {
                response.put("success", false);
                response.put("message", "请上传两个文件");
                return ResponseEntity.badRequest().body(response);
            }
            
            String fileName1 = file1.getOriginalFilename();
            String fileName2 = file2.getOriginalFilename();
            
            if (fileName1 == null || fileName2 == null) {
                response.put("success", false);
                response.put("message", "文件名不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            String ext1 = fileName1.substring(fileName1.lastIndexOf('.') + 1).toLowerCase();
            String ext2 = fileName2.substring(fileName2.lastIndexOf('.') + 1).toLowerCase();
            
            if (!List.of("pdf", "docx").contains(ext1) || !List.of("pdf", "docx").contains(ext2)) {
                response.put("success", false);
                response.put("message", "只支持PDF和DOCX格式");
                return ResponseEntity.badRequest().body(response);
            }
            
            CompareRequest request = null;
            if (requestJson != null && !requestJson.isEmpty()) {
                request = objectMapper.readValue(requestJson, CompareRequest.class);
            }
            
            CompareResult result = compareService.compareContracts(file1, file2, request);
            
            response.put("success", true);
            response.put("data", result);
            response.put("fileName1", fileName1);
            response.put("fileName2", fileName2);
            
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "文件处理失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @PostMapping("/export/html")
    public ResponseEntity<byte[]> exportHtml(
            @RequestBody Map<String, Object> request) {
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resultMap = (Map<String, Object>) request.get("result");
            String fileName1 = (String) request.getOrDefault("fileName1", "文件1");
            String fileName2 = (String) request.getOrDefault("fileName2", "文件2");
            
            CompareResult result = objectMapper.convertValue(resultMap, CompareResult.class);
            byte[] html = exportService.exportToHtml(result, fileName1, fileName2);
            
            String downloadName = "差异报告_" + System.currentTimeMillis() + ".html";
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename*=UTF-8''" + URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20"))
                    .contentType(MediaType.TEXT_HTML)
                    .body(html);
                    
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }
    
    @PostMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestBody Map<String, Object> request) {
        
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resultMap = (Map<String, Object>) request.get("result");
            String fileName1 = (String) request.getOrDefault("fileName1", "文件1");
            String fileName2 = (String) request.getOrDefault("fileName2", "文件2");
            
            CompareResult result = objectMapper.convertValue(resultMap, CompareResult.class);
            byte[] pdf = exportService.exportToPdf(result, fileName1, fileName2);
            
            String downloadName = "差异报告_" + System.currentTimeMillis() + ".pdf";
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename*=UTF-8''" + URLEncoder.encode(downloadName, StandardCharsets.UTF_8).replace("+", "%20"))
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
                    
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }
    
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Page<CompareHistory> historyPage = historyService.getHistoryPage(page, size);
            
            response.put("success", true);
            response.put("data", historyPage.getContent());
            response.put("totalElements", historyPage.getTotalElements());
            response.put("totalPages", historyPage.getTotalPages());
            response.put("currentPage", page);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @DeleteMapping("/history/{id}")
    public ResponseEntity<Map<String, Object>> deleteHistory(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            historyService.deleteHistory(id);
            response.put("success", true);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    @DeleteMapping("/history")
    public ResponseEntity<Map<String, Object>> clearHistory() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            historyService.clearAllHistory();
            response.put("success", true);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
