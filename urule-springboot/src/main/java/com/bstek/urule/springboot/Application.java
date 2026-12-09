package com.bstek.urule.springboot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * @author Jacky.gao
 * @since 2016年10月12日
 *
 * urule-console 的装配已改由 Spring Boot 自动配置接管
 * （见 urule-console jar 内的 META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports），
 * 因此不再需要 @ImportResource 引入 context.xml。
 */
@SpringBootApplication
public class Application {
	public static void main(String[] args) {
		SpringApplication.run(Application.class,args);
	}
}
