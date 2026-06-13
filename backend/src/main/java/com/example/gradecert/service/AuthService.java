package com.example.gradecert.service;

import com.example.gradecert.auth.AuthContext;
import com.example.gradecert.auth.UserSession;
import com.example.gradecert.common.BusinessException;
import com.example.gradecert.domain.Role;
import com.example.gradecert.domain.UserAccount;
import com.example.gradecert.dto.AuthDtos.AccountView;
import com.example.gradecert.dto.AuthDtos.LoginResponse;
import com.example.gradecert.dto.AuthDtos.RegisterRequest;
import com.example.gradecert.dto.AuthDtos.RegisterResponse;
import com.example.gradecert.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserAccountRepository userRepository;
    private final String secret;
    private final long tokenTtlSeconds;

    public AuthService(
            UserAccountRepository userRepository,
            @Value("${app.auth.secret}") String secret,
            @Value("${app.auth.token-ttl-seconds}") long tokenTtlSeconds
    ) {
        this.userRepository = userRepository;
        this.secret = secret;
        this.tokenTtlSeconds = tokenTtlSeconds;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(String username, String password) {
        UserAccount user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException("账号不存在"));
        if (!user.enabled) {
            throw new BusinessException("账号待管理员授权或已禁用");
        }
        if (!user.password.equals(password)) {
            throw new BusinessException("密码错误");
        }
        String token = createToken(user);
        return new LoginResponse(user.id, token, user.username, user.displayName, user.userNo, user.role);
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        Role role = request.role();
        if (role == Role.SYS_ADMIN) {
            throw new BusinessException("管理员账号不能公开注册");
        }
        String username = request.username().trim();
        String displayName = request.displayName().trim();
        String userNo = request.userNo().trim();
        if (username.isBlank() || displayName.isBlank() || userNo.isBlank()) {
            throw new BusinessException("账号、姓名和工号或学号不能为空");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("用户名已存在");
        }
        if (userRepository.existsByUserNo(userNo)) {
            throw new BusinessException("工号或学号已存在");
        }

        UserAccount user = new UserAccount();
        user.username = username;
        user.password = request.password();
        user.displayName = displayName;
        user.userNo = userNo;
        user.role = role;
        user.enabled = role == Role.STUDENT;
        userRepository.save(user);

        boolean canLogin = user.enabled;
        String message = canLogin ? "学生账号注册成功，可直接登录" : "账号已提交，等待管理员授权";
        return new RegisterResponse(toAccountView(user), canLogin, message);
    }

    public UserSession parseToken(String token) {
        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) {
            throw new SecurityException("token 格式错误");
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        if (!hmac(payload).equals(parts[1])) {
            throw new SecurityException("token 签名无效");
        }
        String[] fields = payload.split("\\|");
        if (fields.length != 3) {
            throw new SecurityException("token 内容无效");
        }
        long expiresAt = Long.parseLong(fields[2]);
        if (Instant.now().getEpochSecond() > expiresAt) {
            throw new SecurityException("token 已过期");
        }
        UserAccount user = userRepository.findByUsername(fields[0])
                .filter(candidate -> candidate.enabled)
                .orElseThrow(() -> new SecurityException("账号不存在或已禁用"));
        return new UserSession(user.id, user.username, user.displayName, user.userNo, user.role);
    }

    public UserSession currentUser() {
        UserSession session = AuthContext.get();
        if (session == null) {
            throw new SecurityException("未登录");
        }
        return session;
    }

    public UserSession requireAny(Role... roles) {
        UserSession session = currentUser();
        if (Arrays.stream(roles).noneMatch(role -> role == session.role())) {
            throw new SecurityException("当前角色无权执行该操作");
        }
        return session;
    }

    @Transactional(readOnly = true)
    public List<AccountView> listAccounts() {
        requireAny(Role.SYS_ADMIN);
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toAccountView)
                .toList();
    }

    @Transactional
    public AccountView authorizeAccount(Long id) {
        requireAny(Role.SYS_ADMIN);
        UserAccount user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("账号不存在"));
        user.enabled = true;
        return toAccountView(user);
    }

    @Transactional
    public AccountView disableAccount(Long id) {
        UserSession admin = requireAny(Role.SYS_ADMIN);
        UserAccount user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("账号不存在"));
        if (user.id.equals(admin.userId())) {
            throw new BusinessException("不能禁用当前管理员账号");
        }
        user.enabled = false;
        return toAccountView(user);
    }

    public AccountView toAccountView(UserAccount user) {
        return new AccountView(
                user.id,
                user.username,
                user.displayName,
                user.userNo,
                user.role,
                user.enabled,
                user.createdAt
        );
    }

    private String createToken(UserAccount user) {
        long expiresAt = Instant.now().plusSeconds(tokenTtlSeconds).getEpochSecond();
        String payload = user.username + "|" + user.role + "|" + expiresAt;
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encoded + "." + hmac(payload);
    }

    private String hmac(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("无法生成 token 签名", ex);
        }
    }
}
