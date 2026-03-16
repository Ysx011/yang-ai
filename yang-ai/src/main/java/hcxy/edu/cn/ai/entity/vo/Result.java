package hcxy.edu.cn.ai.entity.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Result {
    private Integer ok;
    private String msg;

    private Result(Integer ok, String msg) {
        this.ok = ok;
        this.msg = msg;
    }//自定义的有参构造方法，访问修饰符是 private—— 这是典型的 “静态工厂方法” 设计模式，目的是禁止外部直接通过 new Result(...) 创建对象

    public static Result ok() {
        return new Result(1, "ok");
    }//ok()方法返回一个Result对象，表示操作成功

    public static Result fail(String msg) {
        return new Result(0, msg);
    }//fail()方法返回一个Result对象，表示操作失败，并附带错误信息
}