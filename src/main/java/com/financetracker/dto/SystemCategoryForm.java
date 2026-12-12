package com.financetracker.dto;

import com.financetracker.model.enums.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SystemCategoryForm {

    @NotBlank(message = "Введите название")
    @Size(max = 100, message = "Не более 100 символов")
    private String name;

    @NotNull(message = "Выберите тип")
    private CategoryType type = CategoryType.EXPENSE;

    @Size(max = 50, message = "Не более 50 символов")
    private String icon;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CategoryType getType() {
        return type;
    }

    public void setType(CategoryType type) {
        this.type = type;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}