package com.docsx.model.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * 比对请求
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
@Data
public class CompareRequest {

    /**
     * 文档类型
     */
    private String docType;

    /**
     * 文档A
     */
    private MultipartFile fileA;

    /**
     * 文档B
     */
    private MultipartFile fileB;

    /**
     * 比对选项
     */
    private CompareOptions options;

    /**
     * 应用ID
     */
    private String appId;

    /**
     * 回调URL
     */
    private String callbackUrl;
}
