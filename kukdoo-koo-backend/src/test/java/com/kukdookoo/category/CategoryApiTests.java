package com.kukdookoo.category;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kukdookoo.ApiTestBase;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CategoryApiTests extends ApiTestBase {

    @Test
    void createRenameRecolourAndList() throws Exception {
        String id = read(post("/categories", "{\"name\":\" work \"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("work"))
                .andExpect(jsonPath("$.color").value("#64748B")), "$.id");
        post("/categories", "{\"name\":\"Bills\",\"color\":\"#12866F\"}");
        task("t", "\"categoryId\":\"" + id + "\"");

        patch("/categories/" + id, "{\"name\":\"Work\",\"color\":\"#2F6FED\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("#2F6FED"))
                .andExpect(jsonPath("$.pendingTasks").value(1));
        get("/categories")
                .andExpect(jsonPath("$[0].name").value("Bills"))
                .andExpect(jsonPath("$[0].pendingTasks").value(0))
                .andExpect(jsonPath("$[1].name").value("Work"));
    }

    @Test
    void namesAreUniqueIgnoringCase() throws Exception {
        post("/categories", "{\"name\":\"Work\"}");
        String other = read(post("/categories", "{\"name\":\"Home\"}"), "$.id");
        post("/categories", "{\"name\":\"WORK\"}").andExpect(status().isConflict());
        patch("/categories/" + other, "{\"name\":\"work\"}").andExpect(status().isConflict());
        patch("/categories/" + other, "{\"name\":\"HOME\"}").andExpect(status().isOk());
    }

    @Test
    void rejectsBadInput() throws Exception {
        post("/categories", "{\"name\":\"\"}").andExpect(status().isBadRequest());
        post("/categories", "{\"name\":\"x\",\"color\":\"red\"}").andExpect(status().isBadRequest());
        patch("/categories/" + UUID.randomUUID(), "{\"name\":\"x\"}").andExpect(status().isNotFound());
    }

    @Test
    void deletingKeepsItsTasksUncategorised() throws Exception {
        String id = read(post("/categories", "{\"name\":\"Temp\"}"), "$.id");
        var task = task("keep me", "\"categoryId\":\"" + id + "\"");
        delete("/categories/" + id).andExpect(status().isNoContent());
        get("/tasks/" + task).andExpect(status().isOk())
                .andExpect(jsonPath("$.category").doesNotExist())
                .andExpect(jsonPath("$.version").value(1));
        get("/categories").andExpect(jsonPath("$.length()").value(0));
    }
}
