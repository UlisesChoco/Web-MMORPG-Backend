package com.chocolatada.webmmorpg.player.api;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.PositiveOrZero;

public final class StatAllocationRequest {
    @PositiveOrZero private Integer hpBonus;
    @PositiveOrZero private Integer atkBonus;
    @PositiveOrZero private Integer defBonus;
    @PositiveOrZero private Integer staminaBonus;
    @PositiveOrZero private Integer accuracyBonus;
    @PositiveOrZero private Integer evasionBonus;

    public StatAllocationRequest() {}
    public Integer getHpBonus() { return hpBonus; }
    public Integer getAtkBonus() { return atkBonus; }
    public Integer getDefBonus() { return defBonus; }
    public Integer getStaminaBonus() { return staminaBonus; }
    public Integer getAccuracyBonus() { return accuracyBonus; }
    public Integer getEvasionBonus() { return evasionBonus; }
    public void setHpBonus(Integer value) { hpBonus = value; }
    public void setAtkBonus(Integer value) { atkBonus = value; }
    public void setDefBonus(Integer value) { defBonus = value; }
    public void setStaminaBonus(Integer value) { staminaBonus = value; }
    public void setAccuracyBonus(Integer value) { accuracyBonus = value; }
    public void setEvasionBonus(Integer value) { evasionBonus = value; }
    @JsonAnySetter
    public void rejectUnknownField(String field, Object value) {
        throw new IllegalArgumentException("Campo no permitido: " + field);
    }
}
