package com.financetracker.service;

import com.financetracker.dto.RegisterForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.User;
import com.financetracker.model.enums.Role;
import com.financetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User demoUser;
    private RegisterForm form;

    @BeforeEach
    void setUp() {
        demoUser = new User();
        demoUser.setId(1);
        demoUser.setName("Иван");
        demoUser.setEmail("demo@mail.ru");
        demoUser.setPasswordHash("bcrypt-hash");
        demoUser.setRole(Role.USER);

        form = new RegisterForm();
        form.setName("  Иван  ");
        form.setEmail("  DEMO@Mail.RU  ");
        form.setPassword("secret1");
    }



    @Test
    @DisplayName("emailExists: существующий e-mail возвращает true")
    void emailExists_shouldReturnTrue() {

        when(userRepository.existsByEmailIgnoreCase("demo@mail.ru")).thenReturn(true);


        boolean exists = userService.emailExists("demo@mail.ru");


        assertTrue(exists);
    }

    @Test
    @DisplayName("emailExists: неизвестный e-mail возвращает false")
    void emailExists_shouldReturnFalse() {
        when(userRepository.existsByEmailIgnoreCase("ghost@mail.ru")).thenReturn(false);

        boolean exists = userService.emailExists("ghost@mail.ru");

        assertFalse(exists);
    }

    @Test
    @DisplayName("getByEmail: найденный пользователь возвращается")
    void getByEmail_shouldReturnUser() {
        when(userRepository.findByEmailIgnoreCase("demo@mail.ru"))
                .thenReturn(Optional.of(demoUser));

        User result = userService.getByEmail("demo@mail.ru");

        assertNotNull(result);
        assertAll(
                () -> assertEquals(1, result.getId()),
                () -> assertEquals("Иван", result.getName()),
                () -> assertEquals("demo@mail.ru", result.getEmail()),
                () -> assertEquals(Role.USER, result.getRole())
        );
    }

    @Test
    @DisplayName("register: возвращает сохранённого пользователя с нормализованными полями")
    void register_shouldReturnSavedUser() {
        when(passwordEncoder.encode("secret1")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.register(form);

        assertNotNull(result);
        assertAll(
                () -> assertEquals("Иван", result.getName()),
                () -> assertEquals("demo@mail.ru", result.getEmail()),
                () -> assertEquals("bcrypt-hash", result.getPasswordHash()),
                () -> assertEquals(Role.USER, result.getRole())
        );
    }



    @Test
    @DisplayName("emailExists: пробелы по краям обрезаются перед запросом")
    void emailExists_shouldTrimInput() {
        when(userRepository.existsByEmailIgnoreCase("demo@mail.ru")).thenReturn(true);

        boolean exists = userService.emailExists("  demo@mail.ru  ");

        assertTrue(exists);
        verify(userRepository).existsByEmailIgnoreCase("demo@mail.ru");
    }

    @Test
    @DisplayName("getByEmail: отсутствующий пользователь даёт BusinessException")
    void getByEmail_shouldThrowWhenUserNotFound() {
        when(userRepository.findByEmailIgnoreCase("ghost@mail.ru"))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.getByEmail("ghost@mail.ru")
        );

        assertEquals("Пользователь не найден", exception.getMessage());
    }

    @Test
    @DisplayName("register: хеширует пароль и вызывает save ровно один раз")
    void register_shouldHashPasswordAndSaveOnce() {
        when(passwordEncoder.encode("secret1")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        userService.register(form);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(passwordEncoder, times(1)).encode("secret1");
        verify(userRepository, times(1)).save(captor.capture());

        User saved = captor.getValue();
        assertAll(
                () -> assertEquals("Иван", saved.getName()),
                () -> assertEquals("demo@mail.ru", saved.getEmail()),
                () -> assertEquals("bcrypt-hash", saved.getPasswordHash()),
                () -> assertNotEquals("secret1", saved.getPasswordHash()),
                () -> assertEquals(Role.USER, saved.getRole())
        );
    }
}
