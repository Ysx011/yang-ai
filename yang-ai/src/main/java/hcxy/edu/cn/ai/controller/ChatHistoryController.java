package hcxy.edu.cn.ai.controller;

import hcxy.edu.cn.ai.entity.vo.MessageVO;
import hcxy.edu.cn.ai.repository.ChatHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor//代替@Autowired
@RestController//声明这是一个控制器，返回的数据会自动转换为 JSON 格式。
@RequestMapping("/ai/history")
public class ChatHistoryController {

    private final ChatHistoryRepository chatHistoryRepository;//注入了之前解析的 InMemoryChatHistoryRepository。用于获取“有哪些会话”。即对话窗口的列表。

    private final ChatMemory chatMemory;//注入了 Spring AI 的 ChatMemory（如 InMemoryChatMemory）。用于获取“某个会话里具体说了什么”。

    @GetMapping("/{type}")//路径: /ai/history/{type}。
    //例如：/ai/history/chat 表示查询普通聊天的会话列表。
    //参数: type，路径变量。对应业务类型（如 "chat", "pdf"）
    public List<String> getChatIds(@PathVariable("type") String type) {
        return chatHistoryRepository.getChatIds(type);
    }

    @GetMapping("/{type}/{chatId}")
    public List<MessageVO> getChatHistory(@PathVariable("type") String type, @PathVariable("chatId") String chatId) {
        List<Message> messages = chatMemory.get(chatId, Integer.MAX_VALUE);//获取某个会话里具体说了什么。
        if(messages == null) {
            return List.of();//如果没有消息，则返回一个空列表。
        }
        return messages.stream().map(MessageVO::new).toList();
        //这是一个方法引用，等价于 message -> new MessageVO(message)。
        //它遍历每一条 Message，调用 MessageVO 的构造函数，将复杂的 Message 对象转换为简单的 MessageVO 对象。
    }
}
