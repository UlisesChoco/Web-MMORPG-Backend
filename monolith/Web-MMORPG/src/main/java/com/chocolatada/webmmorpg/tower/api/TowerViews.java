package com.chocolatada.webmmorpg.tower.api;

import com.chocolatada.webmmorpg.tower.entity.TowerEntity;
import java.util.List;

public final class TowerViews {
    private TowerViews() {}
    public record FloorView(Long id, int floor, String levelRange) {
        public static FloorView from(TowerEntity tower) {
            return new FloorView(tower.getId(), tower.getFloor(), tower.getLevelRange());
        }
    }
    public record Floors(List<FloorView> floors) {}
    public record Floor(FloorView tower) {}
    public record Enemies(List<Long> enemies) {}
    public record Progress(int floor) {}
}
