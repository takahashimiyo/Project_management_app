package com.kumitate;

import com.kumitate.form.ProjectForm;
import com.kumitate.service.ProjectService;
import java.time.LocalDate;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

// Committed fixtures are confined to the existing isolated validation database.
@SpringBootTest
@EnabledIfEnvironmentVariable(named="KUMITATE_ISOLATED_CACHE_TEST", matches="true")
class ProjectTransactionDatabaseTest {
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired ProjectService service;

    @Test void separateTransactionsObserveTaskChangesWithoutManualCacheClearing() throws Exception {
        try (var connection=dataSource.getConnection()) {
            assertEquals("kumitate_day2_validation", connection.getCatalog());
        }
        ProjectForm form=new ProjectForm();
        form.setName("トランザクション検証"); form.setManagerId(1L);
        form.setStartDate(LocalDate.parse("2026-12-01")); form.setDueDate(LocalDate.parse("2026-12-31")); form.setStatus("IN_PROGRESS");
        Long id=service.create(form,1L);
        try {
            assertTrue(service.tasks(id).isEmpty());
            transactions.executeWithoutResult(s -> jdbc.update("INSERT INTO tasks(project_id,name,assignee_id,start_date,due_date,status) VALUES (?,?,?,?,?,?)",id,"検証タスク",1L,"2026-12-10","2026-12-20","NOT_STARTED"));
            form.setStatus("COMPLETED");
            assertThrows(ProjectService.RuleViolation.class, () -> service.update(id,form,1L));
            assertThrows(ProjectService.RuleViolation.class, () -> service.delete(id));
            assertEquals(1,service.tasks(id).size());
            transactions.executeWithoutResult(s -> jdbc.update("DELETE FROM tasks WHERE project_id=?",id));
            service.delete(id);
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.get(id));
        } finally {
            transactions.executeWithoutResult(s -> {
                jdbc.update("DELETE FROM tasks WHERE project_id=?",id);
                jdbc.update("DELETE FROM projects WHERE id=?",id);
            });
        }
    }
}
