package hcxy.edu.cn.ai.config;

import hcxy.edu.cn.ai.constants.SystemConstants;
import hcxy.edu.cn.ai.model.AlibabaOpenAiChatModel;
import hcxy.edu.cn.ai.tools.CourseTools;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.autoconfigure.openai.OpenAiChatProperties;
import org.springframework.ai.autoconfigure.openai.OpenAiConnectionProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.chat.observation.ChatModelObservationConvention;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.SimpleApiKey;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;

@Configuration
public class CommonConfiguration {

    @Bean
    public ChatMemory chatMemory() {//ChatMemory这是一个接口，定义了存储和检索聊天消息的方法。
        return new InMemoryChatMemory();//InMemoryChatMemory是一个内存中的聊天记忆实现，用于存储和检索聊天消息。
    }

/**
 * 创建并配置一个向量存储(Bean)的方法
 * 该方法使用OpenAI的嵌入模型来构建一个简单的向量存储
 *
 * @param embeddingModel OpenAI的嵌入模型，用于生成文本的向量表示
 * @return 返回一个配置好的SimpleVectorStore实例，用于存储和检索向量数据
 */
    @Bean
    public VectorStore vectorStore(OpenAiEmbeddingModel embeddingModel) {
    // 使用构建器模式创建SimpleVectorStore实例
    // 将传入的embeddingModel配置到向量存储中
        return SimpleVectorStore.builder(embeddingModel).build();
    }

/**
 * 配置ChatClient Bean，用于构建聊天客户端实例
 * @param model 阿里云开放AI聊天模型实例
 * @param chatMemory 聊天记忆实例，用于保存对话上下文
 * @return 配置好的ChatClient实例
 */
    @Bean
    public ChatClient chatClient(AlibabaOpenAiChatModel model, ChatMemory chatMemory) {
    // 使用ChatClient构建器创建实例
        return ChatClient
            // 设置阿里云开放AI聊天模型
                .builder(model)
            // 设置默认聊天选项，指定使用qwen-omni-turbo模型
                .defaultOptions(ChatOptions.builder().model("qwen-omni-turbo").build())
            // 设置默认系统提示词，定义助手的身份和语气
                .defaultSystem("你是一个热心、可爱的智能助手，你的名字叫小布布，请以小布布的身份和语气回答问题。")
            // 添加默认顾问，包括日志记录器和聊天记忆顾问
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),           // 简单日志顾问，用于记录对话日志
                        new MessageChatMemoryAdvisor(chatMemory)  // 消息聊天记忆顾问，用于维护对话上下文
                )
                .build();//，最终创建并返回一个配置好的、可用的 ChatClient 实例。
    }

    @Bean
    public ChatClient gameChatClient(OpenAiChatModel model, ChatMemory chatMemory) {
        return ChatClient
                .builder(model)
                .defaultSystem(SystemConstants.GAME_SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        new MessageChatMemoryAdvisor(chatMemory)
                )
                .build();
    }

    @Bean
    public ChatClient serviceChatClient(AlibabaOpenAiChatModel model, ChatMemory chatMemory, CourseTools courseTools) {
        return ChatClient
                .builder(model)
                .defaultSystem(SystemConstants.SERVICE_SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        new MessageChatMemoryAdvisor(chatMemory)
                )
                .defaultTools(courseTools)//将 CourseTools 工具类注册为该 ChatClient 的全局默认工具
                .build();
    }

/**
 * 创建一个用于PDF聊天的ChatClient Bean配置
 *
 * @param model OpenAiChatModel实例，用于处理AI模型交互
 * @param chatMemory ChatMemory实例，用于存储聊天记忆
 * @param vectorStore VectorStore实例，用于存储和检索向量数据
 * @return 配置好的ChatClient实例，具有系统提示、日志记录、记忆和问答功能
 */
    @Bean
    public ChatClient pdfChatClient(OpenAiChatModel model, ChatMemory chatMemory, VectorStore vectorStore) {
        return ChatClient
            // 使用提供的OpenAiChatModel构建ChatClient
                .builder(model)
            // 设置默认系统提示，指导AI根据上下文回答问题，避免编造信息
                .defaultSystem("请根据上下文回答问题，遇到上下文没有的问题，不要随意编造。")
            // 添加默认顾问，包括日志记录、聊天记忆和问答功能
                .defaultAdvisors(
                    // SimpleLoggerAdvisor用于记录聊天日志
                        new SimpleLoggerAdvisor(),
                    // MessageChatMemoryAdvisor用于维护聊天对话的上下文记忆
                        new MessageChatMemoryAdvisor(chatMemory),
                    // QuestionAnswerAdvisor基于向量存储提供问答功能
                        new QuestionAnswerAdvisor(
                                vectorStore,
                            // 配置搜索请求，设置相似度阈值为0.6，返回最相关的2个结果
                                SearchRequest.builder()
                                        .similarityThreshold(0.6)
                                        .topK(2)
                                        .build()
                        )
                )
            // 构建并返回配置完成的ChatClient实例
                .build();
    }

    @Bean
    public AlibabaOpenAiChatModel alibabaOpenAiChatModel(OpenAiConnectionProperties commonProperties, OpenAiChatProperties chatProperties, ObjectProvider<RestClient.Builder> restClientBuilderProvider, ObjectProvider<WebClient.Builder> webClientBuilderProvider, ToolCallingManager toolCallingManager, RetryTemplate retryTemplate, ResponseErrorHandler responseErrorHandler, ObjectProvider<ObservationRegistry> observationRegistry, ObjectProvider<ChatModelObservationConvention> observationConvention) {
        String baseUrl = StringUtils.hasText(chatProperties.getBaseUrl()) ? chatProperties.getBaseUrl() : commonProperties.getBaseUrl();
        String apiKey = StringUtils.hasText(chatProperties.getApiKey()) ? chatProperties.getApiKey() : commonProperties.getApiKey();
        String projectId = StringUtils.hasText(chatProperties.getProjectId()) ? chatProperties.getProjectId() : commonProperties.getProjectId();
        String organizationId = StringUtils.hasText(chatProperties.getOrganizationId()) ? chatProperties.getOrganizationId() : commonProperties.getOrganizationId();
        Map<String, List<String>> connectionHeaders = new HashMap<>();
        if (StringUtils.hasText(projectId)) {
            connectionHeaders.put("OpenAI-Project", List.of(projectId));
        }

        if (StringUtils.hasText(organizationId)) {
            connectionHeaders.put("OpenAI-Organization", List.of(organizationId));
        }
        RestClient.Builder restClientBuilder = restClientBuilderProvider.getIfAvailable(RestClient::builder);
        WebClient.Builder webClientBuilder = webClientBuilderProvider.getIfAvailable(WebClient::builder);
        OpenAiApi openAiApi = OpenAiApi.builder().baseUrl(baseUrl).apiKey(new SimpleApiKey(apiKey)).headers(CollectionUtils.toMultiValueMap(connectionHeaders)).completionsPath(chatProperties.getCompletionsPath()).embeddingsPath("/v1/embeddings").restClientBuilder(restClientBuilder).webClientBuilder(webClientBuilder).responseErrorHandler(responseErrorHandler).build();
        AlibabaOpenAiChatModel chatModel = AlibabaOpenAiChatModel.builder().openAiApi(openAiApi).defaultOptions(chatProperties.getOptions()).toolCallingManager(toolCallingManager).retryTemplate(retryTemplate).observationRegistry((ObservationRegistry) observationRegistry.getIfUnique(() -> ObservationRegistry.NOOP)).build();
        Objects.requireNonNull(chatModel);
        observationConvention.ifAvailable(chatModel::setObservationConvention);
        return chatModel;
    }
}
