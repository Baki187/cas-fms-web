package com.casfms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * React (SPA) yönlendirmesi: /api ile başlamayan ve dosya olmayan (nokta içermeyen) yollar
 * index.html'e forward edilir. Böylece /login veya /missions/5 sayfası yenilendiğinde 404 alınmaz;
 * yolu React Router çözer.
 *
 * İlk segment api, assets, swagger-ui, v3 veya error ise eşleşmez (bunlar kendi işleyicilerine gider).
 * Üç seviye derinlik prototip için yeterlidir.
 */
@Controller
public class SpaForwardController {

    private static final String FIRST = "{first:^(?!api$|assets$|swagger-ui$|v3$|error$)[^.]*}";
    private static final String NEXT = "{next:[^.]*}";
    private static final String LAST = "{last:[^.]*}";

    @GetMapping({
        "/" + FIRST,
        "/" + FIRST + "/" + LAST,
        "/" + FIRST + "/" + NEXT + "/" + LAST
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
