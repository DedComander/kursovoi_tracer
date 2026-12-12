package com.financetracker.controller;

import com.financetracker.dto.SystemCategoryForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.enums.Role;
import com.financetracker.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public String users(Model model) {
        model.addAttribute("users", adminService.findAllUsers());
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Integer id,
                             Principal principal,
                             RedirectAttributes redirect) {
        try {
            boolean enabled = adminService.toggleUserEnabled(id, principal.getName());
            redirect.addFlashAttribute("message",
                    enabled ? "Пользователь разблокирован" : "Пользователь заблокирован");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Integer id,
                             @RequestParam Role role,
                             Principal principal,
                             RedirectAttributes redirect) {
        try {
            adminService.changeRole(id, role, principal.getName());
            redirect.addFlashAttribute("message", "Роль изменена на " + role.name());
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/categories")
    public String categories(Model model) {
        model.addAttribute("form", new SystemCategoryForm());
        model.addAttribute("categories", adminService.findAllCategories());
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String addCategory(@Valid @ModelAttribute("form") SystemCategoryForm form,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                adminService.createSystemCategory(form);
                redirect.addFlashAttribute("message", "Системная категория добавлена");
                return "redirect:/admin/categories";
            } catch (BusinessException e) {
                result.rejectValue("name", "duplicate", e.getMessage());
            }
        }
        model.addAttribute("categories", adminService.findAllCategories());
        return "admin/categories";
    }
}