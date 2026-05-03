package com.contract.compare.service;

import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

@Service
public class DocumentExtractorService {
    
    private static final Logger logger = LoggerFactory.getLogger(DocumentExtractorService.class);
    
    private static final List<String> SUPPORTED_FORMATS = Arrays.asList(
        "pdf", "docx", "jpg", "jpeg", "png", "bmp", "tiff", "tif"
    );
    
    private static final List<String> IMAGE_FORMATS = Arrays.asList(
        "jpg", "jpeg", "png", "bmp", "tiff", "tif"
    );
    
    @Autowired
    private OcrService ocrService;
    
    public String extractText(MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        
        String extension = getFileType(file);
        
        logger.info("开始提取文件文本: {}, 格式: {}", originalFilename, extension);
        
        return switch (extension) {
            case "pdf" -> extractFromPDF(file);
            case "docx" -> extractFromDocx(file.getInputStream());
            case "jpg", "jpeg", "png", "bmp", "tiff", "tif" -> extractFromImage(file);
            default -> throw new IllegalArgumentException("不支持的文件格式: " + extension);
        };
    }
    
    private String extractFromPDF(MultipartFile file) throws IOException {
        byte[] fileBytes = file.getBytes();
        
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(fileBytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            
            if (text != null && text.trim().length() > 50) {
                logger.info("PDF文本提取成功，文本长度: {}", text.length());
                return text;
            }
            
            logger.info("PDF文本内容较少（可能是扫描版），尝试OCR识别...");
            
            try {
                if (ocrService.isTesseractAvailable()) {
                    String ocrText = ocrService.recognizeFromScannedPdf(new ByteArrayInputStream(fileBytes));
                    if (ocrText != null && !ocrText.trim().isEmpty()) {
                        logger.info("OCR识别成功，文本长度: {}", ocrText.length());
                        return ocrText;
                    }
                } else {
                    logger.warn("Tesseract OCR不可用，请安装Tesseract并配置中文语言包");
                    logger.info("OCR信息: {}", ocrService.getTesseractInfo());
                    throw new IOException("检测到扫描版PDF，但OCR服务不可用。" +
                        "请安装Tesseract OCR并下载中文语言包(chi_sim.traineddata)。");
                }
            } catch (TesseractException e) {
                logger.error("OCR识别失败", e);
                throw new IOException("OCR识别失败: " + e.getMessage());
            }
            
            return text;
        }
    }
    
    private String extractFromImage(MultipartFile file) throws IOException {
        logger.info("处理图片文件: {}", file.getOriginalFilename());
        
        try {
            if (!ocrService.isTesseractAvailable()) {
                logger.warn("Tesseract OCR不可用，请安装Tesseract并配置中文语言包");
                logger.info("OCR信息: {}", ocrService.getTesseractInfo());
                throw new IOException("OCR服务不可用。" +
                    "请安装Tesseract OCR并下载中文语言包(chi_sim.traineddata)。");
            }
            
            String text = ocrService.recognizeText(file.getInputStream(), getFileType(file));
            
            if (text == null || text.trim().isEmpty()) {
                throw new IOException("OCR未能识别到任何文本，请确保图片清晰且包含文字");
            }
            
            logger.info("图片OCR识别成功，文本长度: {}", text.length());
            return text;
            
        } catch (TesseractException e) {
            logger.error("图片OCR识别失败", e);
            throw new IOException("OCR识别失败: " + e.getMessage());
        }
    }
    
    private String extractFromDocx(InputStream inputStream) throws IOException {
        StringBuilder text = new StringBuilder();
        
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            for (XWPFParagraph paragraph : paragraphs) {
                String paraText = paragraph.getText();
                if (!paraText.trim().isEmpty()) {
                    text.append(paraText).append("\n");
                }
            }
            
            List<XWPFTable> tables = document.getTables();
            for (XWPFTable table : tables) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        String cellText = cell.getText();
                        if (!cellText.trim().isEmpty()) {
                            text.append(cellText).append(" ");
                        }
                    }
                    text.append("\n");
                }
            }
        }
        
        logger.info("DOCX文本提取成功，文本长度: {}", text.length());
        return text.toString();
    }
    
    public String getFileType(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return null;
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
    }
    
    public boolean isSupportedFormat(String extension) {
        if (extension == null) return false;
        return SUPPORTED_FORMATS.contains(extension.toLowerCase());
    }
    
    public boolean isImageFormat(String extension) {
        if (extension == null) return false;
        return IMAGE_FORMATS.contains(extension.toLowerCase());
    }
    
    public boolean isOcrAvailable() {
        return ocrService.isTesseractAvailable();
    }
    
    public String getOcrInfo() {
        return ocrService.getTesseractInfo();
    }
    
    public List<String> getSupportedFormats() {
        return SUPPORTED_FORMATS;
    }
}
