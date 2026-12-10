package com.cqpb.servmarket.auth.controller;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.common.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "00-认证与角色底座")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthController(SysUserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password
    ) {}

    @Operation(summary = "账号密码登录获取JWT令牌")
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        SysUser user = userRepository.findByUsername(req.username())
                .orElseThrow(() -> new BusinessException(401, "用户名或密码错误"));
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(403, "账号已被停用");
        }
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRoleCode(), user.getRealName());
        return ApiResponse.ok(Map.of("token", token, "user", user));
    }

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public ApiResponse<SysUser> me(Authentication authentication) {
        SysUser user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        return ApiResponse.ok(user);
    }

    @Operation(summary = "获取可参与审批/经办的系统用户列表")
    @GetMapping("/users")
    public ApiResponse<List<SysUser>> listUsers() {
        return ApiResponse.ok(userRepository.findAll());
    }
}
