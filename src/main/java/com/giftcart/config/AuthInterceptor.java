package com.giftcart.config;

import com.giftcart.model.Role;
import com.giftcart.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER = "loggedInUser";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute(SESSION_USER) : null;

        if (uri.startsWith("/admin")) {
            if (user == null) {
                response.sendRedirect("/login?error=Please+log+in+as+Admin+to+access+this+page");
                return false;
            }
            if (user.getRole() != Role.ADMIN) {
                response.sendRedirect("/customer/dashboard?error=Access+denied.+Admin+privileges+required");
                return false;
            }
            return true;
        }

        if (uri.startsWith("/customer")
                || uri.startsWith("/cart")
                || uri.startsWith("/checkout")
                || uri.startsWith("/orders")
                || uri.startsWith("/coupons/save")
                || uri.startsWith("/coupons/unsave")) {
            if (user == null) {
                response.sendRedirect("/login?error=Please+log+in+to+continue");
                return false;
            }
        }
        return true;
    }
}
