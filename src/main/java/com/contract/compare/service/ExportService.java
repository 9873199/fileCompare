package com.contract.compare.service;

import com.contract.compare.dto.CompareResult;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class ExportService {
    
    public byte[] exportToHtml(CompareResult result, String fileName1, String fileName2) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>");
        html.append("<html lang=\"zh-CN\">");
        html.append("<head>");
        html.append("<meta charset=\"UTF-8\">");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        html.append("<title>合同差异报告</title>");
        html.append("<style>");
        html.append("body { font-family: Arial, sans-serif; margin: 20px; line-height: 1.6; }");
        html.append(".header { text-align: center; margin-bottom: 30px; border-bottom: 2px solid #333; padding-bottom: 20px; }");
        html.append(".title { font-size: 24px; font-weight: bold; margin-bottom: 10px; }");
        html.append(".meta { color: #666; font-size: 14px; }");
        html.append(".stats { background: #f5f5f5; padding: 15px; border-radius: 5px; margin-bottom: 20px; }");
        html.append(".stats-item { display: inline-block; margin-right: 30px; }");
        html.append(".stats-label { font-weight: bold; color: #333; }");
        html.append(".diff-delete { background-color: #ffebee; color: #c62828; text-decoration: line-through; }");
        html.append(".diff-insert { background-color: #e8f5e9; color: #2e7d32; }");
        html.append(".diff-equal { color: #333; }");
        html.append(".diff-container { border: 1px solid #ddd; padding: 15px; border-radius: 5px; white-space: pre-wrap; word-wrap: break-word; }");
        html.append(".section-title { font-size: 18px; font-weight: bold; margin: 20px 0 10px 0; color: #333; border-left: 4px solid #1976d2; padding-left: 10px; }");
        html.append("</style>");
        html.append("</head>");
        html.append("<body>");
        
        html.append("<div class=\"header\">");
        html.append("<div class=\"title\">合同差异对比报告</div>");
        html.append("<div class=\"meta\">");
        html.append("原文文件: ").append(fileName1).append(" | ");
        html.append("修改文件: ").append(fileName2).append(" | ");
        html.append("生成时间: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        html.append("</div>");
        html.append("</div>");
        
        if (result.getStats() != null) {
            html.append("<div class=\"section-title\">统计信息</div>");
            html.append("<div class=\"stats\">");
            html.append("<span class=\"stats-item\"><span class=\"stats-label\">新增:</span> ").append(result.getStats().getAdditions()).append(" 处</span>");
            html.append("<span class=\"stats-item\"><span class=\"stats-label\">删除:</span> ").append(result.getStats().getDeletions()).append(" 处</span>");
            html.append("<span class=\"stats-item\"><span class=\"stats-label\">总差异:</span> ").append(result.getTotalDifferences()).append(" 处</span>");
            html.append("<span class=\"stats-item\"><span class=\"stats-label\">相似度:</span> ").append(result.getStats().getSimilarity()).append("%</span>");
            html.append("</div>");
        }
        
        html.append("<div class=\"section-title\">差异详情</div>");
        html.append("<div class=\"diff-container\">");
        
        for (CompareResult.DiffSegment segment : result.getDiffs()) {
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
        html.append("</body>");
        html.append("</html>");
        
        return html.toString().getBytes();
    }
    
    public byte[] exportToPdf(CompareResult result, String fileName1, String fileName2) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        PdfWriter writer = new PdfWriter(outputStream);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc);
        
        Paragraph title = new Paragraph("合同差异对比报告")
            .setFontSize(20)
            .setBold()
            .setTextAlignment(TextAlignment.CENTER);
        document.add(title);
        
        Paragraph meta = new Paragraph(
            "原文: " + fileName1 + " | 修改文: " + fileName2 + 
            " | 生成时间: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        ).setFontSize(10).setTextAlignment(TextAlignment.CENTER);
        document.add(meta);
        
        if (result.getStats() != null) {
            Table statsTable = new Table(UnitValue.createPercentArray(4)).useAllAvailableWidth();
            statsTable.addCell(new Cell().add(new Paragraph("新增").setBold()));
            statsTable.addCell(new Cell().add(new Paragraph("删除").setBold()));
            statsTable.addCell(new Cell().add(new Paragraph("总差异").setBold()));
            statsTable.addCell(new Cell().add(new Paragraph("相似度").setBold()));
            
            statsTable.addCell(new Cell().add(new Paragraph(String.valueOf(result.getStats().getAdditions()))));
            statsTable.addCell(new Cell().add(new Paragraph(String.valueOf(result.getStats().getDeletions()))));
            statsTable.addCell(new Cell().add(new Paragraph(String.valueOf(result.getTotalDifferences()))));
            statsTable.addCell(new Cell().add(new Paragraph(result.getStats().getSimilarity() + "%")));
            
            document.add(new Paragraph("\n统计信息").setBold());
            document.add(statsTable);
        }
        
        document.add(new Paragraph("\n差异详情").setBold());
        
        StringBuilder diffText = new StringBuilder();
        for (CompareResult.DiffSegment segment : result.getDiffs()) {
            if ("delete".equals(segment.getType())) {
                diffText.append("【删除: ").append(segment.getValue().replace("\n", " ")).append("】");
            } else if ("insert".equals(segment.getType())) {
                diffText.append("【新增: ").append(segment.getValue().replace("\n", " ")).append("】");
            } else {
                diffText.append(segment.getValue());
            }
        }
        
        Paragraph diffPara = new Paragraph(diffText.toString())
            .setFontSize(10)
            .setMultipliedLeading(1.5f);
        document.add(diffPara);
        
        document.close();
        return outputStream.toByteArray();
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
