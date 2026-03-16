package hcxy.edu.cn.ai.repository;

import java.util.List;
//	ChatHistoryRepository会话列表 (有哪些聊天窗口)，而ChatMemory是聊天详情 (每个窗口里说了什么)
public interface ChatHistoryRepository {

    /**
     * 保存会话记录
     * @param type 业务类型，如：chat、service、pdf
     * @param chatId 会话ID
     */
    void save(String type, String chatId);

    /**
     * 获取会话ID列表
     * @param type 业务类型，如：chat、service、pdf
     * @return 会话ID列表
     */
    List<String> getChatIds(String type);
}
