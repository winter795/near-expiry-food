package com.food.expiring.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.http.CacheControl;

import java.util.concurrent.TimeUnit;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 使用绝对路径确保一致性
        String baseDir = System.getProperty("user.dir");
        String uploadPath;
        if (baseDir.contains("\\")) {
            uploadPath = baseDir + "\\uploads\\";
        } else {
            uploadPath = baseDir + "/uploads/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath)
                .setCacheControl(CacheControl.maxAge(30, TimeUnit.DAYS));
    }
}
