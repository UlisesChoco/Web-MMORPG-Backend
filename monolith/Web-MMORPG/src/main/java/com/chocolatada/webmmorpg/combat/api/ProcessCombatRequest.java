package com.chocolatada.webmmorpg.combat.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public final class ProcessCombatRequest {
    @NotNull
    @Positive
    @JsonDeserialize(using = StrictPlayerIdDeserializer.class)
    private Long playerId;

    @NotNull
    @Positive
    @JsonDeserialize(using = StrictEnemyIdDeserializer.class)
    private Long enemyId;

    public Long getPlayerId() { return playerId; }
    public Long getEnemyId() { return enemyId; }
    public void setPlayerId(Long playerId) { this.playerId = playerId; }
    public void setEnemyId(Long enemyId) { this.enemyId = enemyId; }

    public static class StrictPlayerIdDeserializer extends ValueDeserializer<Long> {
        @Override
        public Long deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
                return context.reportInputMismatch(this, "playerId debe ser un entero JSON positivo");
            }
            long value = parser.getLongValue();
            if (value <= 0) {
                return context.reportInputMismatch(this, "playerId debe ser mayor que cero");
            }
            return value;
        }
    }

    public static class StrictEnemyIdDeserializer extends ValueDeserializer<Long> {
        @Override
        public Long deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
                return context.reportInputMismatch(this, "enemyId debe ser un entero JSON positivo");
            }
            long value = parser.getLongValue();
            if (value <= 0) {
                return context.reportInputMismatch(this, "enemyId debe ser mayor que cero");
            }
            return value;
        }
    }
}
