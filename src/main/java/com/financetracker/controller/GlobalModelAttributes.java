package com.financetracker.controller;

import com.financetracker.model.User;
import com.financetracker.repository.UserRepository;
import com.financetracker.service.NotificationService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;
import org.springframework.security.core.Authentication;

/** Имя пользователя для шапки сайта на всех страницах. */
@ControllerAdvice
public class GlobalModelAttributes {

    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public GlobalModelAttributes(UserRepository userRepository, NotificationService notificationService) {
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @ModelAttribute("currentUserName")
    public String currentUserName(Principal principal) {
        if (principal == null) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .map(User::getName)
                .orElse(principal.getName());
    }

    /** Количество непрочитанных уведомлений для значка в меню. */
    @ModelAttribute("unreadNotifications")
    public long unreadNotifications(Principal principal) {
        return principal == null ? 0 : notificationService.countUnreadByEmail(principal.getName());
    }

    @ModelAttribute("currentUserEmail")
    public String currentUserEmail(Principal principal) {
        return principal == null ? null : principal.getName();
    }

    @ModelAttribute("currentUserIsAdmin")
    public boolean currentUserIsAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
