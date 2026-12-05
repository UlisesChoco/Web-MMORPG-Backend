package com.chocolatada.webmmorpg.inventory.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

public class AddInventoryItemRequest {
    @NotNull
    @Positive
    @JsonDeserialize(using = StrictPositiveLongDeserializer.class)
    private Long itemId;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public static class StrictPositiveLongDeserializer extends ValueDeserializer<Long> {
        @Override
        public Long deserialize(JsonParser parser, DeserializationContext context) {
            if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
                return context.reportInputMismatch(this, "itemId debe ser un entero JSON positivo");
            }
            long value = parser.getLongValue();
            if (value <= 0) {
                return context.reportInputMismatch(this, "itemId debe ser mayor que cero");
            }
            return value;
        }
    }
}