package com.contract.compare.service;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class OcrService {
    
    @Value("${tesseract.datapath:}")
    private String tessdataPath;
    
    @Value("${tesseract.language:chi_sim+eng}")
    private String defaultLanguage;
    
    private ITesseract tesseract;
    private String configuredDatapath;
    private String configuredLanguage;
    
    private void initTesseract() {
        if (tesseract == null) {
            tesseract = new Tesseract();
            
            String foundPath = findTessdataPath();
            configuredDatapath = foundPath;
            configuredLanguage = defaultLanguage;
            
            if (foundPath != null) {
                tesseract.setDatapath(foundPath);
            }
            
            tesseract.setLanguage(defaultLanguage);
        }
    }
    
    private String findTessdataPath() {
        if (tessdataPath != null && !tessdataPath.isEmpty()) {
            File dir = new File(tessdataPath);
            if (dir.exists() && dir.isDirectory()) {
                return tessdataPath;
            }
        }
        
        String os = System.getProperty("os.name").toLowerCase();
        List<String> possiblePaths = new ArrayList<>();
        
        if (os.contains("win")) {
            possiblePaths.add("C:\\Program Files\\Tesseract-OCR\\tessdata");
            possiblePaths.add("C:\\Program Files (x86)\\Tesseract-OCR\\tessdata");
            if (System.getenv("PROGRAMFILES") != null) {
                possiblePaths.add(System.getenv("PROGRAMFILES") + "\\Tesseract-OCR\\tessdata");
            }
            if (System.getenv("PROGRAMFILES(X86)") != null) {
                possiblePaths.add(System.getenv("PROGRAMFILES(X86)") + "\\Tesseract-OCR\\tessdata");
            }
            possiblePaths.add("D:\\Tesseract-OCR\\tessdata");
            possiblePaths.add("E:\\Tesseract-OCR\\tessdata");
        } else {
            possiblePaths.add("/usr/share/tesseract-ocr/tessdata");
            possiblePaths.add("/usr/share/tessdata");
            possiblePaths.add("/usr/local/share/tessdata");
            possiblePaths.add("/opt/local/share/tessdata");
        }
        
        String userHome = System.getProperty("user.home");
        possiblePaths.add(userHome + "/tessdata");
        possiblePaths.add(userHome + "/.tessdata");
        
        String projectPath = System.getProperty("user.dir");
        possiblePaths.add(projectPath + "/tessdata");
        possiblePaths.add(projectPath + "/src/main/resources/tessdata");
        
        for (String path : possiblePaths) {
            if (path != null) {
                File dir = new File(path);
                if (dir.exists() && dir.isDirectory()) {
                    return path;
                }
            }
        }
        
        return null;
    }
    
    public String recognizeText(File imageFile) throws TesseractException {
        initTesseract();
        return tesseract.doOCR(imageFile);
    }
    
    public String recognizeText(BufferedImage image) throws TesseractException {
        initTesseract();
        return tesseract.doOCR(image);
    }
    
    public String recognizeText(InputStream inputStream, String fileType) throws IOException, TesseractException {
        if ("pdf".equalsIgnoreCase(fileType) || "application/pdf".equals(fileType)) {
            return recognizeFromScannedPdf(inputStream);
        } else {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new IOException("无法读取图片文件");
            }
            return recognizeText(image);
        }
    }
    
    public String recognizeFromScannedPdf(InputStream pdfInputStream) throws IOException, TesseractException {
        StringBuilder result = new StringBuilder();
        
        try (PDDocument document = PDDocument.load(pdfInputStream)) {
            String textFromExtraction = extractTextFromPdf(document);
            if (textFromExtraction != null && textFromExtraction.trim().length() > 100) {
                return textFromExtraction;
            }
            
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = document.getNumberOfPages();
            
            for (int page = 0; page < pageCount; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, 300, ImageType.RGB);
                
                String pageText = recognizeText(image);
                result.append(pageText);
                
                if (page < pageCount - 1) {
                    result.append("\n\n--- 第 ").append(page + 2).append(" 页 ---\n\n");
                }
            }
        }
        
        return result.toString();
    }
    
    private String extractTextFromPdf(PDDocument document) {
        try {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        } catch (Exception e) {
            return null;
        }
    }
    
    public boolean isTesseractAvailable() {
        try {
            initTesseract();
            
            String datapath = configuredDatapath;
            if (datapath == null || datapath.isEmpty()) {
                return false;
            }
            
            File tessdataDir = new File(datapath);
            if (!tessdataDir.exists()) {
                return false;
            }
            
            String[] languages = defaultLanguage.split("\\+");
            for (String lang : languages) {
                File langFile = new File(tessdataDir, lang + ".traineddata");
                if (!langFile.exists()) {
                    File langFileGz = new File(tessdataDir, lang + ".traineddata.gz");
                    if (!langFileGz.exists()) {
                        return false;
                    }
                }
            }
            
            return true;
            
        } catch (Exception e) {
            return false;
        }
    }
    
    public String getTesseractInfo() {
        StringBuilder info = new StringBuilder();
        
        info.append("Tesseract OCR 配置信息:\n");
        info.append("----------------------------------------\n");
        
        try {
            initTesseract();
            info.append("DataPath: ").append(configuredDatapath).append("\n");
            info.append("Language: ").append(configuredLanguage).append("\n");
            
            String datapath = configuredDatapath;
            if (datapath != null) {
                File dir = new File(datapath);
                if (dir.exists() && dir.isDirectory()) {
                    info.append("Tessdata目录存在: 是\n");
                    info.append("可用语言包:\n");
                    File[] files = dir.listFiles((d, name) -> name.endsWith(".traineddata"));
                    if (files != null) {
                        for (File f : files) {
                            String langName = f.getName().replace(".traineddata", "");
                            info.append("  - ").append(langName).append("\n");
                        }
                    }
                } else {
                    info.append("Tessdata目录存在: 否\n");
                }
            }
        } catch (Exception e) {
            info.append("初始化错误: ").append(e.getMessage()).append("\n");
        }
        
        info.append("----------------------------------------\n");
        info.append("使用说明:\n");
        info.append("1. 安装 Tesseract OCR: https://github.com/UB-Mannheim/tesseract/wiki\n");
        info.append("2. 下载中文语言包 chi_sim.traineddata 放到 tessdata 目录\n");
        info.append("3. 或者在 application.properties 中配置 tesseract.datapath\n");
        
        return info.toString();
    }
}
