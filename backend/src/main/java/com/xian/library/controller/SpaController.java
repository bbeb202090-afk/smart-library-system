package com.xian.library.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Railway 单容器部署时前端静态资源由 Spring Boot 托管。
 * 刷新 /catalog、/admin/books 等前端 history 路由需要回退到 index.html；
 * Docker Compose 下由 Nginx 负责回退，本控制器不影响 /api 接口。
 */
@Controller
public class SpaController {

    @GetMapping({
            "/login",
            "/catalog",
            "/catalog/{id}",
            "/loans",
            "/guide",
            "/events",
            "/assistant",
            "/admin",
            "/admin/{section}",
            "/admin/{section}/{id}"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
