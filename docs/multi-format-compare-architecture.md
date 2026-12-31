---
name: Docsx 多格式文档比对架构
overview: 支持 Word、Excel、PDF 三种格式的单独比对，以及混合比对（统一转为PDF后比对）
---

# Docsx 多格式文档比对架构设计

## 一、功能范围

### 1.1 支持的比对模式

| 比对模式 | 文档类型 | 算法 | 预览方式 |
|---------|---------|------|---------|
| **Word 比对** | docx, doc | NW段落对齐 + segmentDiff | OnlyOffice Word 预览 |
| **Excel 比对** | xlsx, xls | Sheet级对齐 + Cell级diff | OnlyOffice Excel 预览 |
| **PDF 比对** | pdf | 页面级对齐 + 文本diff | OnlyOffice PDF 预览 |
| **混合比对** | 任意格式 | 统一转为PDF → PDF比对 | OnlyOffice PDF 预览 |

### 1.2 混合比对策略

```
混合比对流程：
文档A (word) → Aspose.Words → 转PDF → PDF比对算法
文档B (excel) → Aspose.Cells → 转PDF → PDF比对算法
文档C (pdf)   → 直接读取 → PDF比对算法
```

**统一为PDF比对的优点**：
- 跨格式标准化
- 保留原始格式和布局
- 用户易于理解（所见即所得）

---

## 二、数据模型设计

### 2.1 文档类型枚举

```java
public enum DocType {
    WORD("word", Arrays.asList("docx", "doc")),
    EXCEL("excel", Arrays.asList("xlsx", "xls")),
    PDF("pdf", Arrays.asList("pdf")),
    MIXED("mixed", Arrays.asList("*")); // 混合模式

    private final String code;
    private final List<String> extensions;
}
```

### 2.2 比对请求扩展

```java
public class CompareRequest {
    private String docType;           // "word", "excel", "pdf", "mixed"
    private MultipartFile fileA;
    private MultipartFile fileB;
    private CompareOptions options;  // 比对选项

    public static class CompareOptions {
        private boolean ignoreSpaces = true;      // 忽略空格
        private boolean ignoreCase = false;       // 忽略大小写
        private boolean combineChanges = true;   // 合并连续变更
    }
}
```

### 2.3 比对结果统一模型

```java
public class CompareResult {
    private String sessionId;
    private DocType docType;
    private double similarity;
    private List<DiffEntry> diffs;
    private List<PageDiff> pageDiffs;      // PDF页面级差异
    private FileInfo fileInfoA;
    private FileInfo fileInfoB;
}
```

---

## 三、比对引擎架构

### 3.1 引擎接口设计

```java
public interface CompareEngine {
    /**
     * 比对两个文档
     */
    CompareResult compare(Document docA, Document docB, CompareOptions options);

    /**
     * 支持的文档类型
     */
    DocType supportedType();
}
```

### 3.2 具体引擎实现

#### Word 比对引擎
```java
@Component
public class WordCompareEngine implements CompareEngine {
    @Autowired
    private AsposeWordExtractor extractor;

    @Override
    public CompareResult compare(Document docA, Document docB, CompareOptions options) {
        // 1. 提取段落结构
        DocBlock[] blocksA = extractor.extract(docA);
        DocBlock[] blocksB = extractor.extract(docB);

        // 2. NW段落对齐
        List<ParagraphDiffItem> paraDiffs = needlemanWunsch.align(blocksA, blocksB);

        // 3. segmentDiff词级diff
        for (ParagraphDiffItem item : paraDiffs) {
            if (item.type == MODIFY) {
                item.segmentDiffs = segmentDiff.diff(item.text1, item.text2);
            }
        }

        // 4. 构建结果
        return buildResult(paraDiffs);
    }
}
```

#### Excel 比对引擎
```java
@Component
public class ExcelCompareEngine implements CompareEngine {
    @Autowired
    private AsposeExcelExtractor extractor;

    @Override
    public CompareResult compare(Document docA, Document docB, CompareOptions options) {
        // 1. 提取Sheet结构
        SheetInfo[] sheetsA = extractor.extractSheets(docA);
        SheetInfo[] sheetsB = extractor.extractSheets(docB);

        // 2. Sheet级对齐（基于sheet名称）
        List<SheetDiff> sheetDiffs = alignSheets(sheetsA, sheetsB);

        // 3. Cell级diff
        for (SheetDiff sheetDiff : sheetDiffs) {
            sheetDiff.cellDiffs = compareCells(sheetDiff.sheetA, sheetDiff.sheetB);
        }

        return buildResult(sheetDiffs);
    }
}
```

#### PDF 比对引擎
```java
@Component
public class PdfCompareEngine implements CompareEngine {
    @Autowired
    private AsposePdfExtractor extractor;

    @Override
    public CompareResult compare(Document docA, Document docB, CompareOptions options) {
        // 1. 提取页面内容
        PageContent[] pagesA = extractor.extractPages(docA);
        PageContent[] pagesB = extractor.extractPages(docB);

        // 2. 页面级对齐
        List<PageDiff> pageDiffs = alignPages(pagesA, pagesB);

        // 3. 文本级diff（OCR或直接文本提取）
        for (PageDiff pageDiff : pageDiffs) {
            if (pageDiff.type == MODIFY) {
                pageDiff.textDiffs = textDiff.diff(pageDiff.textA, pageDiff.textB);
            }
        }

        return buildResult(pageDiffs);
    }
}
```

### 3.3 混合比对引擎

```java
@Component
public class MixedCompareEngine implements CompareEngine {
    @Autowired
    private PdfCompareEngine pdfEngine;

    @Autowired
    private DocumentConverter converter;

    @Override
    public CompareResult compare(Document docA, Document docB, CompareOptions options) {
        // 1. 统一转为PDF
        Document pdfA = converter.toPdf(docA);
        Document pdfB = converter.toPdf(docB);

        // 2. 走PDF比对流程
        return pdfEngine.compare(pdfA, pdfB, options);
    }
}
```

---

## 四、格式转换服务

### 4.1 转换服务接口

```java
public interface DocumentConverter {
    /**
     * 将文档转为PDF
     */
    Document toPdf(Document source);

    /**
     * 检测文档类型
     */
    DocType detectType(String filename);
}
```

### 4.2 Aspose 转换实现

```java
@Service
public class AsposeDocumentConverter implements DocumentConverter {

    @Override
    public Document toPdf(Document source) {
        String filename = source.getFilename();
        DocType type = detectType(filename);

        switch (type) {
            case WORD:
                return convertWordToPdf(source);
            case EXCEL:
                return convertExcelToPdf(source);
            case PDF:
                return source; // 已经是PDF，直接返回
            default:
                throw new UnsupportedDocumentTypeException(type);
        }
    }

    private Document convertWordToPdf(Document doc) {
        // 使用 Aspose.Words
        com.aspose.words.Document awDoc = new com.aspose.words.Document(doc.getInputStream());
        ByteArrayOutputStream pdfStream = new ByteArrayOutputStream();
        awDoc.save(pdfStream, com.aspose.words.SaveFormat.PDF);
        return new Document(doc.getFilename() + ".pdf", pdfStream.toByteArray());
    }

    private Document convertExcelToPdf(Document doc) {
        // 使用 Aspose.Cells
        com.aspose.cells.Workbook wb = new com.aspose.cells.Workbook(doc.getInputStream());
        ByteArrayOutputStream pdfStream = new ByteArrayOutputStream();
        wb.save(pdfStream, com.aspose.cells.SaveFormat.PDF);
        return new Document(doc.getFilename() + ".pdf", pdfStream.toByteArray());
    }
}
```

---

## 五、API 层设计

### 5.1 比对 API 扩展

```java
@RestController
@RequestMapping("/api/compare")
public class CompareController {

    @Autowired
    private CompareEngineFactory engineFactory;

    /**
     * 创建比对任务
     */
    @PostMapping("/create")
    public R<CompareResponse> createCompare(
            @RequestParam("fileA") MultipartFile fileA,
            @RequestParam("fileB") MultipartFile fileB,
            @RequestParam(value = "docType", defaultValue = "auto") String docType,
            @RequestParam(value = "options", required = false) String optionsJson) {

        // 1. 自动检测文档类型
        DocType type = detectDocType(fileA, fileB, docType);

        // 2. 获取对应引擎
        CompareEngine engine = engineFactory.getEngine(type);

        // 3. 异步执行比对
        String taskId = taskService.createTask(fileA, fileB, type, engine);

        return R.ok(new CompareResponse(taskId, type));
    }

    private DocType detectDocType(MultipartFile fileA, MultipartFile fileB, String docType) {
        if (!"auto".equals(docType)) {
            return DocType.fromCode(docType);
        }

        // 自动检测：如果两个文件类型相同，使用对应引擎；否则用混合模式
        DocType typeA = DocumentConverter.detectType(fileA.getOriginalFilename());
        DocType typeB = DocumentConverter.detectType(fileB.getOriginalFilename());

        return typeA == typeB ? typeA : DocType.MIXED;
    }
}
```

### 5.2 引擎工厂

```java
@Component
public class CompareEngineFactory {

    @Autowired
    private WordCompareEngine wordEngine;

    @Autowired
    private ExcelCompareEngine excelEngine;

    @Autowired
    private PdfCompareEngine pdfEngine;

    @Autowired
    private MixedCompareEngine mixedEngine;

    public CompareEngine getEngine(DocType type) {
        switch (type) {
            case WORD: return wordEngine;
            case EXCEL: return excelEngine;
            case PDF: return pdfEngine;
            case MIXED: return mixedEngine;
            default: throw new UnsupportedDocumentTypeException(type);
        }
    }
}
```

---

## 六、前端界面设计

### 6.1 管理后台菜单结构

```vue
<template>
  <el-menu>
    <!-- 比对功能菜单组 -->
    <el-sub-menu index="compare">
      <template #title>文档比对</template>
      <el-menu-item index="word-compare">Word 比对</el-menu-item>
      <el-menu-item index="excel-compare">Excel 比对</el-menu-item>
      <el-menu-item index="pdf-compare">PDF 比对</el-menu-item>
      <el-menu-item index="mixed-compare">混合比对</el-menu-item>
    </el-sub-menu>

    <!-- 其他菜单... -->
  </el-menu>
</template>
```

### 6.2 比对页面统一布局

```vue
<template>
  <div class="compare-container">
    <!-- 文件上传区 -->
    <div class="upload-section">
      <el-upload
        drag
        action="/api/compare/upload"
        :on-success="handleUpload"
        :accept="acceptedFormats"
      >
        <i class="el-icon-upload"></i>
        <div>拖拽文件到此处或点击上传</div>
      </el-upload>

      <!-- 比对选项 -->
      <el-form>
        <el-checkbox v-model="options.ignoreSpaces">忽略空格</el-checkbox>
        <el-checkbox v-model="options.ignoreCase">忽略大小写</el-checkbox>
      </el-form>
    </div>

    <!-- 比对按钮 -->
    <el-button type="primary" @click="startCompare">开始比对</el-button>

    <!-- 比对结果展示区 -->
    <div v-if="compareResult" class="result-section">
      <!-- 三栏布局：左文档A | 右文档B | 差异面板 -->
      <div class="compare-viewer">
        <div class="left-pane">
          <iframe :src="viewerUrlA"></iframe>
        </div>
        <div class="right-pane">
          <iframe :src="viewerUrlB"></iframe>
        </div>
        <div class="diff-panel">
          <DiffPanel :diffs="compareResult.diffs" />
        </div>
      </div>
    </div>
  </div>
</template>
```

---

## 七、实施优先级

### Phase 1: 基础架构（当前优先）
- [x] 数据模型定义
- [ ] 格式转换服务
- [ ] 引擎接口和工厂
- [ ] API层基础框架

### Phase 2: Word 比对（已有基础）
- [ ] Word比对引擎完善
- [ ] OnlyOffice Word预览集成
- [ ] 前端Word比对页面

### Phase 3: PDF 比对（中等优先）
- [ ] PDF提取引擎
- [ ] PDF比对算法（页面级）
- [ ] OnlyOffice PDF预览
- [ ] 前端PDF比对页面

### Phase 4: Excel 比对（较低优先）
- [ ] Excel提取引擎
- [ ] Excel比对算法（Sheet+Cell级）
- [ ] OnlyOffice Excel预览
- [ ] 前端Excel比对页面

### Phase 5: 混合比对（最后实现）
- [ ] 混合比对引擎
- [ ] 格式转换集成
- [ ] 前端混合比对页面

---

## 八、关键技术点

### 8.1 Aspose 许可证加载
需要确保 `aspose-license.xml` 正确加载所有 Aspose 产品：
- Aspose.Words（Word处理）
- Aspose.Cells（Excel处理）
- Aspose.PDF（PDF处理）

### 8.2 内存管理
大文档处理时的内存优化：
- 流式处理（不一次性加载整个文档）
- 及时释放Aspose对象
- 异步任务池大小控制

### 8.3 OnlyOffice 预览集成
不同文档类型的预览配置：
- Word: `onlyoffice.html` 配置 Word 编辑器
- Excel: 配置 Spreadsheet 编辑器
- PDF: 配置 PDF 编辑器

---

## 九、测试策略

### 9.1 单元测试
- 各引擎的比对算法测试
- 格式转换功能测试
- 边界情况测试

### 9.2 集成测试
- 完整比对流程测试
- 不同格式组合测试
- OnlyOffice预览集成测试

### 9.3 性能测试
- 大文档处理性能
- 并发比对性能
- 内存占用测试

---

## 十、下一步行动

1. **立即开始**：实现格式转换服务
2. **优先完成**：Word比对引擎（已有基础）
3. **并行开发**：前端比对界面
4. **逐步扩展**：PDF、Excel、混合比对

