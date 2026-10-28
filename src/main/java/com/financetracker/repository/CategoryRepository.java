package com.financetracker.repository;

import com.financetracker.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Integer> {

    /** Системные категории + категории пользователя. */
    @Query("select c from Category c where c.system = true or c.user.id = :userId order by c.type, c.name")
    List<Category> findAvailable(@Param("userId") Integer userId);
}
