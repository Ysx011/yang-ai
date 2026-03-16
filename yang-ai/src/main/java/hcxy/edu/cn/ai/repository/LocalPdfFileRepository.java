package hcxy.edu.cn.ai.repository;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Properties;

@Slf4j
@Component
@RequiredArgsConstructor
public class LocalPdfFileRepository implements FileRepository {

    private final VectorStore vectorStore;

    // 会话id 与 文件名的对应关系，方便查询会话历史时重新加载文件
    private final Properties chatFiles = new Properties();

    @Override
    public boolean save(String chatId, Resource resource) {
        // 1.保存到本地磁盘
        String filename = resource.getFilename();
        File target = new File(Objects.requireNonNull(filename));
        if (!target.exists()) {
            try {
                Files.copy(resource.getInputStream(), target.toPath());
            } catch (IOException e) {
                log.error("Failed to save PDF resource.", e);
                return false;
            }
        }
        // 2.保存映射关系
        chatFiles.put(chatId, filename);
        return true;
    }

    @Override  // 注解：表示重写父类的方法
    public Resource getFile(String chatId) {  // 方法：获取指定聊天ID对应的文件资源

        // 使用FileSystemResource创建文件系统资源对象
        // 参数chatId用于从chatFiles属性中获取对应的文件路径
        return new FileSystemResource(chatFiles.getProperty(chatId));  // 返回文件系统资源对象
    }

/**
 * 初始化方法，在Bean属性设置完成后执行
 * 用于加载聊天配置文件和向量存储文件
 */
    @PostConstruct
    private void init() {
    // 加载chat-pdf.properties配置文件
        FileSystemResource pdfResource = new FileSystemResource("chat-pdf.properties");
        if (pdfResource.exists()) {
            try {
            // 使用UTF-8编码读取配置文件内容到chatFiles中
                chatFiles.load(new BufferedReader(new InputStreamReader(pdfResource.getInputStream(), StandardCharsets.UTF_8)));
            } catch (IOException e) {
            // 如果发生IO异常，包装为RuntimeException抛出
                throw new RuntimeException(e);
            }
        }
    // 加载chat-pdf.json向量存储文件
        FileSystemResource vectorResource = new FileSystemResource("chat-pdf.json");
        if (vectorResource.exists()) {
        // 将vectorStore转换为SimpleVectorStore实例并加载向量数据
            SimpleVectorStore simpleVectorStore = (SimpleVectorStore) vectorStore;
            simpleVectorStore.load(vectorResource);
        }
    }

/**
 * 使用@PreDestroy注解标记的方法，在容器销毁前执行
 * 用于持久化聊天文件和向量存储数据
 */
    @PreDestroy
    private void persistent() {
        try {
        // 将当前时间戳存储到chat-pdf.properties文件中
            chatFiles.store(new FileWriter("chat-pdf.properties"), LocalDateTime.now().toString());
        // 将vectorStore转换为SimpleVectorStore类型
            SimpleVectorStore simpleVectorStore = (SimpleVectorStore) vectorStore;
        // 将向量存储数据保存到chat-pdf.json文件中
            simpleVectorStore.save(new File("chat-pdf.json"));
        } catch (IOException e) {
        // 捕获IO异常并转换为运行时异常抛出
            throw new RuntimeException(e);
        }
    }
}