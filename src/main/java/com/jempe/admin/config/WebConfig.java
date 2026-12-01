package com.jempe.admin.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void postHandle(@NonNull HttpServletRequest request,
                                   @NonNull HttpServletResponse response,
                                   @NonNull Object handler,
                                   ModelAndView modelAndView) {
                // En una redireccion NO se agrega: Spring pondria currentUri en la URL
                // (y en /invitacion/... eso copiaba el token al enlace del login).
                if (modelAndView != null && !esRedireccion(modelAndView)) {
                    modelAndView.addObject("currentUri", request.getRequestURI());
                }
            }
        });
    }

    private static boolean esRedireccion(ModelAndView mav) {
        String vista = mav.getViewName();
        return (vista != null && vista.startsWith("redirect:")) || mav.getView() instanceof RedirectView;
    }
}
