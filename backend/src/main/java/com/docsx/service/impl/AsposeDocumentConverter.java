package com.docsx.service.impl;

import com.docsx.model.dto.DocType;
import com.docsx.service.DocumentConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文档转换服务实现（临时版本）
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
@Slf4j
@Service
public class AsposeDocumentConverter implements DocumentConverter {

    @Override
    public byte[] convertToPdf(MultipartFile sourceFile) throws IOException {
        String filename = sourceFile.getOriginalFilename();
        DocType docType = detectType(filename);

        log.info("开始转换文档: {} -> PDF, 类型: {}", filename, docType);

        try {
            switch (docType) {
                case WORD:
                    return convertWordToPdf(sourceFile);
                case EXCEL:
                    return convertExcelToPdf(sourceFile);
                case PDF:
                    // 已经是PDF，直接返回
                    log.info("文档已是PDF格式，无需转换: {}", filename);
                    return sourceFile.getBytes();
                default:
                    throw new IllegalArgumentException("不支持的文档类型: " + docType);
            }
        } catch (Exception e) {
            log.error("文档转换失败: {} -> PDF", filename, e);
            throw new IOException("文档转换失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String convertToPdf(MultipartFile sourceFile, String targetPath) throws IOException {
        byte[] pdfBytes = convertToPdf(sourceFile);

        // 保存到目标路径
        java.nio.file.Files.write(
            java.nio.file.Paths.get(targetPath),
            pdfBytes
        );

        log.info("PDF转换完成，保存到: {}", targetPath);
        return targetPath;
    }

    @Override
    public DocType detectType(String filename) {
        return DocType.fromFilename(filename);
    }

    @Override
    public boolean isSupported(String filename) {
        try {
            detectType(filename);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Word 文档转PDF（临时实现）
     */
    private byte[] convertWordToPdf(MultipartFile wordFile) throws Exception {
        log.info("转换Word文档: {}", wordFile.getOriginalFilename());

        // TODO: 实现 Aspose.Words 转换逻辑
        // 临时返回原始文件内容
        log.warn("Word转PDF功能待实现，当前返回原始内容");
        return wordFile.getBytes();
    }

    /**
     * Excel 文档转PDF（临时实现）
     */
    private byte[] convertExcelToPdf(MultipartFile excelFile) throws Exception {
        log.info("转换Excel文档: {}", excelFile.getOriginalFilename());

        // TODO: 实现 Aspose.Cells 转换逻辑
        // 临时返回原始文件内容
        log.warn("Excel转PDF功能待实现，当前返回原始内容");
        return excelFile.getBytes();
    }
}
