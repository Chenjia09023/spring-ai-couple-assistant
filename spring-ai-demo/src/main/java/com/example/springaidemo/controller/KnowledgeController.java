package com.example.springaidemo.controller;

import com.example.springaidemo.common.AiErrorText;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.config.PersonProperties;
import com.example.springaidemo.constants.KnowledgeConstants;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.ExtractedTextFormatter;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 资料问答（RAG，支持多 PDF 上传，按会话隔离）。
 */
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor   // 生成构造器，注入 vectorStore 和 knowledgeChatClient
public class KnowledgeController {

    private static final String UPLOAD_DIR = "uploads";
    private static final String VECTOR_FILE = UPLOAD_DIR + "/vectorstore.json";
    /** Document 元数据里标记会话的 key */
    private static final String META_SESSION = "sessionId";

    private final VectorStore vectorStore;
    private final ChatClient knowledgeChatClient;
    private final PersonProperties person;


    /** 启动时恢复向量库快照（失败不影响启动） */
    @PostConstruct
    public void restoreVectorStore() {
        File snapshot = new File(VECTOR_FILE);
        if (vectorStore instanceof SimpleVectorStore simple && snapshot.exists()) {
            try {
                simple.load(snapshot);
                System.out.println("[知识问答] 已恢复向量库快照: " + VECTOR_FILE);
            } catch (Exception e) {
                System.out.println("[知识问答] 向量库快照恢复失败: " + e.getMessage());
            }
        }
    }

    /** 上传 PDF（带 sessionId）*/
    @PostMapping("/knowledge/upload")
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam String sessionId) {
        if (file.isEmpty()) {
            throw new BusinessException("文件为空");
        }
        String original = file.getOriginalFilename();
        if (original == null || !original.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("只支持 PDF 文件");
        }
        String sid = safeSessionId(sessionId);
        String safeName = sanitize(original);
        try {
            Path dir = sessionDir(sid);
            Files.createDirectories(dir);
            Path dest = dir.resolve(safeName).toAbsolutePath().normalize();
            file.transferTo(dest.toFile());

            List<Document> documents = readPdf(dest.toFile(), sid);
            vectorStore.add(documents);
            saveVectorSnapshot();

            return Map.of("ok", true, "name", safeName, "chunks", documents.size());
        } catch (IOException e) {
            throw new BusinessException("保存失败：" + e.getMessage());
        } catch (Exception e) {
            throw new BusinessException("处理 PDF 失败：" + e.getMessage());
        }
    }

    /** 列出某会话已上传的 PDF */
    @GetMapping("/knowledge/files")
    public List<String> listFiles(@RequestParam String sessionId) {
        Path dir = sessionDir(safeSessionId(sessionId));
        if (!Files.isDirectory(dir)) return List.of();
        try (var stream = Files.list(dir)) {
            return stream
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".pdf"))
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    /** PDF 预览 */
    @GetMapping(value = "/knowledge/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> pdf(@RequestParam String sessionId,
                                        @RequestParam(required = false) String name) {
        Path dir = sessionDir(safeSessionId(sessionId));
        Path target;
        if (name != null && !name.isBlank()) {
            target = dir.resolve(sanitize(name));
        } else {
            List<String> files = listFiles(sessionId);
            if (files.isEmpty()) return ResponseEntity.notFound().build();
            target = dir.resolve(files.get(0));
        }
        File file = target.toFile();
        if (!file.exists() || file.length() == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(new FileSystemResource(file));
    }

    /** 删除某会话的 PDF */
    @DeleteMapping("/knowledge/files")
    public Map<String, Object> delete(@RequestParam String sessionId,
                                      @RequestParam String name) {
        String sid = safeSessionId(sessionId);
        String safeName = sanitize(name);
        File file = sessionDir(sid).resolve(safeName).toFile();
        if (!file.exists()) {
            throw new BusinessException(404, "文件不存在");
        }
        if (!file.delete()) {
            throw new BusinessException("删除失败");
        }
        rebuildSessionVectors(sid);
        return Map.of("ok", true, "name", safeName);
    }

    /** 重建某会话的向量：先删该会话的全部向量，再把该目录剩余 PDF 重新灌入 */
    private void rebuildSessionVectors(String sid) {
        try {
            vectorStore.delete(new FilterExpressionBuilder()
                    .eq(META_SESSION, sid).build());
        } catch (Exception e) {
            System.out.println("[知识问答] 清空会话向量失败: " + e.getMessage());
        }
        Path dir = sessionDir(sid);
        if (Files.isDirectory(dir)) {
            try (var stream = Files.list(dir)) {
                for (Path p : stream.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".pdf")).toList()) {
                    if (p.toFile().length() == 0) continue;
                    try {
                        vectorStore.add(readPdf(p.toFile(), sid));
                    } catch (Exception e) {
                        System.out.println("[知识问答] 重新灌库失败 " + p + ": " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                System.out.println("[知识问答] 遍历会话目录失败: " + e.getMessage());
            }
        }
        saveVectorSnapshot();
    }

    /** RAG 问答 */
    @RequestMapping(value = "/knowledge", produces = "text/plain;charset=UTF-8")
    public Flux<String> knowledge(@RequestParam String query,
                                  @RequestParam String sessionId) {
        String sid = safeSessionId(sessionId);
        SearchRequest request = SearchRequest.builder()
                .query(query)
                //查询最符合的几个文档返回
                .topK(1)
                //相似度大于多少的文档
                .similarityThreshold(0.5)
                //只查当前会话上传的资料
                .filterExpression(META_SESSION + " == '" + sid + "'")
                .build();
        List<Document> docs = vectorStore.similaritySearch(request);

        String context = (docs == null || docs.isEmpty())
                ? "（没有检索到相关资料，可能还没上传 PDF 或问题与资料无关）"
                : docs.stream().map(Document::getText).collect(Collectors.joining("\n\n"));

        String systemPrompt = KnowledgeConstants.prompt(person.name()) + context;
        return knowledgeChatClient.prompt()
                .system(systemPrompt)
                .user(query)
                .stream()
                .content()
                .onErrorResume(e -> Flux.just(AiErrorText.of(e)));
    }

    /** 读 PDF 按页拆成 Document */
    private List<Document> readPdf(File file, String sid) {
        PagePdfDocumentReader reader = new PagePdfDocumentReader(
                new FileSystemResource(file),
                PdfDocumentReaderConfig.builder()
                        .withPageExtractedTextFormatter(ExtractedTextFormatter.defaults())
                        //按页拆分
                        .withPagesPerDocument(1)
                        .build()
        );
        List<Document> raw = reader.read();
        // 给每页加上会话标记，供检索时过滤
        List<Document> tagged = new ArrayList<>();
        for (Document d : raw) {
            //存向量库
            tagged.add(Document.builder()
                    .text(d.getText())
                    .metadata(d.getMetadata())
                    .metadata(META_SESSION, sid)
                    .build());
        }
        return tagged;
    }

    /** 会话目录：uploads/{sessionId} */
    private Path sessionDir(String sid) {
        return Paths.get(UPLOAD_DIR, sid);
    }

    /** 保存向量库快照到磁盘 */
    private void saveVectorSnapshot() {
        if (!(vectorStore instanceof SimpleVectorStore simple)) return;
        try {
            Files.createDirectories(Paths.get(UPLOAD_DIR));
            simple.save(new File(VECTOR_FILE));
        } catch (Exception e) {
            System.out.println("[知识问答] 向量快照保存失败: " + e.getMessage());
        }
    }

    /** sessionId 安全化：只保留数字字母下划线和连字符，防止路径穿越/filter注入 */
    private String safeSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return "anonymous";
        return sessionId.replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    /** 文件名安全处理：只取最后一段，替换危险字符，防路径穿越 */
    private String sanitize(String name) {
        String base = Paths.get(name).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._\u4e00-\u9fa5-]", "_");
    }
}
