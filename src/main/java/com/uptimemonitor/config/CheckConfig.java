package com.uptimemonitor.config;

/** @param allowPrivateTargets permits checks of private addresses; only for local development */
public record CheckConfig(boolean allowPrivateTargets) {
}
