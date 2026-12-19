package com.kareem.fooddelivery.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class I18nKeysTest {

    @AfterEach
    void reset() {
        I18n.setLanguage(I18n.Language.EN);
    }

    @Test
    void englishAndArabicKeysResolve() {
        String[] keys = {"nav.myOrders", "nav.orders", "orders.myHeading", "orders.manageHeading",
                "order.customer", "order.manage", "status.PENDING", "status.DELIVERED",
                "order.deliveryAddress", "tracking.liveUnavailable", "basket.singleRestaurant",
                "checkout.activeOrder", "checkout.newBasket", "checkout.separateFromActiveOrder",
                "checkout.orderCancelled", "checkout.sessionMismatch", "checkout.orderUnavailable"};
        for (String k : keys) {
            I18n.setLanguage(I18n.Language.EN);
            assertNotEquals(k, I18n.t(k));
            I18n.setLanguage(I18n.Language.AR);
            assertNotEquals(k, I18n.t(k));
        }
    }

    @Test
    void arabicDiffersFromEnglish() {
        I18n.setLanguage(I18n.Language.EN);
        String en = I18n.t("status.PENDING");
        I18n.setLanguage(I18n.Language.AR);
        String ar = I18n.t("status.PENDING");
        assertNotEquals(en, ar);
    }
}