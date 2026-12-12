package com.financetracker.repository;

import com.financetracker.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    List<Notification> findTop100ByUserIdOrderByCreatedAtDescIdDesc(Integer userId);

    long countByUserEmailIgnoreCaseAndReadFalse(String email);

    Optional<Notification> findByIdAndUserId(Integer id, Integer userId);

    /** Отметить прочитанными только уведомления текущего пользователя. */
    @Modifying
    @Query("update Notification n set n.read = true where n.user.id = :userId and n.read = false")
    int markAllRead(@Param("userId") Integer userId);
}
