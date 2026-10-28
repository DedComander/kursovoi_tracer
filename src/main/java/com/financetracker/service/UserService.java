package com.financetracker.service;

import com.financetracker.dto.RegisterForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.User;
import com.financetracker.model.enums.Role;
import com.financetracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(email.trim());
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));
    }

    @Transactional
    public User register(RegisterForm form) {
        User user = new User();
        user.setName(form.getName().trim());
        user.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(form.getPassword())); // НФ1: пароль хранится в виде хеша
        user.setRole(Role.USER);
        return userRepository.save(user);
    }
}
