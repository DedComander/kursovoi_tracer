package com.financetracker.controller;

import com.financetracker.model.User;
import com.financetracker.repository.UserRepository;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Имя пользователя для шапки сайта на всех страницах. */
@ControllerAdvice
public class GlobalModelAttributes {

    private final UserRepository userRepository;

    public GlobalModelAttributes(UserRepository userRepository) {
        this.userRepository = userRepository;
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
}
