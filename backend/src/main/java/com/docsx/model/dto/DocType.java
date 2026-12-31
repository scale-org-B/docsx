package com.docsx.model.dto;

/**
 * 文档类型枚举
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
public enum DocType {

    /**
     * Word 文档
     */
    WORD("word", "Word 比对", new String[]{"docx", "doc"}),

    /**
     * Excel 表格
     */
    EXCEL("excel", "Excel 比对", new String[]{"xlsx", "xls"}),

    /**
     * PDF 文档
     */
    PDF("pdf", "PDF 比对", new String[]{"pdf"}),

    /**
     * 混合模式（统一转为PDF）
     */
    MIXED("mixed", "混合比对", new String[]{"*"});

    private final String code;
    private final String displayName;
    private final String[] extensions;

    DocType(String code, String displayName, String[] extensions) {
        this.code = code;
        this.displayName = displayName;
        this.extensions = extensions;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String[] getExtensions() {
        return extensions;
    }

    /**
     * 根据文件扩展名检测文档类型
     */
    public static DocType fromFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        String ext = getFileExtension(filename).toLowerCase();

        for (DocType type : values()) {
            for (String extension : type.extensions) {
                if (extension.equals(ext)) {
                    return type;
                }
            }
        }

        throw new IllegalArgumentException("不支持的文件类型: " + ext);
    }

    /**
     * 根据代码获取文档类型
     */
    public static DocType fromCode(String code) {
        for (DocType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的文档类型代码: " + code);
    }

    /**
     * 获取文件扩展名
     */
    private static String getFileExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1) {
            return "";
        }
        return filename.substring(lastDot + 1);
    }

    /**
     * 判断是否支持该文件类型
     */
    public boolean supports(String extension) {
        for (String ext : extensions) {
            if (ext.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }
}
