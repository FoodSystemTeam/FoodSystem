package com.kareem.fooddelivery.ui;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

public final class I18n {
    public enum Language { EN, AR }

    private static Language current = Language.EN;
    private static ResourceBundle bundle = load(Language.EN);
    private static ResourceBundle englishBundle = load(Language.EN);

    private I18n() { }

    public static Language current() { return current; }

    public static void setLanguage(Language language) {
        current = language;
        bundle = load(language);
        if (language == Language.EN) {
            englishBundle = bundle;
        }
    }

    public static boolean isRtl() { return current == Language.AR; }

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
