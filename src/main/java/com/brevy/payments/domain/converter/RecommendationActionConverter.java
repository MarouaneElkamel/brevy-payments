package com.brevy.payments.domain.converter;

import com.brevy.payments.domain.enumeration.RecommendationAction;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * JPA converter for RecommendationAction enum that handles empty strings as null values.
 * This prevents IllegalArgumentException when the database contains empty strings.
 */
@Converter(autoApply = true)
public class RecommendationActionConverter implements AttributeConverter<RecommendationAction, String> {

    @Override
    public String convertToDatabaseColumn(RecommendationAction attribute) {
        if (attribute == null) {
            return null;
        }
        return attribute.name();
    }

    @Override
    public RecommendationAction convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        try {
            return RecommendationAction.valueOf(dbData);
        } catch (IllegalArgumentException e) {
            // Log warning and return null for invalid values
            return null;
        }
    }
}
