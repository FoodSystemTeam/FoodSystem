package com.kareem.fooddelivery.service;

/** Restores fields on the entity instances held by the in-memory repositories. */
final class PersistenceRollback {
    private PersistenceRollback() {
    }

    static void restore(RuntimeException failure, Runnable restoreField) {
        try {
            restoreField.run();
        } catch (RuntimeException restorationFailure) {
            if (restorationFailure != failure) {
                failure.addSuppressed(restorationFailure);
            }
        }
    }
}
