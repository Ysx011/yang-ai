package hcxy.edu.cn.ai.entity.query;

import lombok.Data;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;

@Data
public class CourseQuery {
    //通过 @ToolParam 注解，它将 Java 类的结构“翻译”给 AI 模型，告诉 AI：“如果你需要查询课程，请按照这个格式提供参数”。
    @ToolParam(required = false, description = "课程类型：编程、设计、自媒体、其它")
    private String type;
    //required = false: 表示这个参数是可选的。AI 可以根据用户的意图决定是否传递这个参数。如果用户没说想学什么类型，AI 就不会填这个字段。
    @ToolParam(required = false, description = "学历要求：0-无、1-初中、2-高中、3-大专、4-本科及本科以上")
    private Integer edu;
    //这里明确列出了可选值：“编程、设计、自媒体、其它”。这指导 AI 在提取用户意图时，必须将用户的模糊描述（如“我想做视频”）映射到这些具体的枚举值（如“自媒体”）上。
    @ToolParam(required = false, description = "排序方式")
    private List<Sort> sorts;

    @Data
    public static class Sort {
        //限制 AI 只能在 price（价格）和 duration（时长）之间选择。防止 AI 生成数据库中不存在的字段名（如 name）导致 SQL 报错。
        @ToolParam(required = false, description = "排序字段: price或duration")
        private String field;
        //明确告诉 AI 这里需要布尔值。true 代表升序（从小到大），false 代表降序（从大到小）
        @ToolParam(required = false, description = "是否是升序: true/false")
        private Boolean asc;
    }
}