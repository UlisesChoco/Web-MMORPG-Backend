package com.chocolatada.webmmorpg.player.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public final class RenamePlayerRequest {
    @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{1,12}$") private String name;
    public RenamePlayerRequest() {}
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    @JsonAnySetter
    public void rejectUnknownField(String field, Object value) {
        throw new IllegalArgumentException("Campo no permitido: " + field);
    }
}
