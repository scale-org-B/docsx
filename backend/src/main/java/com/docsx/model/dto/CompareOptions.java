package com.docsx.model.dto;

import java.util.Arrays;

/**
 * 比对请求选项
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
public class CompareOptions {

    /**
     * 忽略空格差异
     */
    private boolean ignoreSpaces = true;

    /**
     * 忽略大小写差异
     */
    private boolean ignoreCase = false;

    /**
     * 合并连续变更
     */
    private boolean combineChanges = true;

    /**
     * 精度阈值（用于判断相似度）
     */
    private double similarityThreshold = 0.8;

    public boolean isIgnoreSpaces() {
        return ignoreSpaces;
    }

    public void setIgnoreSpaces(boolean ignoreSpaces) {
        this.ignoreSpaces = ignoreSpaces;
    }

    public boolean isIgnoreCase() {
        return ignoreCase;
    }

    public void setIgnoreCase(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    public boolean isCombineChanges() {
        return combineChanges;
    }

    public void setCombineChanges(boolean combineChanges) {
        this.combineChanges = combineChanges;
    }

    public double getSimilarityThreshold() {
        return similarityThreshold;
    }

    public void setSimilarityThreshold(double similarityThreshold) {
        this.similarityThreshold = similarityThreshold;
    }

    /**
     * 默认选项
     */
    public static CompareOptions defaults() {
        return new CompareOptions();
    }

    /**
     * 严格比对选项
     */
    public static CompareOptions strict() {
        CompareOptions options = new CompareOptions();
        options.setIgnoreSpaces(false);
        options.setIgnoreCase(false);
        options.setCombineChanges(false);
        options.setSimilarityThreshold(0.95);
        return options;
    }

    /**
     * 宽松比对选项
     */
    public static CompareOptions loose() {
        CompareOptions options = new CompareOptions();
        options.setIgnoreSpaces(true);
        options.setIgnoreCase(true);
        options.setCombineChanges(true);
        options.setSimilarityThreshold(0.6);
        return options;
    }
}
