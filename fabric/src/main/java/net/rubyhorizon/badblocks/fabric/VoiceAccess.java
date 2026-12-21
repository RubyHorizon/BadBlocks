package net.rubyhorizon.badblocks.fabric;

import java.util.*;
import java.util.concurrent.*;

/** Only opted-in players with an active dialogue are eligible for microphone processing. */
public final class VoiceAccess {
    static final Set<UUID> consent=ConcurrentHashMap.newKeySet();
    static final Map<UUID,Object> sessions=new ConcurrentHashMap<>();
    static boolean eligible(UUID id){return consent.contains(id)&&sessions.containsKey(id);}
    static void clear(UUID id){consent.remove(id);sessions.remove(id);}
    private VoiceAccess(){}
}
