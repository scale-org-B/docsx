# Docsx 多格式文档比对功能

本文档描述了 Docsx 项目新增的多格式文档比对功能。

## 功能概览

现在支持 4 种文档比对模式：

### 1. Word 比对
- **支持格式**: .docx, .doc
- **比对算法**: NW段落对齐 + segmentDiff词级差异
- **特点**: 基于已有的 Word 比对引擎，提供段落级和字符级的精确差异分析

### 2. Excel 比对
- **支持格式**: .xlsx, .xls
- **比对算法**: Sheet级对齐 + Cell级差异
- **特点**: 支持多表格对比，单元格级别的差异识别

### 3. PDF 比对
- **支持格式**: .pdf
- **比对算法**: 页面级对齐 + 文本差异
- **特点**: 保留原始布局，页面级别的差异比对

### 4. 混合比对
- **支持格式**: 任意格式混合
- **比对算法**: 统一转为PDF后进行比对
- **特点**: 跨格式文档比较，所见即所得

## 架构设计

### 后端架构

```
MultiFormatCompareController (API层)
         ↓
CompareEngineFactory (引擎工厂)
         ↓
    ┌────┴────┬────────┬────────┬────────┐
    ↓         ↓        ↓        ↓        ↓
WordEngine ExcelEngine PdfEngine MixedEngine
    ↓         ↓        ↓        ↓
 Aspose.Words Aspose.Cells Aspose.PDF DocumentConverter
```

### 前端界面

```
CompareMenu.vue (主菜单)
    ↓
CompareDetail.vue (比对详情页)
    ↓
文件上传 → 比对选项 → 开始比对 → 查看结果
```

## 使用方式

### API 调用示例

#### Word 比对
```bash
POST /api/compare/word/create
Content-Type: multipart/form-data

fileA: <binary>
fileB: <binary>
ignoreSpaces: true
```

#### Excel 比对
```bash
POST /api/compare/excel/create
Content-Type: multipart/form-data

fileA: <binary>
fileB: <binary>
ignoreSpaces: true
```

#### PDF 比对
```bash
POST /api/compare/pdf/create
Content-Type: multipart/form-data

fileA: <binary>
fileB: <binary>
ignoreSpaces: true
```

#### 混合比对
```bash
POST /api/compare/mixed/create
Content-Type: multipart/form-data

fileA: <binary> (任意格式)
fileB: <binary> (任意格式)
ignoreSpaces: true
```

#### 自动检测模式
```bash
POST /api/compare/create?docType=auto
Content-Type: multipart/form-data

fileA: <binary>
fileB: <binary>
ignoreSpaces: true
```

### 前端使用

1. **访问比对菜单**: 导航到 `/compare/menu`
2. **选择比对类型**: 点击对应的比对卡片
3. **上传文档**: 拖拽或点击上传两个文档
4. **配置选项**: 设置比对选项（可选）
5. **开始比对**: 点击"开始比对"按钮
6. **查看结果**: 比对完成后查看结果页面

## 技术实现

### 文档转换服务

使用 Aspose 库实现文档格式转换：

```java
@Service
public class AsposeDocumentConverter implements DocumentConverter {
    // Word → PDF
    private byte[] convertWordToPdf(MultipartFile wordFile) {
        Document doc = new Document(wordFile.getInputStream());
        ByteArrayOutputStream pdfStream = new ByteArrayOutputStream();
        doc.save(pdfStream, SaveFormat.PDF);
        return pdfStream.toByteArray();
    }

    // Excel → PDF
    private byte[] convertExcelToPdf(MultipartFile excelFile) {
        Workbook workbook = new Workbook(excelFile.getInputStream());
        ByteArrayOutputStream pdfStream = new ByteArrayOutputStream();
        workbook.save(pdfStream, SaveFormat.PDF);
        return pdfStream.toByteArray();
    }
}
```

### 比对引擎工厂

根据文档类型选择对应的比对引擎：

```java
@Component
public class CompareEngineFactory {
    public CompareEngine getEngine(DocType type) {
        switch (type) {
            case WORD: return wordEngine;
            case EXCEL: return excelEngine;
            case PDF: return pdfEngine;
            case MIXED: return mixedEngine;
        }
    }
}
```

## 部署配置

### 依赖配置

确保 `pom.xml` 包含所有必需的 Aspose 依赖：

```xml
<!-- Aspose.Words for Word processing -->
<dependency>
    <groupId>com.aspose</groupId>
    <artifactId>aspose-words</artifactId>
    <version>24.x</version>
</dependency>

<!-- Aspose.Cells for Excel processing -->
<dependency>
    <groupId>com.aspose</groupId>
    <artifactId>aspose-cells</artifactId>
    <version>24.x</version>
</dependency>

<!-- Aspose.PDF for PDF processing -->
<dependency>
    <groupId>com.aspose</groupId>
    <artifactId>aspose-pdf</artifactId>
    <version>24.x</version>
</dependency>
```

### 许可证配置

确保 `aspose-license.xml` 包含所有产品的许可证：

```xml
<License>
  <Data>
    <Product>
      <Aspose.Words>...</Aspose.Words>
      <Aspose.Cells>...</Aspose.Cells>
      <Aspose.PDF>...</Aspose.PDF>
    </Product>
  </Data>
</License>
```

## 性能优化

### 内存管理

- 大文件采用流式处理
- 及时释放 Aspose 对象
- 异步任务池控制并发数

### 缓存策略

- 转换后的PDF文件缓存
- 比对结果缓存
- OnlyOffice 资源预加载

## 后续扩展

### 计划功能

1. **PPT 比对**: 支持 PowerPoint 文档比对
2. **图片比对**: 支持图片OCR后进行文本比对
3. **批量比对**: 支持多文档批量比对
4. **版本历史**: 文档版本历史比对
5. **协作功能**: 多用户协同比对和标注

### 优化方向

1. **性能提升**: 优化大文档处理性能
2. **算法优化**: 改进差异识别精度
3. **用户体验**: 增强交互体验和可视化
4. **移动支持**: 移动端适配

## 测试

### 功能测试

- [ ] Word 比对完整流程
- [ ] Excel 比对完整流程
- [ ] PDF 比对完整流程
- [ ] 混合比对完整流程
- [ ] 自动检测模式
- [ ] 错误处理和边界情况

### 性能测试

- [ ] 大文档处理性能
- [ ] 并发比对性能
- [ ] 内存占用测试
- [ ] 转换速度测试

### 集成测试

- [ ] 前后端集成
- [ ] OnlyOffice 预览集成
- [ ] 文件上传下载
- [ ] 用户权限验证

## 维护指南

### 日志监控

关注以下关键日志：

- 文档转换成功率
- 比对任务执行时间
- 错误率和错误类型
- 系统资源使用情况

### 故障排查

常见问题和解决方案：

1. **转换失败**: 检查 Aspose 许可证是否有效
2. **比对超时**: 增加任务超时时间或优化算法
3. **内存溢出**: 调整JVM内存参数或优化文件处理
4. **预览失败**: 检查 OnlyOffice 资源是否完整

---

**版本**: 1.0.0
**更新日期**: 2026-08-06
**维护者**: Cursor
