package hcxy.edu.cn.ai.controller;

import hcxy.edu.cn.ai.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.Media;
import org.springframework.util.MimeType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Objects;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

@RequiredArgsConstructor//Lombok 注解。它会自动生成一个包含所有final字段的构造函数。这是Spring推荐的依赖注入方式（构造器注入），替代了 @Autowired 字段注入
@RestController//声明这是一个控制器，方法的返回值会自动转换为 JSON 或 HTML 响应。
@RequestMapping("/ai")
public class ChatController {

    private final ChatClient chatClient;
    //这就是我们在CommonConfiguration.java中配置并注册到 Spring 容器的那个 Bean。Spring 自动将那个配置好的 ChatClient 注入到了这里。
    private final ChatHistoryRepository chatHistoryRepository;
    //这是一个用于持久化聊天记录的仓库组件（可能是操作数据库），用于保存会话 ID 列表，方便前端查询历史会话。
    @RequestMapping(value = "/chat", produces = "text/html;charset=utf-8")
    public Flux<String> chat(
            @RequestParam("prompt") String prompt,
            @RequestParam("chatId") String chatId,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        // 1.保存会话id
        chatHistoryRepository.save("chat", chatId);
        // 2.请求模型
        if (files == null || files.isEmpty()) {
            // 没有附件，纯文本聊天
            return textChat(prompt, chatId);
        } else {
            // 有附件，多模态聊天
            return multiModalChat(prompt, chatId, files);
        }

    }

    private Flux<String> multiModalChat(String prompt, String chatId, List<MultipartFile> files) {
        // 1.解析多媒体
        List<Media> medias = files.stream()
                .map(file -> new Media(
                                MimeType.valueOf(Objects.requireNonNull(file.getContentType())),
                                file.getResource()
                        )
                )
                .toList();
        // 2.请求模型
        return chatClient.prompt()
                //.user(...): 设置用户消息。这里使用了 Lambda 表达式 p -> ... 来构建复杂的用户消息，既包含文本 prompt，也包含媒体数组 medias。
                .user(p -> p.text(prompt).media(medias.toArray(Media[]::new)))
                //MessageChatMemoryAdvisor 需要知道“当前是哪个会话”，才能去存取正确的历史记录。这个 chatId 就是“钥匙”。Advisor 会拿着这把钥匙，去 ChatMemory（我们在第二个代码片段中配置的那个 Bean）里存取数据。
                .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId))
                .stream()
                .content();
    }

    private Flux<String> textChat(String prompt, String chatId) {
        return chatClient.prompt()
                .user(prompt)
 //这行代码通过 Lambda 表达式给 ChatClient 的会话记忆顾问配置了会话 ID 参数（CHAT_MEMORY_CONVERSATION_ID_KEY），将本次 AI 聊天请求与指定的 chatId 绑定，
                .advisors(a -> a.param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId))
                .stream()
                .content();
    }
}
