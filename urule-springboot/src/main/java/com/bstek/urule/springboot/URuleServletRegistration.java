package com.bstek.urule.springboot;

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.http.HttpServlet;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import com.bstek.urule.console.servlet.URuleServlet;

/**
 * @author Jacky.gao
 * @since 2016年10月12日
 */
@Component
public class URuleServletRegistration {
	@Bean
	public ServletRegistrationBean<HttpServlet> registerURuleServlet(){
		ServletRegistrationBean<HttpServlet> registration=new ServletRegistrationBean<HttpServlet>(new URuleServlet(),"/urule/*");
		// 控制台的文件上传使用 request.getParts()，必须为 Servlet 开启 multipart 配置
		registration.setMultipartConfig(new MultipartConfigElement(""));
		return registration;
	}
}
