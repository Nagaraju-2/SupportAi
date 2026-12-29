
package com.tms.demo;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class JwtTestController {

    @GetMapping("/protected")
    public Map<String, Object> protectedApi(Authentication authentication) {

        return Map.of(
            "message", "JWT authentication successful!",
            "userId", authentication.getPrincipal(),
            "roles", authentication.getAuthorities()
        );
    }
}
