package com.xian.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xian.library.common.BusinessException;
import com.xian.library.dto.LoginRequest;
import com.xian.library.entity.LibraryUser;
import com.xian.library.mapper.LibraryUserMapper;
import com.xian.library.security.JwtUtil;
import com.xian.library.security.LoginUser;
import com.xian.library.vo.LoginVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final LibraryUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(LibraryUserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(LoginRequest request) {
        LibraryUser user = userMapper.selectOne(new LambdaQueryWrapper<LibraryUser>()
                .eq(LibraryUser::getReaderNo, request.getReaderNo()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(401, "读者号或密码错误");
        }
        String token = jwtUtil.generate(new LoginUser(user.getId(), user.getReaderNo(), user.getName(), user.getRole()));
        return new LoginVO(token, user.getId(), user.getReaderNo(), user.getName(), user.getRole());
    }

    public LoginVO me(Long userId) {
        LibraryUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return new LoginVO(null, user.getId(), user.getReaderNo(), user.getName(), user.getRole());
    }
}
