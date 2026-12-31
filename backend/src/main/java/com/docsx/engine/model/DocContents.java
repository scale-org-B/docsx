package com.docsx.engine.model;

/**
 * 文档段落内容（id + content）
 * 对应 luoshu 的 DocContents 接口
 *
 * @Author Cursor
 * @Date 2026-07-23
 * @Version 1.0
 */
public class DocContents {

    private String id;
    private String content;
    private int paragraphIndex = -1;

    public DocContents() {}

    public DocContents(String id, String content) {
        this.id = id;
        this.content = content;
    }

    public DocContents(String id, String content, int paragraphIndex) {
        this.id = id;
        this.content = content;
        this.paragraphIndex = paragraphIndex;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public int getParagraphIndex() { return paragraphIndex; }
    public void setParagraphIndex(int paragraphIndex) { this.paragraphIndex = paragraphIndex; }
}
