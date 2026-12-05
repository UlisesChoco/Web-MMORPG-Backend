package com.chocolatada.webmmorpg.player.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public final class CreatePlayerRequest {
    @NotNull @Positive private Long classId;
    @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{1,12}$") private String name;

    public CreatePlayerRequest() {}
    public Long getClassId() { return classId; }
    public String getName() { return name; }
    public void setClassId(Long classId) { this.classId = classId; }
    public void setName(String name) { this.name = name; }

    @JsonAnySetter
    public void rejectUnknownField(String field, Object value) {
        throw new IllegalArgumentException("Campo no permitido: " + field);
    }
}
