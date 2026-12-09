package ch.zhaw.prometheus.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** The dedicated study host exposes the invitation flow and its authenticated APIs. */
@Configuration
@ConditionalOnProperty(name = "prometheus.study.dedicated-web", havingValue = "true")
public class StudyWebDeployment implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (request.getRequestURI().equals("/") && request.getMethod().equals("GET")) {
                    response.setStatus(302);
                    response.setHeader("Location", "/hri-study/index.html");
                } else {
                    response.setStatus(404);
                }
                return false;
            }
        }).excludePathPatterns("/hri-study/**", "/api/study/**", "/admin/study/**", "/actuator/health", "/error",
                "/valerian/components/views.js", "/valerian/components/templates.js", "/valerian/embodiment/**", "/valerian/hand/**")
                .order(Ordered.HIGHEST_PRECEDENCE);
    }
}
