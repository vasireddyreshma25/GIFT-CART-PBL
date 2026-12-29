package com.giftcart.controller;

import com.giftcart.config.AuthInterceptor;
import com.giftcart.dto.RegisterRequest;
import com.giftcart.model.Role;
import com.giftcart.model.User;
import com.giftcart.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/register")
    public String showRegisterForm(HttpSession session, Model model) {
        if (session.getAttribute(AuthInterceptor.SESSION_USER) != null) {
            return "redirect:/";
        }
        model.addAttribute("registerRequest", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegister(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
                                  BindingResult bindingResult,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.registerCustomer(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Please log in with your email and password.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/login")
    public String showLoginForm(HttpSession session,
                                @RequestParam(value = "error", required = false) String error,
                                Model model) {
        User existing = (User) session.getAttribute(AuthInterceptor.SESSION_USER);
        if (existing != null) {
            return existing.getRole() == Role.ADMIN ? "redirect:/admin/dashboard" : "redirect:/customer/dashboard";
        }
        if (error != null) {
            model.addAttribute("errorMessage", error);
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String processLogin(@RequestParam String email,
                               @RequestParam String password,
                               HttpSession session,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        try {
            User user = authService.authenticate(email, password);
            session.setAttribute(AuthInterceptor.SESSION_USER, user);
            redirectAttributes.addFlashAttribute("successMessage", "Welcome back, " + user.getFullName() + "!");
            if (user.getRole() == Role.ADMIN) {
                return "redirect:/admin/dashboard";
            }
            return "redirect:/customer/dashboard";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("enteredEmail", email);
            return "auth/login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("successMessage", "You have been logged out safely.");
        return "redirect:/login";
    }
}
