package com.chocolatada.webmmorpg.playerclass.service;

import com.chocolatada.webmmorpg.playerclass.api.ClassApiException;
import com.chocolatada.webmmorpg.playerclass.api.ClassViews.ClassView;
import com.chocolatada.webmmorpg.playerclass.api.ClassViews.ModifierView;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassEntity;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassModifierEntity;
import com.chocolatada.webmmorpg.playerclass.repository.PlayerClassModifierRepository;
import com.chocolatada.webmmorpg.playerclass.repository.PlayerClassRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlayerClassService {
    private final PlayerClassRepository classRepository;
    private final PlayerClassModifierRepository modifierRepository;

    public PlayerClassService(PlayerClassRepository classRepository,
                              PlayerClassModifierRepository modifierRepository) {
        this.classRepository = classRepository;
        this.modifierRepository = modifierRepository;
    }

    public List<ClassView> listClasses() {
        return classRepository.findAll().stream().map(ClassView::from).toList();
    }

    public ClassView getClass(long id) {
        return ClassView.from(findClass(id));
    }

    public ModifierView getModifiers(long classId) {
        findClass(classId);
        PlayerClassModifierEntity modifiers = findModifiers(classId);
        validateModifiers(modifiers);
        return ModifierView.from(modifiers);
    }

    public ScaledClassStats getScaledStats(long classId, int hpBonus, int atkBonus, int defBonus,
                                           int staminaBonus, int accuracyBonus, int evasionBonus,
                                           int level) {
        PlayerClassEntity playerClass = findClass(classId);
        PlayerClassModifierEntity modifiers = findModifiers(classId);
        validateModifiers(modifiers);

        return new ScaledClassStats(
                calculate(playerClass.getHp(), hpBonus, modifiers.getHpModifier(), level),
                calculate(playerClass.getAtk(), atkBonus, modifiers.getAtkModifier(), level),
                calculate(playerClass.getDef(), defBonus, modifiers.getDefModifier(), level),
                calculate(playerClass.getStamina(), staminaBonus, modifiers.getStaminaModifier(), level),
                calculate(playerClass.getAccuracy(), accuracyBonus, modifiers.getAccuracyModifier(), level),
                calculate(playerClass.getEvasion(), evasionBonus, modifiers.getEvasionModifier(), level),
                calculate(playerClass.getCritRate(), 0, modifiers.getCritRateModifier(), level),
                calculate(playerClass.getCritDamage(), 0, modifiers.getCritDamageModifier(), level));
    }

    private PlayerClassEntity findClass(long id) {
        return classRepository.findById(id)
                .orElseThrow(() -> new ClassApiException(HttpStatus.NOT_FOUND, "Clase no encontrada"));
    }

    private PlayerClassModifierEntity findModifiers(long classId) {
        try {
            return modifierRepository.findByPlayerClass_Id(classId)
                    .orElseThrow(() -> new ClassApiException(HttpStatus.NOT_FOUND,
                            "Modificadores no encontrados para la clase"));
        } catch (org.springframework.dao.IncorrectResultSizeDataAccessException exception) {
            throw new ClassApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La clase tiene varios conjuntos de modificadores persistidos");
        }
    }

    private void validateModifiers(PlayerClassModifierEntity modifiers) {
        float[] values = {modifiers.getCritRateModifier(), modifiers.getCritDamageModifier(),
                modifiers.getHpModifier(), modifiers.getAtkModifier(), modifiers.getDefModifier(),
                modifiers.getStaminaModifier(), modifiers.getAccuracyModifier(), modifiers.getEvasionModifier()};
        for (float value : values) {
            if (!Float.isFinite(value) || value < 1.0f) {
                throw new ClassApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Los modificadores persistidos de la clase son inválidos");
            }
        }
    }

    private int calculate(float base, int bonus, float modifier, int level) {
        double raw = (base + bonus) * Math.pow(modifier, level);
        if (!Double.isFinite(raw)) {
            throw new ClassApiException(HttpStatus.BAD_REQUEST, "El resultado escalado excede el rango permitido");
        }
        long rounded = Math.round(raw);
        if (rounded < Integer.MIN_VALUE || rounded > Integer.MAX_VALUE) {
            throw new ClassApiException(HttpStatus.BAD_REQUEST, "El resultado escalado excede el rango permitido");
        }
        return (int) rounded;
    }
}
