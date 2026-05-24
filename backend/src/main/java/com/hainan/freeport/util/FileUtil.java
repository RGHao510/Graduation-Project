package com.hainan.freeport.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class FileUtil {

    /**
     * 解析文件内容
     * @param file 文件对象
     * @return 文件内容
     * @throws Exception 解析异常
     */
    public static String parseFile(File file) throws Exception {
        String fileName = file.getName().toLowerCase();
        System.out.println("解析文件: " + fileName);
        
        if (fileName.endsWith(".txt")) {
            return parseTxtFile(file);
        } else if (fileName.endsWith(".doc")) {
            return parseDocFile(file);
        } else if (fileName.endsWith(".docx")) {
            return parseDocxFile(file);
        } else if (fileName.endsWith(".pdf")) {
            return parsePdfFile(file);
        } else {
            throw new Exception("不支持的文件格式: " + fileName + "，支持的格式: txt, doc, docx, pdf");
        }
    }

    /**
     * 解析TXT文件
     * @param file TXT文件
     * @return 文件内容
     * @throws Exception 解析异常
     */
    private static String parseTxtFile(File file) throws Exception {
        StringBuilder content = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }

    /**
     * 解析DOC文件
     * @param file DOC文件
     * @return 文件内容
     * @throws Exception 解析异常
     */
    private static String parseDocFile(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             HWPFDocument document = new HWPFDocument(fis)) {
            WordExtractor extractor = new WordExtractor(document);
            try {
                return extractor.getText();
            } finally {
                extractor.close();
            }
        }
    }

    /**
     * 解析DOCX文件
     * @param file DOCX文件
     * @return 文件内容
     * @throws Exception 解析异常
     */
    private static String parseDocxFile(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            XWPFWordExtractor extractor = new XWPFWordExtractor(document);
            try {
                return extractor.getText();
            } finally {
                extractor.close();
            }
        }
    }

    /**
     * 解析PDF文件
     * @param file PDF文件
     * @return 文件内容
     * @throws Exception 解析异常
     */
    private static String parsePdfFile(File file) throws Exception {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }
}