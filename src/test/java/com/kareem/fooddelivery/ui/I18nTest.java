package com.kareem.fooddelivery.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nTest {

    @AfterEach
    void resetLanguage() {
        I18n.setLanguage(I18n.Language.EN);
    }

    @Test
    void defaultLanguageIsEnglishAndNotRtl() {
        assertEquals(I18n.Language.EN, I18n.current());
        assertFalse(I18n.isRtl());
        assertEquals("Smart Food Delivery", I18n.t("app.title"));
    }

    @Test
    void switchingToArabicEnablesRtlAndTranslations() {
        I18n.setLanguage(I18n.Language.AR);
        assertEquals(I18n.Language.AR, I18n.current());
        assertTrue(I18n.isRtl());
        assertEquals("نظام توصيل الطعام الذكي", I18n.t("app.title"));
    }

    @Test
    void unknownKeyReturnsKey() {
        assertEquals("does.not.exist", I18n.t("does.not.exist"));
    }

    @Test
    void languageSwitchIsIdempotent() {
        I18n.setLanguage(I18n.Language.EN);
        I18n.setLanguage(I18n.Language.EN);
        assertFalse(I18n.isRtl());
    }
}