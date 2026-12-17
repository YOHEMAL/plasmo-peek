package dev.yohemal.plasmopeek.core.speaker.impl;

import dev.yohemal.plasmopeek.core.speaker.Speaker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Client-thread state. Keep arrival order within each group even when a player starts or stops talking. */
public final class SpeakerTracker {
    private final Map<UUID, Speaker> roster = new LinkedHashMap<>();
    private final Map<UUID, Boolean> speakingThisTick = new HashMap<>();
    private final Map<UUID, Long> speakingSince = new HashMap<>();
    private final List<Speaker> ordered = new ArrayList<>();
    private final List<Speaker> visible = Collections.unmodifiableList(ordered);

    public void hear(UUID id, String name) {
        observe(id, name, true);
    }

    public void nearby(UUID id, String name) {
        observe(id, name, false);
    }

    private void observe(UUID id, String name, boolean speaking) {
        if (id == null || name == null || name.isBlank()) {
            return;
        }
        speakingThisTick.merge(id, speaking, Boolean::logicalOr);
        var previous = roster.get(id);
        if (previous == null || !previous.name().equals(name)) {
            roster.put(id, new Speaker(id, name, speaking));
        }
    }

    public void finishTick() {
        roster.keySet().retainAll(speakingThisTick.keySet());
        speakingSince.keySet().removeIf(id -> !Boolean.TRUE.equals(speakingThisTick.get(id)));
        ordered.clear();
        for (var entry : roster.entrySet()) {
            var player = entry.getValue();
            boolean speaking = speakingThisTick.get(entry.getKey());
            if (player.speaking() != speaking) {
                player = new Speaker(player.id(), player.name(), speaking);
                entry.setValue(player);
            }
            if (speaking) {
                // Start once per player, after merging all voice channels for this tick.
                speakingSince.computeIfAbsent(player.id(), ignored -> System.nanoTime());
                ordered.add(player);
            }
        }
        for (var player : roster.values()) {
            if (!player.speaking()) {
                ordered.add(player);
            }
        }
        speakingThisTick.clear();
    }

    public List<Speaker> visible() {
        return visible;
    }

    public long speakingNanos(UUID id, long nowNanos) {
        Long start = speakingSince.get(id);
        return start == null ? 0 : nowNanos - start;
    }

    public void clear() {
        roster.clear();
        speakingThisTick.clear();
        speakingSince.clear();
        ordered.clear();
    }
}
