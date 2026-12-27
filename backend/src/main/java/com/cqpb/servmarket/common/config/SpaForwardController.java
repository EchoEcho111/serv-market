package com.cqpb.servmarket.common.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 单容器/云端部署时将 Vue Router History 模式的前端路由转发至 index.html。
 * 所有 /api、/swagger-ui、/v3、/h2-console、/assets 及带后缀的静态资源均不受影响。
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/{p1:^(?!api$|swagger-ui$|v3$|h2-console$|assets$|error$)[^\\.]+$}",
            "/{p1:^(?!api$|swagger-ui$|v3$|h2-console$|assets$|error$)[^\\.]+$}/{p2:[^\\.]+}",
            "/{p1:^(?!api$|swagger-ui$|v3$|h2-console$|assets$|error$)[^\\.]+$}/{p2:[^\\.]+}/{p3:[^\\.]+}"
    })
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
