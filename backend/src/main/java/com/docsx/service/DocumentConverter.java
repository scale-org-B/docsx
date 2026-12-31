package com.docsx.service;

import com.docsx.model.dto.DocType;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文档转换服务接口
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
public interface DocumentConverter {

    /**
     * 将文档转换为PDF
     *
     * @param sourceFile 源文件
     * @return PDF文件字节数组
     */
    byte[] convertToPdf(MultipartFile sourceFile) throws IOException;

    /**
     * 将文档转换为PDF并保存到指定路径
     *
     * @param sourceFile 源文件
     * @param targetPath 目标路径
     * @return PDF文件路径
     */
    String convertToPdf(MultipartFile sourceFile, String targetPath) throws IOException;

    /**
     * 检测文档类型
     *
     * @param filename 文件名
     * @return 文档类型
     */
    DocType detectType(String filename);

    /**
     * 检测文件是否支持转换
     *
     * @param filename 文件名
     * @return 是否支持
     */
    boolean isSupported(String filename);
}
