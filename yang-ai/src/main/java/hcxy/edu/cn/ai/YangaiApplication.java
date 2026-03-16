package hcxy.edu.cn.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("hcxy.edu.cn.ai.mapper")
@SpringBootApplication
public class YangaiApplication {

    public static void main(String[] args) {
        SpringApplication.run(YangaiApplication.class, args);
    }

}
