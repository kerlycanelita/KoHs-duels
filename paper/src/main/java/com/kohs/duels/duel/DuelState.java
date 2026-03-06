package com.kohs.duels.duel;

public enum DuelState {
    PENDING, // Solicitud enviada, esperando aceptación
    WARNING, // En zona de advertencia, countdown activo
    FIGHTING, // Combate activo
    ENDING, // Duelo terminado, ganador recogiendo loot (15s)
    FINISHED // Duelo completamente terminado
}
