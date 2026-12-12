package com.financetracker.service;

import com.financetracker.dto.SystemCategoryForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.Category;
import com.financetracker.model.User;
import com.financetracker.model.enums.Role;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    public AdminService(UserRepository userRepository, CategoryRepository categoryRepository) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<User> findAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional
    public boolean toggleUserEnabled(Integer id, String currentEmail) {
        User user = findUser(id);
        if (user.getEmail().equalsIgnoreCase(currentEmail)) {
            throw new BusinessException("Нельзя заблокировать самого себя");
        }
        user.setEnabled(!user.isEnabled());
        return user.isEnabled();
    }

    @Transactional
    public void changeRole(Integer id, Role role, String currentEmail) {
        User user = findUser(id);
        if (user.getEmail().equalsIgnoreCase(currentEmail) && role != Role.ADMIN) {
            throw new BusinessException("Нельзя снять роль ADMIN с самого себя");
        }
        user.setRole(role);
    }

    @Transactional(readOnly = true)
    public List<Category> findAllCategories() {
        return categoryRepository.findAllWithUser();
    }

    @Transactional
    public void createSystemCategory(SystemCategoryForm form) {
        String name = form.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndSystemTrue(name)) {
            throw new BusinessException("Системная категория с таким названием уже есть");
        }
        Category category = new Category();
        category.setName(name);
        category.setType(form.getType());
        category.setSystem(true);
        String icon = form.getIcon() == null ? "" : form.getIcon().trim();
        category.setIcon(icon.isEmpty() ? null : icon);
        categoryRepository.save(category);
    }

    private User findUser(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));
    }
}