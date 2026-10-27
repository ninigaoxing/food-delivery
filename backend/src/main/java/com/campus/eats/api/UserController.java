package com.campus.eats.api;

import com.campus.eats.common.Result;
import com.campus.eats.domain.UserAccount;
import com.campus.eats.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 用户接口（契约 §2.8）。 */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Result<UserAccount> profile() {
        return Result.ok(userService.profile());
    }

    @GetMapping("/overview")
    public Result<Map<String, Long>> overview() {
        return Result.ok(userService.overview());
    }
}
