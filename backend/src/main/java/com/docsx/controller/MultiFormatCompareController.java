package com.docsx.controller;

import com.docsx.model.dto.CompareOptions;
import com.docsx.model.dto.CompareRequest;
import com.docsx.model.dto.CompareResponse;
import com.docsx.model.dto.DocType;
import com.docsx.model.dto.R;
import com.docsx.model.entity.CompareTask;
import com.docsx.service.CompareService;
import com.docsx.service.DocumentConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 多格式文档比对 API
 *
 * @Author Cursor
 * @Date 2026-08-06
 */
@Slf4j
@RestController
@RequestMapping("/api/compare")
public class MultiFormatCompareController {

    private final CompareService compareService;
    private final DocumentConverter documentConverter;

    public MultiFormatCompareController(
            CompareService compareService,
            DocumentConverter documentConverter) {
        this.compareService = compareService;
        this.documentConverter = documentConverter;
    }

    /**
     * 创建比对任务（支持多格式）
     *
     * POST /api/compare/create
     *
     * @param fileA 文档A
     * @param fileB 文档B
     * @param docType 文档类型 (word/excel/pdf/mixed/auto)
     * @param ignoreSpaces 忽略空格 (可选，默认true)
     * @param ignoreCase 忽略大小写 (可选，默认false)
     * @return 比对任务信息
     */
    @PostMapping("/create")
    public R<CompareResponse> createCompare(
            @RequestParam("file1") MultipartFile fileA,
            @RequestParam("file2") MultipartFile fileB,
            @RequestParam(value = "docType", defaultValue = "auto") String docType,
            @RequestParam(value = "ignoreSpaces", defaultValue = "true") Boolean ignoreSpaces,
            @RequestParam(value = "ignoreCase", defaultValue = "false") Boolean ignoreCase) {

        try {
            log.info("收到比对请求: fileA={}, fileB={}, docType={}",
                    fileA.getOriginalFilename(), fileB.getOriginalFilename(), docType);

            // 1. 验证文件
            validateFiles(fileA, fileB);

            // 2. 检测文档类型
            DocType detectedType = detectDocumentType(fileA, fileB, docType);
            log.info("检测到文档类型: {}", detectedType);

            // 3. 构建比对选项
            CompareOptions options = new CompareOptions();
            options.setIgnoreSpaces(ignoreSpaces);
            options.setIgnoreCase(ignoreCase);

            // 4. 保存文件并获取路径（临时文件）
            String tempFileA = saveTempFile(fileA);
            String tempFileB = saveTempFile(fileB);

            // 5. 创建比对任务（使用现有服务）
            String sessionId = compareService.createTask(
                "default",  // appKey
                tempFileA,  // file1 path
                tempFileB,  // file2 path
                fileA.getOriginalFilename(),  // fileName1
                fileB.getOriginalFilename()   // fileName2
            );

            // 6. 触发异步比对（@Async 立即返回，比对在 docsxTaskExecutor 线程池中执行）
            compareService.executeCompare(sessionId);

            // 7. 构建响应
            CompareResponse response = new CompareResponse();
            response.setSessionId(sessionId);
            response.setTaskId(sessionId);
            response.setDocType(detectedType.getCode());
            response.setStatus("pending");
            response.setCompareUrl("/view/" + sessionId);

            log.info("比对任务创建成功: sessionId={}, taskId={}",
                    response.getSessionId(), response.getTaskId());

            return R.ok(response);

        } catch (Exception e) {
            log.error("创建比对任务失败", e);
            return R.fail("创建比对任务失败: " + e.getMessage());
        }
    }

    /**
     * Word 专用比对接口
     */
    @PostMapping("/word/create")
    public R<CompareResponse> createWordCompare(
            @RequestParam("file1") MultipartFile fileA,
            @RequestParam("file2") MultipartFile fileB,
            @RequestParam(value = "ignoreSpaces", defaultValue = "true") Boolean ignoreSpaces) {

        return createCompare(fileA, fileB, "word", ignoreSpaces, false);
    }

    /**
     * Excel 专用比对接口
     */
    @PostMapping("/excel/create")
    public R<CompareResponse> createExcelCompare(
            @RequestParam("file1") MultipartFile fileA,
            @RequestParam("file2") MultipartFile fileB,
            @RequestParam(value = "ignoreSpaces", defaultValue = "true") Boolean ignoreSpaces) {

        return createCompare(fileA, fileB, "excel", ignoreSpaces, false);
    }

    /**
     * PDF 专用比对接口
     */
    @PostMapping("/pdf/create")
    public R<CompareResponse> createPdfCompare(
            @RequestParam("file1") MultipartFile fileA,
            @RequestParam("file2") MultipartFile fileB,
            @RequestParam(value = "ignoreSpaces", defaultValue = "true") Boolean ignoreSpaces) {

        return createCompare(fileA, fileB, "pdf", ignoreSpaces, false);
    }

    /**
     * 混合比对接口
     */
    @PostMapping("/mixed/create")
    public R<CompareResponse> createMixedCompare(
            @RequestParam("file1") MultipartFile fileA,
            @RequestParam("file2") MultipartFile fileB,
            @RequestParam(value = "ignoreSpaces", defaultValue = "true") Boolean ignoreSpaces) {

        return createCompare(fileA, fileB, "mixed", ignoreSpaces, false);
    }

    /**
     * 保存临时文件
     */
    private String saveTempFile(MultipartFile file) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        // 仅保留扩展名，丢弃原始文件名（getOriginalFilename 可能含 ../ 造成路径穿越）
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null) {
            int dot = original.lastIndexOf('.');
            if (dot >= 0) ext = original.substring(dot);
        }
        String filename = UUID.randomUUID() + ext;
        Path tempPath = Path.of(tempDir, filename);
        Files.write(tempPath, file.getBytes());
        return tempPath.toString();
    }

    /**
     * 检测文档类型
     */
    private DocType detectDocumentType(MultipartFile fileA, MultipartFile fileB, String docTypeParam) {
        // 如果明确指定了类型
        if (!"auto".equals(docTypeParam)) {
            try {
                return DocType.fromCode(docTypeParam);
            } catch (IllegalArgumentException e) {
                log.warn("指定的文档类型无效: {}, 使用自动检测", docTypeParam);
            }
        }

        // 自动检测
        try {
            DocType typeA = documentConverter.detectType(fileA.getOriginalFilename());
            DocType typeB = documentConverter.detectType(fileB.getOriginalFilename());

            // 如果两个文件类型相同，使用该类型；否则使用混合模式
            if (typeA == typeB) {
                return typeA;
            } else {
                log.info("两个文件类型不同: {} vs {}, 使用混合模式", typeA, typeB);
                return DocType.MIXED;
            }
        } catch (Exception e) {
            log.warn("文档类型检测失败，使用混合模式: {}", e.getMessage());
            return DocType.MIXED;
        }
    }

    /**
     * 验证文件
     */
    private void validateFiles(MultipartFile fileA, MultipartFile fileB) {
        if (fileA == null || fileA.isEmpty()) {
            throw new IllegalArgumentException("文档A不能为空");
        }
        if (fileB == null || fileB.isEmpty()) {
            throw new IllegalArgumentException("文档B不能为空");
        }

        // 检查文件大小限制
        long maxSize = 200 * 1024 * 1024; // 200MB
        if (fileA.getSize() > maxSize || fileB.getSize() > maxSize) {
            throw new IllegalArgumentException("文件大小超过限制（200MB）");
        }
    }

    /**
     * 查询比对任务状态
     *
     * GET /api/compare/status/{sessionId}
     * 前端预览页面轮询用，比对完成后触发页面刷新。
     */
    @GetMapping("/status/{sessionId}")
    public R<Map<String, Object>> getStatus(@PathVariable String sessionId) {
        CompareTask task = compareService.getTaskBySessionId(sessionId);
        if (task == null) {
            return R.fail("任务不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("sessionId", sessionId);
        data.put("status", task.getStatus());
        data.put("similarity", task.getSimilarity());
        data.put("errorMessage", task.getErrorMessage());
        return R.ok(data);
    }

    /**
     * 下载比对任务的原始文档
     *
     * GET /api/compare/file/{sessionId}/{n}  (n=1 文档A, n=2 文档B)
     * 预览页面将文件字节喂给 OnlyOffice 渲染。
     */
    @GetMapping("/file/{sessionId}/{n}")
    public ResponseEntity<byte[]> getFile(@PathVariable String sessionId, @PathVariable int n) {
        if (n != 1 && n != 2) {
            return ResponseEntity.badRequest().build();
        }
        CompareTask task = compareService.getTaskBySessionId(sessionId);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        String filePath = (n == 1) ? task.getFile1Path() : task.getFile2Path();
        String fileName = (n == 1) ? task.getFileName1() : task.getFileName2();
        if (fileName == null) {
            fileName = "document-" + n;
        }
        try {
            byte[] bytes = Files.readAllBytes(Path.of(filePath));
            return ResponseEntity.ok()
                    .header("Content-Disposition", "inline; filename=\"" + fileName + "\"")
                    .contentType(guessMediaType(fileName))
                    .body(bytes);
        } catch (IOException e) {
            log.error("读取任务文件失败: sessionId={}, n={}", sessionId, n, e);
            return ResponseEntity.notFound().build();
        }
    }

    /** 扩展名 → Content-Type 查表 */
    private static final Map<String, MediaType> MEDIA_TYPES = Map.of(
            ".docx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            ".doc", MediaType.parseMediaType("application/msword"),
            ".pdf", MediaType.APPLICATION_PDF,
            ".xlsx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            ".txt", MediaType.TEXT_PLAIN
    );

    /** 根据扩展名猜测 Content-Type */
    private MediaType guessMediaType(String fileName) {
        if (fileName == null) return MediaType.APPLICATION_OCTET_STREAM;
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) return MediaType.APPLICATION_OCTET_STREAM;
        return MEDIA_TYPES.getOrDefault(fileName.substring(dot).toLowerCase(), MediaType.APPLICATION_OCTET_STREAM);
    }
}
