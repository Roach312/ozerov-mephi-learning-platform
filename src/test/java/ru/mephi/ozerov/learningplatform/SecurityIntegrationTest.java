package ru.mephi.ozerov.learningplatform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.service.UserService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("JWT и разграничение ролей")
class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Test
    @DisplayName("без токена — 401, неверный пароль — 401, регистрация выдаёт токен студента")
    void authentication() throws Exception {
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isUnauthorized());

        userService.create(new CreateUserRequest("Анна", "anna@test.local", Role.STUDENT, "password", null));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"anna@test.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Новый студент","email":"new@test.local","password":"password"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        String token = login("new@test.local", "password");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@test.local"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    @DisplayName("студент не создаёт курсы и не читает чужие работы; преподаватель создаёт только свой курс")
    void rolesAreSeparated() throws Exception {
        Long teacherId = userService.create(new CreateUserRequest(
                "Иван", "ivan@test.local", Role.TEACHER, "password", null)).id();
        Long otherTeacherId = userService.create(new CreateUserRequest(
                "Мария", "maria@test.local", Role.TEACHER, "password", null)).id();
        Long studentId = userService.create(new CreateUserRequest(
                "Алиса", "alice@test.local", Role.STUDENT, "password", null)).id();

        String student = login("alice@test.local", "password");
        String teacher = login("ivan@test.local", "password");

        mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Курс студента", teacherId)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Чужой курс", otherTeacherId)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + teacher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson("Свой курс", teacherId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Свой курс"));

        mockMvc.perform(get("/api/users/" + teacherId + "/submissions")
                        .header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users/" + studentId + "/submissions")
                        .header("Authorization", "Bearer " + student))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/" + studentId + "/performance")
                        .header("Authorization", "Bearer " + teacher))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden());
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        int tokenAt = body.indexOf("\"token\":\"") + "\"token\":\"".length();
        return body.substring(tokenAt, body.indexOf('"', tokenAt));
    }

    private static String courseJson(String title, Long teacherId) {
        return "{\"title\":\"%s\",\"teacherId\":%d}".formatted(title, teacherId);
    }
}
