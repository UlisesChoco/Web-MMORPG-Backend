package com.chocolatada.webmmorpg.playerclass.service;

import com.chocolatada.webmmorpg.playerclass.config.ClassCatalogProperties;
import com.chocolatada.webmmorpg.playerclass.config.ClassCatalogProperties.ClassDefinition;
import com.chocolatada.webmmorpg.playerclass.config.ClassModifierCatalogProperties;
import com.chocolatada.webmmorpg.playerclass.config.ClassModifierCatalogProperties.ModifierDefinition;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassEntity;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassModifierEntity;
import com.chocolatada.webmmorpg.playerclass.repository.PlayerClassModifierRepository;
import com.chocolatada.webmmorpg.playerclass.repository.PlayerClassRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class ClassCatalogInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ClassCatalogInitializer.class);
    private static final String CATALOG = "class";

    private final JdbcTemplate jdbc;
    private final PlayerClassRepository classRepository;
    private final PlayerClassModifierRepository modifierRepository;
    private final ClassCatalogProperties classCatalog;
    private final ClassModifierCatalogProperties modifierCatalog;

    public ClassCatalogInitializer(JdbcTemplate jdbc, PlayerClassRepository classRepository,
                                   PlayerClassModifierRepository modifierRepository,
                                   ClassCatalogProperties classCatalog,
                                   ClassModifierCatalogProperties modifierCatalog) {
        this.jdbc = jdbc;
        this.classRepository = classRepository;
        this.modifierRepository = modifierRepository;
        this.classCatalog = classCatalog;
        this.modifierCatalog = modifierCatalog;
    }

    @Override
    public void run(ApplicationArguments args) {
        validateCatalogDefinitions();
        abortIfDuplicateModifierRows();
        ensureUniqueModifierConstraint();
        seedMissingClasses();
        seedMissingModifiers();
    }

    private void abortIfDuplicateModifierRows() {
        List<Long> duplicateClassIds = jdbc.query(
                "SELECT player_class_id FROM `class`.player_class_modifier "
                        + "GROUP BY player_class_id HAVING COUNT(*) > 1",
                (rs, rowNum) -> rs.getLong(1));
        if (!duplicateClassIds.isEmpty()) {
            throw new IllegalStateException("Class startup aborted: player_class_modifier has duplicate rows "
                    + "for player_class_id values " + duplicateClassIds
                    + ". Resolve these rows manually; no data was changed.");
        }
    }

    private void ensureUniqueModifierConstraint() {
        Integer indexCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM (SELECT index_name FROM information_schema.statistics "
                        + "WHERE table_schema = ? AND table_name = 'player_class_modifier' AND non_unique = 0 "
                        + "GROUP BY index_name HAVING COUNT(*) = 1 AND MAX(column_name) = 'player_class_id') indexes",
                Integer.class, CATALOG);
        if (indexCount != null && indexCount > 0) return;

        jdbc.execute("ALTER TABLE `class`.player_class_modifier "
                + "ADD CONSTRAINT uq_player_class_modifier_class UNIQUE (player_class_id)");
        log.info("Added unique constraint uq_player_class_modifier_class after duplicate preflight");
    }

    private void seedMissingClasses() {
        for (ClassDefinition definition : classCatalog.classes()) {
            if (classRepository.findByName(definition.name()).isPresent()) continue;
            classRepository.save(new PlayerClassEntity(definition.name(), definition.description(),
                    definition.critRate(), definition.critDamage(), definition.hp(), definition.atk(),
                    definition.def(), definition.stamina(), definition.accuracy(), definition.evasion()));
            log.info("Inserted missing Class catalog row for {}", definition.name());
        }
    }

    private void seedMissingModifiers() {
        for (ModifierDefinition definition : modifierCatalog.modifiers()) {
            PlayerClassEntity playerClass = classRepository.findByName(definition.name())
                    .orElseThrow(() -> new IllegalStateException("Class modifier seed references unknown class '"
                            + definition.name() + "'"));
            if (modifierRepository.existsByPlayerClass_Id(playerClass.getId())) continue;
            modifierRepository.save(new PlayerClassModifierEntity(playerClass,
                    definition.critRateModifier(), definition.critDamageModifier(), definition.hpModifier(),
                    definition.atkModifier(), definition.defModifier(), definition.staminaModifier(),
                    definition.accuracyModifier(), definition.evasionModifier()));
            log.info("Inserted missing Class modifier row for {}", definition.name());
        }
    }

    private void validateCatalogDefinitions() {
        if (classCatalog.classes() == null || classCatalog.classes().isEmpty()) {
            throw new IllegalStateException("Class YAML catalog must contain at least one class");
        }
        if (modifierCatalog.modifiers() == null || modifierCatalog.modifiers().isEmpty()) {
            throw new IllegalStateException("Class YAML catalog must contain at least one modifier set");
        }

        Set<String> classNames = new HashSet<>();
        for (ClassDefinition definition : classCatalog.classes()) {
            if (definition.name() == null || definition.name().isBlank() || definition.description() == null
                    || definition.description().isBlank() || !Float.isFinite(definition.critRate())
                    || !Float.isFinite(definition.critDamage()) || definition.hp() < 0 || definition.atk() < 0
                    || definition.def() < 0 || definition.stamina() < 0 || definition.accuracy() < 0
                    || definition.evasion() < 0 || !classNames.add(definition.name())) {
                throw new IllegalStateException("Invalid or duplicate Class YAML definition: " + definition);
            }
        }

        Set<String> modifierNames = new HashSet<>();
        for (ModifierDefinition definition : modifierCatalog.modifiers()) {
            float[] values = {definition.critRateModifier(), definition.critDamageModifier(),
                    definition.hpModifier(), definition.atkModifier(), definition.defModifier(),
                    definition.staminaModifier(), definition.accuracyModifier(), definition.evasionModifier()};
            if (definition.name() == null || definition.name().isBlank() || !modifierNames.add(definition.name())) {
                throw new IllegalStateException("Invalid or duplicate Class modifier YAML definition: " + definition);
            }
            for (float value : values) {
                if (!Float.isFinite(value) || value < 1.0f) {
                    throw new IllegalStateException("Class modifiers must be finite and >= 1: " + definition);
                }
            }
        }
    }
}
