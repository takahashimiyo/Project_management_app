package com.kumitate.service;

import com.kumitate.model.Task;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ProjectServiceTest {
    @Test void progressRoundsAndHandlesEmpty() {
        Task done=new Task();done.setStatus("COMPLETED");
        Task pending=new Task();pending.setStatus("NOT_STARTED");
        assertEquals(0,ProjectService.progress(List.of()));
        assertEquals(33,ProjectService.progress(List.of(done,pending,pending)));
        assertEquals(67,ProjectService.progress(List.of(done,done,pending)));
    }
}
