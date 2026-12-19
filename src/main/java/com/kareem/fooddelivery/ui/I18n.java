package com.kareem.fooddelivery.ui;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

/** Loads localized text and tracks the application's current language. */
public final class I18n {
    /** Languages supported by the application interface. */
    public enum Language {
        /** English user interface. */
        EN,
        /** Arabic user interface. */
        AR
    }

    private static Language current = Language.EN;
    private static ResourceBundle bundle = load(Language.EN);
    private static ResourceBundle englishBundle = load(Language.EN);

    private I18n() { }

    /** Returns the currently selected language.
     * @return current language
     */
    public static Language current() { return current; }

    /**
     * Selects the language used for subsequent translations.
     *
     * @param language language to select
     */
    public static void setLanguage(Language language) {
        current = language;
        bundle = load(language);
        if (language == Language.EN) {
            englishBundle = bundle;
        }
    }

    /** Checks whether the current language uses right-to-left layout.
     * @return {@code true} for right-to-left layout
     */
    public static boolean isRtl() { return current == Language.AR; }

    /**
     * Resolves a translation key in the selected language.
     *
     * @param key translation key
     * @return localized value, falling back to English and then to the key itself
     */
    public static String t(String key) {
        try {
            return bundle.getString(key);
        } catch (Exception ignored) {
            try {
                return englishBundle.getString(key);
            } catch (Exception ignored2) {
                return key;
            }
        }
    }

    private static ResourceBundle load(Language language) {
        String suffix = language == Language.AR ? "ar" : "en";
        String path = "i18n/messages_" + suffix + ".properties";
        try (InputStream is = I18n.class.getClassLoader().getResourceAsStream(path)) {
            if (is == null) {
                return ResourceBundle.getBundle("i18n.messages", language == Language.AR ? new Locale("ar") : Locale.ENGLISH);
            }
            return new PropertyResourceBundle(new InputStreamReader(is, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return ResourceBundle.getBundle("i18n.messages", language == Language.AR ? new Locale("ar") : Locale.ENGLISH);
        }
    }
}
