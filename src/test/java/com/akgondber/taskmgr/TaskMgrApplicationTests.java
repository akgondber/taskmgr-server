package com.akgondber.taskmgr;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Task;
import com.akgondber.taskmgr.model.Workspace;
import com.akgondber.taskmgr.repository.BoardRepository;
import com.akgondber.taskmgr.repository.OrganizationRepository;
import com.akgondber.taskmgr.repository.TaskRepository;
import com.akgondber.taskmgr.repository.UserRepository;
import com.akgondber.taskmgr.repository.WorkspaceRepository;

import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest
@WithMockUser(username = "admin_user")
class TaskMgrApplicationTests {
    private MockMvc mockMvc;
    private Workspace defaultWorkspace;
    private Organization testOrg;
    private AppUser adminUser;
    private Board defaultBoard;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders
            .webAppContextSetup(webApplicationContext)
            .apply(springSecurity())
            .build();
        taskRepository.deleteAll();
        workspaceRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();
        organizationRepository.deleteAll();

        testOrg = organizationRepository.save(new Organization("Test Corp"));
        adminUser = userRepository.save(new AppUser("admin_user", "password", testOrg, Role.ADMIN));
        defaultWorkspace = workspaceRepository.save(new Workspace("Home workspace", "Test workspace", testOrg));
        defaultBoard = boardRepository.save(new Board("General", "Default test board", defaultWorkspace, adminUser));
    }

    @Test
    @DisplayName("POST /api/tasks - создание задачи с самоназначением исполнителя")
    void testCreateAndAssignToMe() throws Exception {
        String newTaskJson = """
                {
                    "title": "Написать стили для карточки",
                    "boardId": %d,
                    "assignToMe": true
                }
                """.formatted(defaultBoard.getId());
        
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTaskJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Написать стили для карточки"))
                .andExpect(jsonPath("$.assignee.username").value("admin_user"));
        
                List<Task> tasksInDb = taskRepository.findAll();
                assertEquals(1, tasksInDb.size());
                assertEquals("admin_user", tasksInDb.get(0).getAssignee().getUsername());
                assertEquals(defaultBoard.getId(), tasksInDb.get(0).getBoard().getId());
    }

    @Test
    @DisplayName("PATCH /api/tasks/{id} - обновление статуса задачи")
    void testUpdateTask() throws Exception {
        Task savedTask = taskRepository.save(new Task("Добавить анимацию для карточек по английскому", false, testOrg, defaultBoard, adminUser));

        String updateJson = """
            {
                "completed": true
            }
        """;
        mockMvc.perform(patch("/api/tasks/" + savedTask.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                .andExpect(status().isOk());
        
        Task updatedInDb = taskRepository.findById(savedTask.getId()).orElseThrow();
        assertTrue(updatedInDb.isCompleted());
    }

    @Test
    @DisplayName("DELETE /api/tasks/{id} - успешное удаление задачи")
    void testDeleteTask() throws Exception {
        Task savedTask = taskRepository.save(new Task("Временная задача", false, testOrg, defaultBoard, adminUser));

        mockMvc.perform(delete("/api/tasks/" + savedTask.getId()))
            .andExpect(status().isNoContent());
        assertFalse(taskRepository.existsById(savedTask.getId()));
    }

    @Test
    @DisplayName("Видимость и самоназначение: сотрудник видит открытую админом задачу и берет её в работу")
    @WithMockUser(username = "employee_1")
    void testEmployeeVisibilityAndSelfAssign() throws Exception {
        AppUser employee = userRepository.save(new AppUser("employee_1", "password", testOrg, Role.EMPLOYEE));
        taskRepository.save(new Task("Секретная задача админа", false, testOrg, defaultBoard, adminUser));

        Task sharedTask = new Task("Общая задача для сотрудника", false, testOrg, defaultBoard, adminUser);
        sharedTask.getVisibleToUsers().add(employee);
        sharedTask = taskRepository.save(sharedTask);

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Общая задача для сотрудника"));
        
        mockMvc.perform(post("/api/tasks/" + sharedTask.getId() + "/assign-me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.username").value("employee_1"));
    }

    @Test
    @DisplayName("Права доступа: менеджер без флага не может менять видимость задач")
    @WithMockUser(username = "manager_1")
    void testManagerWithoutFlagCannotChangeVisibility() throws Exception {
        userRepository.save(new AppUser("manager_1", "password", testOrg, Role.MANAGER));
        AppUser employee = userRepository.save(new AppUser("employee_1", "password", testOrg, Role.EMPLOYEE));
        Task task = taskRepository.save(new Task("Задача", false, testOrg, defaultBoard, adminUser));

        String userIdsJson = "[" + employee.getId() + "]";

        mockMvc.perform(put("/api/tasks/" + task.getId() + "/visibility")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userIdsJson))
                .andExpect(status().isForbidden());
    }
}
