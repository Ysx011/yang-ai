package hcxy.edu.cn.ai.tools;

import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import hcxy.edu.cn.ai.entity.po.Course;
import hcxy.edu.cn.ai.entity.po.CourseReservation;
import hcxy.edu.cn.ai.entity.po.School;
import hcxy.edu.cn.ai.entity.query.CourseQuery;
import hcxy.edu.cn.ai.service.ICourseReservationService;
import hcxy.edu.cn.ai.service.ICourseService;
import hcxy.edu.cn.ai.service.ISchoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public class CourseTools {

    private final ICourseService courseService;
    private final ISchoolService schoolService;
    private final ICourseReservationService reservationService;

/**
 * 根据条件查询课程
 * @param query 查询条件，包含课程类型、教育程度和排序方式等信息，可以为null
 * @return 返回符合查询条件的课程列表
 */
    @Tool(description = "根据条件查询课程")
    public List<Course> queryCourse(@ToolParam(description = "查询的条件", required = false) CourseQuery query) {
    // 如果查询条件为空，则返回所有课程
        if (query == null) {
            return courseService.list();
        }
    // 创建查询链式包装器，并设置查询条件
        QueryChainWrapper<Course> wrapper = courseService.query()
            // 如果课程类型不为空，则添加类型等于指定值的条件
                .eq(query.getType() != null, "type", query.getType()) // type = '编程'
            // 如果教育程度不为空，则添加教育程度小于等于指定值的条件
                .le(query.getEdu() != null, "edu", query.getEdu());// edu <= 2
    // 如果排序条件不为空，则添加排序条件
        if (query.getSorts() != null && !query.getSorts().isEmpty()) {
        // 遍历所有排序条件
            for (CourseQuery.Sort sort : query.getSorts()) {
            // 根据排序字段、排序方向（升序/降序）添加排序条件
                wrapper.orderBy(true, sort.getAsc(), sort.getField());
            }
        }
    // 执行查询并返回结果
        return wrapper.list();
    }

    @Tool(description = "查询所有校区")
    public List<School> querySchool() {
        return schoolService.list();
    }

    @Tool(description = "生成预约单，返回预约单号")
    public Integer createCourseReservation(
            @ToolParam(description = "预约课程") String course,
            @ToolParam(description = "预约校区") String school,
            @ToolParam(description = "学生姓名") String studentName,
            @ToolParam(description = "联系电话") String contactInfo,
            @ToolParam(description = "备注", required = false) String remark) {
        CourseReservation reservation = new CourseReservation();
        reservation.setCourse(course);
        reservation.setSchool(school);
        reservation.setStudentName(studentName);
        reservation.setContactInfo(contactInfo);
        reservation.setRemark(remark);
        reservationService.save(reservation);

        return reservation.getId();
    }
}
