package com.chocolatada.webmmorpg.tower.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tower.catalog")
public class TowerCatalogProperties {
    private List<Map<String, Object>> floors = new ArrayList<>();
    private List<Map<String, Object>> enemies = new ArrayList<>();

    public List<Map<String, Object>> getFloors() { return floors; }
    public void setFloors(List<Map<String, Object>> floors) { this.floors = floors; }
    public List<Map<String, Object>> getEnemies() { return enemies; }
    public void setEnemies(List<Map<String, Object>> enemies) { this.enemies = enemies; }
}
