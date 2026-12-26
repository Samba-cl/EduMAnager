package com.edumanage.util;

/** Identité de l'utilisateur à associer aux écritures SQL de la requête en cours. */
public final class AuditContext {
    private static final ThreadLocal<Integer> REQUEST_ACTOR = new ThreadLocal<>();
    private static volatile Integer desktopActorId;

    private AuditContext() {}

    public static Integer actorId() {
        Integer requestActor = REQUEST_ACTOR.get();
        return requestActor != null ? requestActor : desktopActorId;
    }

    public static void setRequestActor(Integer userId) {
        if (userId == null) REQUEST_ACTOR.remove();
        else REQUEST_ACTOR.set(userId);
    }

    public static void clearRequestActor() {
        REQUEST_ACTOR.remove();
    }

    public static void setDesktopActor(Integer userId) {
        desktopActorId = userId;
    }
}
