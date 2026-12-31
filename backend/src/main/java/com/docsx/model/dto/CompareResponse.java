package com.docsx.model.dto;

import lombok.Data;

/**
 * 比对响应
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
@Data
public class CompareResponse {

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 文档类型
     */
    private String docType;

    /**
     * 比对URL
     */
    private String compareUrl;

    /**
     * 状态
     */
    private String status;

    /**
     * 预计完成时间
     */
    private String estimatedTime;

    /**
     * 消息
     */
    private String message;
}
