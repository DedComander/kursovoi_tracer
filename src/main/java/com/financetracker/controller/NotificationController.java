package com.financetracker.controller;

import com.financetracker.exception.BusinessException;
import com.financetracker.model.User;
import com.financetracker.service.NotificationService;
import com.financetracker.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    @GetMapping("/notifications")
    public String notifications(Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("notifications", notificationService.getRecent(user.getId()));
        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            User user = userService.getByEmail(principal.getName());
            notificationService.markRead(user.getId(), id);
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(Principal principal, RedirectAttributes redirect) {
        User user = userService.getByEmail(principal.getName());
        notificationService.markAllRead(user.getId());
        redirect.addFlashAttribute("message", "Все уведомления отмечены прочитанными");
        return "redirect:/notifications";
    }
}
