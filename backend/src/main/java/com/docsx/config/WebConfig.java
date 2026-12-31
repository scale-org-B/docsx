package com.docsx.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @Author Cursor
 * @Date 2026-07-23
 * @Version 1.0
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private DocsxProperties properties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // OnlyOffice 静态资源：配置值优先，并兜底常见工作目录。
        // 原因：application.yml 默认 file:../onlyoffice/ 是相对 user.dir 的，
        //   - IDEA 默认 user.dir=项目根 → 需 ./onlyoffice/
        //   - mvn spring-boot:run user.dir=backend → 需 ../onlyoffice/
        //   - Docker 通过 --docsx.onlyoffice-path=file:/app/onlyoffice/ 显式指定
        // Spring 会按顺序遍历这些 location，命中第一个存在的，故可全部列出兜底。
        registry.addResourceHandler("/onlyoffice/**")
                .addResourceLocations(
                        properties.getOnlyofficePath(),
                        "file:./onlyoffice/",
                        "file:../onlyoffice/");
        registry.addResourceHandler("/onlyoffice-custom/**")
                .addResourceLocations(
                        properties.getOnlyofficeCustomPath(),
                        "file:./onlyoffice-custom/",
                        "file:../onlyoffice-custom/");
        registry.addResourceHandler("/admin/**")
                .addResourceLocations("classpath:/static/admin/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowCredentials(true);
    }
}
