package com.xian.library.security;

/**
 * 登录态，由 JWT 解析得到并放入 UserContext。
 */
public record LoginUser(Long id, String readerNo, String name, String role) {

    public boolean isLibrarian() {
        return "LIBRARIAN".equals(role);
    }
}
