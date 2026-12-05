package com.chocolatada.webmmorpg.tower.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateTowerProgressRequest(@NotNull @Min(1) Integer floor) {}
